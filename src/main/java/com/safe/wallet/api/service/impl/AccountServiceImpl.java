package com.safe.wallet.api.service.impl;

import com.safe.wallet.models.ApiModels.AccountResponse;
import com.safe.wallet.models.ApiModels.BalanceResponse;
import com.safe.wallet.error.WalletException;
import com.safe.wallet.api.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * @author Maheshwar Prasad
 * @since 2026-12-04
 */

@RequiredArgsConstructor
@Service
public class AccountServiceImpl implements AccountService {

    private final JdbcTemplate jdbc;

    @Override
    @Transactional
    public AccountResponse create(String ownerName) {

        String id = UUID.randomUUID().toString();

        jdbc.update("INSERT INTO accounts(id, owner_name, balance_paise) VALUES (?, ?, 0)", id, ownerName);

        return new AccountResponse(id, ownerName, 0, Instant.now());
    }

    @Override
    @Transactional
    public BalanceResponse deposit(String id, long amount) {

        if (amount <= 0) {
            throw new WalletException(HttpStatus.BAD_REQUEST, "INVALID_AMOUNT", "Amount must be greater than zero");
        }
        int changed = jdbc.update("UPDATE accounts SET balance_paise = balance_paise + ? WHERE id = ?", amount, id);
        if (changed == 0) {
            throw notFound(id);
        }

        Long balance = jdbc.queryForObject("SELECT balance_paise FROM accounts WHERE id = ?", Long.class, id);

        return new BalanceResponse(id, balance);
    }

    @Override
    public BalanceResponse balance(String id) {

        return jdbc.query("SELECT balance_paise FROM accounts WHERE id = ?", rs -> {
            if (!rs.next()) {
                throw notFound(id);
            }

            return new BalanceResponse(id, rs.getLong(1));
        }, id);
    }

    private WalletException notFound(String id) {
        return new WalletException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account not found: " + id);
    }
}
