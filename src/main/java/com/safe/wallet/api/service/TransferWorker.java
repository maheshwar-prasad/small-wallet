package com.safe.wallet.api.service;

import com.safe.wallet.error.WalletException;
import com.safe.wallet.models.ApiModels.TransferRequest;
import com.safe.wallet.models.ApiModels.TransferResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * @author Maheshwar Prasad
 * @since 2026-12-04
 */
@RequiredArgsConstructor
@Service
public class TransferWorker {
    private final JdbcTemplate jdbc;

    @Transactional
    public TransferResponse execute(TransferRequest request, String key, String hash) {
        if (request.amountPaise() <= 0)
            throw new WalletException(HttpStatus.BAD_REQUEST, "INVALID_AMOUNT", "Amount must be greater than zero");
        if (request.fromAccountId().equals(request.toAccountId()))
            throw new WalletException(HttpStatus.BAD_REQUEST, "SAME_ACCOUNT", "Source and destination accounts must be different");

        String transferId = UUID.randomUUID().toString();
        // Insert first: a duplicate key waits for the original transaction, then fails without moving money twice.
        if (key != null)
            jdbc.update("INSERT INTO idempotency_records(idempotency_key,request_hash,transfer_id,from_account_id,to_account_id,amount_paise) VALUES(?,?,?,?,?,?)", key, hash, transferId, request.fromAccountId(), request.toAccountId(), request.amountPaise());

        // Always lock in a stable order to reduce deadlocks between opposite-direction transfers.
        List<String> ids = new ArrayList<>(List.of(request.fromAccountId(), request.toAccountId()));
        Collections.sort(ids);
        for (String id : ids) {
            List<String> found = jdbc.query("SELECT id FROM accounts WHERE id=? FOR UPDATE", (rs, row) -> rs.getString(1), id);
            if (found.isEmpty())
                throw new WalletException(HttpStatus.NOT_FOUND, "ACCOUNT_NOT_FOUND", "Account not found: " + id);
        }
        Long source = jdbc.queryForObject("SELECT balance_paise FROM accounts WHERE id=?", Long.class, request.fromAccountId());
        if (source < request.amountPaise())
            throw new WalletException(HttpStatus.CONFLICT, "INSUFFICIENT_FUNDS", "Insufficient balance for transfer");

        jdbc.update("UPDATE accounts SET balance_paise=balance_paise-? WHERE id=?", request.amountPaise(), request.fromAccountId());
        jdbc.update("UPDATE accounts SET balance_paise=balance_paise+? WHERE id=?", request.amountPaise(), request.toAccountId());
        jdbc.update("INSERT INTO wallet_transfers(id,from_account_id,to_account_id,amount_paise) VALUES(?,?,?,?)", transferId, request.fromAccountId(), request.toAccountId(), request.amountPaise());
        return new TransferResponse(transferId, request.fromAccountId(), request.toAccountId(), request.amountPaise(), "COMPLETED");
    }
}
