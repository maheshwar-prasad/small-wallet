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

class TransferServiceImplTest extends WalletIntegrationTestBase {

    @Test
    void sameIdempotencyKeyDoesNotTransferTwice() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");
        accounts.deposit(alice.id(), 5_000L);

        TransferRequest request = new TransferRequest(alice.id(), bob.id(), 1_000L);

        TransferResponse first = transfers.transfer(request, "same-key-001");
        TransferResponse replay = transfers.transfer(request, "same-key-001");

        assertThat(replay.transferId()).isEqualTo(first.transferId());
        assertThat(accounts.balance(alice.id()).balancePaise()).isEqualTo(4_000L);
        assertThat(accounts.balance(bob.id()).balancePaise()).isEqualTo(1_000L);
        assertThat(countTransfers()).isEqualTo(1);
        assertThat(countIdempotencyRecords("same-key-001")).isEqualTo(1);
    }

    @Test
    void sameIdempotencyKeyWithDifferentRequestIsRejected() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");
        accounts.deposit(alice.id(), 5_000L);

        TransferRequest firstRequest = new TransferRequest(alice.id(), bob.id(), 1_000L);
        TransferRequest differentRequest = new TransferRequest(alice.id(), bob.id(), 2_000L);

        transfers.transfer(firstRequest, "reused-key-001");

        assertThatThrownBy(() -> transfers.transfer(differentRequest, "reused-key-001"))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("different request");

        assertThat(accounts.balance(alice.id()).balancePaise()).isEqualTo(4_000L);
        assertThat(accounts.balance(bob.id()).balancePaise()).isEqualTo(1_000L);
        assertThat(countTransfers()).isEqualTo(1);
    }

    @Test
    void transferWorksWithoutOptionalIdempotencyKey() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");
        accounts.deposit(alice.id(), 2_000L);

        TransferResponse result = transfers.transfer(
                new TransferRequest(alice.id(), bob.id(), 500L),
                null
        );

        assertThat(result.status()).isEqualTo("COMPLETED");
        assertThat(accounts.balance(alice.id()).balancePaise()).isEqualTo(1_500L);
        assertThat(accounts.balance(bob.id()).balancePaise()).isEqualTo(500L);
        assertThat(countTransfers()).isEqualTo(1);
    }

    @Test
    void blankIdempotencyKeyIsRejected() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");
        accounts.deposit(alice.id(), 2_000L);

        assertThatThrownBy(() -> transfers.transfer(
                new TransferRequest(alice.id(), bob.id(), 100L),
                " "
        ))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("Idempotency-Key");

        assertThat(accounts.balance(alice.id()).balancePaise()).isEqualTo(2_000L);
        assertThat(countTransfers()).isZero();
    }

    @Test
    void idempotencyKeyLongerThan120CharactersIsRejected() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");

        String longKey = "a".repeat(121);

        assertThatThrownBy(() -> transfers.transfer(
                new TransferRequest(alice.id(), bob.id(), 100L),
                longKey
        ))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("1 to 120 characters");

        assertThat(countTransfers()).isZero();
    }

}
