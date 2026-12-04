package com.safe.wallet.service;

import com.safe.wallet.WalletIntegrationTestBase;
import com.safe.wallet.error.WalletException;
import com.safe.wallet.models.ApiModels.AccountResponse;
import com.safe.wallet.models.ApiModels.TransferRequest;
import com.safe.wallet.models.ApiModels.TransferResponse;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

/**
 * @author Maheshwar Prasad
 * @since 2026-12-04
 */

class TransferWorkerTest extends WalletIntegrationTestBase {

    @Test
    void successfulTransferMovesMoneyBetweenAccounts() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");
        accounts.deposit(alice.id(), 10_000L);

        TransferResponse result = transfers.transfer(
                new TransferRequest(alice.id(), bob.id(), 3_500L),
                "success-transfer-001"
        );

        assertThat(result.status()).isEqualTo("COMPLETED");
        assertThat(result.fromAccountId()).isEqualTo(alice.id());
        assertThat(result.toAccountId()).isEqualTo(bob.id());
        assertThat(result.amountPaise()).isEqualTo(3_500L);

        assertThat(accounts.balance(alice.id()).balancePaise()).isEqualTo(6_500L);
        assertThat(accounts.balance(bob.id()).balancePaise()).isEqualTo(3_500L);
        assertThat(countTransfers()).isEqualTo(1);
    }

    @Test
    void transferIsRefusedWhenBalanceIsInsufficient() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");
        accounts.deposit(alice.id(), 1_000L);

        assertThatThrownBy(() -> transfers.transfer(
                new TransferRequest(alice.id(), bob.id(), 1_001L),
                "insufficient-transfer-001"
        ))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("Insufficient balance");

        assertThat(accounts.balance(alice.id()).balancePaise()).isEqualTo(1_000L);
        assertThat(accounts.balance(bob.id()).balancePaise()).isZero();
        assertThat(countTransfers()).isZero();
        assertThat(countIdempotencyRecords("insufficient-transfer-001")).isZero();
    }

    @Test
    void transferRejectsZeroAmount() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");

        assertThatThrownBy(() -> transfers.transfer(
                new TransferRequest(alice.id(), bob.id(), 0L),
                "zero-transfer"
        ))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("greater than zero");

        assertThat(countTransfers()).isZero();
    }

    @Test
    void transferRejectsNegativeAmount() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");

        assertThatThrownBy(() -> transfers.transfer(
                new TransferRequest(alice.id(), bob.id(), -100L),
                "negative-transfer"
        ))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("greater than zero");

        assertThat(countTransfers()).isZero();
    }

    @Test
    void transferBetweenSameAccountIsRejected() {
        AccountResponse alice = accounts.create("Alice");
        accounts.deposit(alice.id(), 5_000L);

        assertThatThrownBy(() -> transfers.transfer(
                new TransferRequest(alice.id(), alice.id(), 1_000L),
                "same-account-transfer"
        ))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("different");

        assertThat(accounts.balance(alice.id()).balancePaise()).isEqualTo(5_000L);
        assertThat(countTransfers()).isZero();
    }

    @Test
    void transferFromMissingAccountIsRejected() {
        AccountResponse bob = accounts.create("Bob");

        assertThatThrownBy(() -> transfers.transfer(
                new TransferRequest("missing-account", bob.id(), 100L),
                "missing-source-transfer"
        ))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("Account not found");

        assertThat(accounts.balance(bob.id()).balancePaise()).isZero();
        assertThat(countTransfers()).isZero();
    }

    @Test
    void transferToMissingAccountIsRejected() {
        AccountResponse alice = accounts.create("Alice");
        accounts.deposit(alice.id(), 5_000L);

        assertThatThrownBy(() -> transfers.transfer(
                new TransferRequest(alice.id(), "missing-account", 1_000L),
                "missing-destination-transfer"
        ))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("Account not found");

        assertThat(accounts.balance(alice.id()).balancePaise()).isEqualTo(5_000L);
        assertThat(countTransfers()).isZero();
    }

    @Test
    void failedTransferDoesNotCreateTransferRecord() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");
        accounts.deposit(alice.id(), 100L);

        assertThatThrownBy(() -> transfers.transfer(
                new TransferRequest(alice.id(), bob.id(), 200L),
                "rollback-transfer-001"
        )).isInstanceOf(WalletException.class);

        assertThat(countTransfers()).isZero();
    }

    @Test
    void failedTransferDoesNotReserveIdempotencyKey() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");
        accounts.deposit(alice.id(), 100L);

        assertThatThrownBy(() -> transfers.transfer(
                new TransferRequest(alice.id(), bob.id(), 200L),
                "rollback-key-001"
        )).isInstanceOf(WalletException.class);

        assertThat(countIdempotencyRecords("rollback-key-001")).isZero();
    }

    @Test
    void transferBalancesRemainUnchangedAfterRollback() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");
        accounts.deposit(alice.id(), 500L);

        assertThatThrownBy(() -> transfers.transfer(
                new TransferRequest(alice.id(), bob.id(), 600L),
                "rollback-balances-001"
        )).isInstanceOf(WalletException.class);

        assertThat(accounts.balance(alice.id()).balancePaise()).isEqualTo(500L);
        assertThat(accounts.balance(bob.id()).balancePaise()).isZero();
    }

}
