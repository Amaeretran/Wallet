package org.amaeretran.wallet.integration;

import org.amaeretran.wallet.domain.Wallet;
import org.amaeretran.wallet.dto.OperationType;
import org.amaeretran.wallet.repository.WalletRepository;
import org.amaeretran.wallet.service.WalletService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class WalletIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("wallet")
            .withUsername("wallet_user")
            .withPassword("secret");

    @Autowired
    private WalletService walletService;

    @Autowired
    private WalletRepository walletRepository;

    @DynamicPropertySource
    static void overrideProps(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    private UUID walletId;

    @BeforeEach
    void setup() {
        Wallet wallet = new Wallet(UUID.randomUUID(), 0);
        walletId = wallet.getId();
        walletRepository.save(wallet);
    }

    @Test
    void testDepositAndWithdraw() {
        walletService.applyOperation(walletId, OperationType.DEPOSIT, 500);
        walletService.applyOperation(walletId, OperationType.WITHDRAW, 200);

        long balance = walletService.getBalance(walletId);
        assertEquals(300, balance);
    }

    @Test
    void testConcurrentDeposits() throws InterruptedException {
    int threads = 100;
    ExecutorService executor = Executors.newFixedThreadPool(threads);

    for (int i = 0; i < threads; i++) {
        executor.submit(() -> {
            walletService.applyOperation(walletId, OperationType.DEPOSIT, 10);
        });
    }

    executor.shutdown();
    executor.awaitTermination(10, TimeUnit.SECONDS);

    long finalBalance = walletService.getBalance(walletId);
    assertEquals(threads * 10, finalBalance);
    }

}
