package com.safe.wallet;

import com.safe.wallet.api.service.AccountService;
import com.safe.wallet.api.service.TransferService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
/**
 * @author Maheshwar Prasad
 * @since 2026-12-04
 */

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:wallettest;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.sql.init.mode=always"
})
public abstract class WalletIntegrationTestBase {

    @Autowired protected AccountService accounts;
    @Autowired protected TransferService transfers;
    @Autowired protected JdbcTemplate jdbc;
    @Autowired protected PlatformTransactionManager transactionManager;

    @BeforeEach
    void cleanDatabase() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            jdbc.update("DELETE FROM wallet_transfers");
            jdbc.update("DELETE FROM idempotency_records");
            jdbc.update("DELETE FROM accounts");
        });
    }

    protected int countTransfers() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM wallet_transfers", Integer.class);
    }

    protected int countIdempotencyRecords(String key) {
        return jdbc.queryForObject(
                "SELECT COUNT(*) FROM idempotency_records WHERE idempotency_key = ?",
                Integer.class, key);
    }

    protected int countAllIdempotencyRecords() {
        return jdbc.queryForObject("SELECT COUNT(*) FROM idempotency_records", Integer.class);
    }
}
