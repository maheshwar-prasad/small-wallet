package com.safe.wallet.api.service.impl;

import com.safe.wallet.models.ApiModels.TransferRequest;
import com.safe.wallet.models.ApiModels.TransferResponse;
import com.safe.wallet.error.WalletException;
import com.safe.wallet.api.service.TransferService;
import com.safe.wallet.api.service.TransferWorker;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * @author Maheshwar Prasad
 * @since 2026-12-04
 */

@RequiredArgsConstructor
@Service
public class TransferServiceImpl implements TransferService {

    private final TransferWorker worker;
    private final JdbcTemplate jdbc;

    @Override
    public TransferResponse transfer(TransferRequest request, String key) {

        // Validate idempotency key
        if (key != null && (key.isBlank() || key.length() > 120)) {

            throw new WalletException(HttpStatus.BAD_REQUEST, "INVALID_IDEMPOTENCY_KEY", "Idempotency-Key must contain 1 to 120 characters");
        }

        // Generate request hash
        String hash = hash(request.fromAccountId() + "|" + request.toAccountId() + "|" + request.amountPaise());

        try {

            return worker.execute(request, key, hash);

        } catch (DuplicateKeyException duplicate) {

            // Without an idempotency key,
            // do not perform replay lookup.
            if (key == null) {
                throw duplicate;
            }

            // Replay previously completed transfer
            return jdbc.query("SELECT request_hash, transfer_id, " + "from_account_id, to_account_id, amount_paise " + "FROM idempotency_records " + "WHERE idempotency_key = ?",

                    rs -> {

                        if (!rs.next()) {
                            throw duplicate;
                        }

                        // Same key, different request
                        if (!hash.equals(rs.getString("request_hash"))) {

                            throw new WalletException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED", "This idempotency key was already used " + "with a different request");
                        }

                        return new TransferResponse(rs.getString("transfer_id"), rs.getString("from_account_id"), rs.getString("to_account_id"), rs.getLong("amount_paise"), "COMPLETED");
                    }, key);
        }
    }

    private String hash(String value) {

        try {

            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(e);
        }
    }
}
