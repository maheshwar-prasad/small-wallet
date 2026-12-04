package com.safe.wallet;

import com.safe.wallet.models.ApiModels.AccountResponse;
import com.safe.wallet.models.ApiModels.TransferRequest;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * @author Maheshwar Prasad
 * @since 2026-12-04
 */

class WalletConcurrencyTest extends WalletIntegrationTestBase {

    @Test
    void concurrentTransfersPreserveTotalMoney() throws Exception {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");
        AccountResponse charlie = accounts.create("Charlie");

        accounts.deposit(alice.id(), 10_000L);

        int numberOfTransfers = 20;
        long amountPerTransfer = 100L;

        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch startSignal = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < numberOfTransfers; i++) {
                final int transferNumber = i;

                futures.add(pool.submit(() -> {
                    try {
                        startSignal.await();

                        String destination = transferNumber % 2 == 0
                                ? bob.id()
                                : charlie.id();

                        transfers.transfer(
                                new TransferRequest(alice.id(), destination, amountPerTransfer),
                                "parallel-transfer-" + transferNumber
                        );
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(e);
                    }
                }));
            }

            startSignal.countDown();

            for (Future<?> future : futures) {
                future.get(20, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        long aliceBalance = accounts.balance(alice.id()).balancePaise();
        long bobBalance = accounts.balance(bob.id()).balancePaise();
        long charlieBalance = accounts.balance(charlie.id()).balancePaise();

        assertThat(aliceBalance + bobBalance + charlieBalance).isEqualTo(10_000L);
        assertThat(aliceBalance).isEqualTo(8_000L);
        assertThat(bobBalance + charlieBalance).isEqualTo(2_000L);
        assertThat(countTransfers()).isEqualTo(numberOfTransfers);
        assertThat(countAllIdempotencyRecords()).isEqualTo(numberOfTransfers);
    }

    @Test
    void oppositeDirectionConcurrentTransfersPreserveTotalMoney() throws Exception {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");

        accounts.deposit(alice.id(), 10_000L);
        accounts.deposit(bob.id(), 10_000L);

        int transfersPerDirection = 10;
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch startSignal = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();

        try {
            for (int i = 0; i < transfersPerDirection; i++) {
                final int number = i;

                futures.add(pool.submit(() -> {
                    try {
                        startSignal.await();
                        transfers.transfer(
                                new TransferRequest(alice.id(), bob.id(), 100L),
                                "alice-to-bob-" + number
                        );
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(e);
                    }
                }));

                futures.add(pool.submit(() -> {
                    try {
                        startSignal.await();
                        transfers.transfer(
                                new TransferRequest(bob.id(), alice.id(), 100L),
                                "bob-to-alice-" + number
                        );
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException(e);
                    }
                }));
            }

            startSignal.countDown();

            for (Future<?> future : futures) {
                future.get(20, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        long aliceBalance = accounts.balance(alice.id()).balancePaise();
        long bobBalance = accounts.balance(bob.id()).balancePaise();

        assertThat(aliceBalance + bobBalance).isEqualTo(20_000L);
        assertThat(countTransfers()).isEqualTo(20);
    }

}
