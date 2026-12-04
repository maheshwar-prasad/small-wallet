package com.safe.wallet;

import com.safe.wallet.models.ApiModels.AccountResponse;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

import org.springframework.dao.DataIntegrityViolationException;

/**
 * @author Maheshwar Prasad
 * @since 2026-12-04
 */

class WalletDatabaseConstraintTest extends WalletIntegrationTestBase {

    @Test
    void databaseConstraintRejectsNegativeBalance() {
        AccountResponse alice = accounts.create("Alice");

        assertThatThrownBy(() -> jdbc.update(
                "UPDATE accounts SET balance_paise = -1 WHERE id = ?",
                alice.id()
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThat(accounts.balance(alice.id()).balancePaise()).isZero();
    }

    @Test
    void databaseConstraintRejectsNonPositiveTransferAmount() {
        AccountResponse alice = accounts.create("Alice");
        AccountResponse bob = accounts.create("Bob");

        assertThatThrownBy(() -> jdbc.update(
                "INSERT INTO wallet_transfers(id, from_account_id, to_account_id, amount_paise) "
                        + "VALUES (?, ?, ?, ?)",
                "invalid-transfer",
                alice.id(),
                bob.id(),
                0L
        )).isInstanceOf(DataIntegrityViolationException.class);

        assertThat(countTransfers()).isZero();
    }

}
