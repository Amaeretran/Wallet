package org.amaeretran.wallet.service;

import org.amaeretran.wallet.domain.Wallet;
import org.amaeretran.wallet.dto.OperationType;
import org.amaeretran.wallet.exception.InsufficientFundsException;
import org.amaeretran.wallet.exception.WalletNotFoundException;
import org.amaeretran.wallet.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WalletServiceTest {

    private WalletRepository walletRepository;
    private WalletService walletService;

    @BeforeEach
    void setUp() {
        walletRepository = mock(WalletRepository.class);
        walletService = new WalletService(walletRepository);
    }

    @Test
    void testDeposit() {
        UUID walletId = UUID.randomUUID();
        Wallet wallet = new Wallet(walletId, 100);

        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

        walletService.applyOperation(walletId, OperationType.DEPOSIT, 50);

        assertEquals(150, wallet.getBalance());
        verify(walletRepository).save(wallet);
    }

    @Test
    void testWithdraw_success() {
        UUID walletId = UUID.randomUUID();
        Wallet wallet = new Wallet(walletId, 200);

        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

        walletService.applyOperation(walletId, OperationType.WITHDRAW, 100);

        assertEquals(100, wallet.getBalance());
        verify(walletRepository).save(wallet);
    }

    @Test
    void testWithdraw_insufficientFunds() {
        UUID walletId = UUID.randomUUID();
        Wallet wallet = new Wallet(walletId, 50);

        when(walletRepository.findById(walletId)).thenReturn(Optional.of(wallet));

        assertThrows(InsufficientFundsException.class,
                () -> walletService.applyOperation(walletId, OperationType.WITHDRAW, 100));
    }

    @Test
    void testWalletNotFound() {
        UUID walletId = UUID.randomUUID();
        when(walletRepository.findById(walletId)).thenReturn(Optional.empty());

        assertThrows(WalletNotFoundException.class,
                () -> walletService.applyOperation(walletId, OperationType.DEPOSIT, 100));
    }
}
