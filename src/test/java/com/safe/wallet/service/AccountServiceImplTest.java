package com.safe.wallet.service;

import com.safe.wallet.WalletIntegrationTestBase;
import com.safe.wallet.error.WalletException;
import com.safe.wallet.models.ApiModels.AccountResponse;
import com.safe.wallet.models.ApiModels.BalanceResponse;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;

/**
 * @author Maheshwar Prasad
 * @since 2026-12-04
 */

class AccountServiceImplTest extends WalletIntegrationTestBase {

    @Test
    void createAccountStartsWithZeroBalance() {
        AccountResponse account = accounts.create("Alice");

        assertThat(account.id()).isNotBlank();
        assertThat(account.ownerName()).isEqualTo("Alice");
        assertThat(account.balancePaise()).isZero();

        BalanceResponse balance = accounts.balance(account.id());
        assertThat(balance.accountId()).isEqualTo(account.id());
        assertThat(balance.balancePaise()).isZero();
    }

    @Test
    void depositAddsMoneyToAccount() {
        AccountResponse account = accounts.create("Alice");

        BalanceResponse result = accounts.deposit(account.id(), 10_000L);

        assertThat(result.accountId()).isEqualTo(account.id());
        assertThat(result.balancePaise()).isEqualTo(10_000L);
        assertThat(accounts.balance(account.id()).balancePaise()).isEqualTo(10_000L);
    }

    @Test
    void depositRejectsZeroAmount() {
        AccountResponse account = accounts.create("Alice");

        assertThatThrownBy(() -> accounts.deposit(account.id(), 0L))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("greater than zero");

        assertThat(accounts.balance(account.id()).balancePaise()).isZero();
    }

    @Test
    void depositRejectsNegativeAmount() {
        AccountResponse account = accounts.create("Alice");

        assertThatThrownBy(() -> accounts.deposit(account.id(), -100L))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("greater than zero");

        assertThat(accounts.balance(account.id()).balancePaise()).isZero();
    }

    @Test
    void depositToMissingAccountIsRejected() {
        assertThatThrownBy(() -> accounts.deposit("missing-account", 100L))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("Account not found");
    }

    @Test
    void readingMissingAccountIsRejected() {
        assertThatThrownBy(() -> accounts.balance("missing-account"))
                .isInstanceOf(WalletException.class)
                .hasMessageContaining("Account not found");
    }

}
