package org.amaeretran.wallet.service;


import jakarta.persistence.OptimisticLockException;
import org.amaeretran.wallet.dto.OperationType;
import org.amaeretran.wallet.exception.InsufficientFundsException;
import org.amaeretran.wallet.exception.WalletNotFoundException;
import org.amaeretran.wallet.repository.WalletRepository;
import org.amaeretran.wallet.domain.Wallet;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class WalletService {

    private final WalletRepository walletRepository;
    private static final int MAX_RETRIES = 3;

    public WalletService(WalletRepository walletRepository) {
        this.walletRepository = walletRepository;
    }

    @Transactional(readOnly = true)
    public long getBalance(UUID walletId) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));
        return wallet.getBalance();
    }

    public void applyOperation(UUID walletId, OperationType operationType, long amount) {
        for (int attempt = 0; attempt < MAX_RETRIES; attempt++) {
            try {
                processOperation(walletId, operationType, amount);
                return;
            } catch (OptimisticLockingFailureException | OptimisticLockException e) {
                if (attempt == MAX_RETRIES - 1) throw e;
                // sleep before retry (optional)
            }
        }
    }

    @Transactional
    protected void processOperation(UUID walletId, OperationType operationType, long amount) {
        Wallet wallet = walletRepository.findById(walletId)
                .orElseThrow(() -> new WalletNotFoundException(walletId));

        switch (operationType) {
            case DEPOSIT -> wallet.deposit(amount);
            case WITHDRAW -> {
                if (wallet.getBalance() < amount) {
                    throw new InsufficientFundsException(walletId);
                }
                wallet.withdraw(amount);
            }
        }

        walletRepository.save(wallet);
    }
}
