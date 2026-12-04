package com.safe.wallet;
import com.safe.wallet.models.ApiModels.*;
import com.safe.wallet.service.AccountService;
import com.safe.wallet.service.TransferService;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;

/**
 * @author Maheshwar Prasad
 * @since 2026-12-04
 */

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:wallettest;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000"})
class WalletApiIntegrationTest {
  @Autowired
  AccountService accounts;
  @Autowired
  TransferService transfers;
  @Autowired
  JdbcTemplate jdbc;
  @Autowired
  PlatformTransactionManager txManager;

  @BeforeEach void clean() {
    new TransactionTemplate(txManager).executeWithoutResult(s -> {
      jdbc.update("DELETE FROM wallet_transfers");
      jdbc.update("DELETE FROM idempotency_records");
      jdbc.update("DELETE FROM accounts");
    });
  }

  @Test
  void successfulTransferMovesMoneyBetweenAccounts() {
    AccountResponse a=accounts.create("Alice"), b=accounts.create("Bob");
    accounts.deposit(a.id(),10_000);
    TransferResponse result=transfers.transfer(new TransferRequest(a.id(),b.id(),3_500L),"success-1");
    assertThat(result.status()).isEqualTo("COMPLETED");
    assertThat(accounts.balance(a.id()).balancePaise()).isEqualTo(6_500);
    assertThat(accounts.balance(b.id()).balancePaise()).isEqualTo(3_500);
  }

  @Test
  void transferIsRefusedWhenBalanceIsInsufficient() {
    AccountResponse a=accounts.create("Alice"), b=accounts.create("Bob");
    accounts.deposit(a.id(),1_000);
    assertThatThrownBy(() -> transfers.transfer(new TransferRequest(a.id(),b.id(),1_001L),"refused-1"))
      .hasMessageContaining("Insufficient balance");
    assertThat(accounts.balance(a.id()).balancePaise()).isEqualTo(1_000);
    assertThat(accounts.balance(b.id()).balancePaise()).isZero();
  }

  @Test
  void sameIdempotencyKeyDoesNotTransferTwice() {
    AccountResponse a=accounts.create("Alice"), b=accounts.create("Bob");
    accounts.deposit(a.id(),5_000);
    TransferRequest request=new TransferRequest(a.id(),b.id(),1_000L);
    TransferResponse first=transfers.transfer(request,"same-key");
    TransferResponse replay=transfers.transfer(request,"same-key");
    assertThat(replay.transferId()).isEqualTo(first.transferId());
    assertThat(accounts.balance(a.id()).balancePaise()).isEqualTo(4_000);
    assertThat(accounts.balance(b.id()).balancePaise()).isEqualTo(1_000);
  }

  @Test
  void concurrentTransfersPreserveTotalMoney() throws Exception {
    AccountResponse a=accounts.create("Alice"), b=accounts.create("Bob"), c=accounts.create("Charlie");
    accounts.deposit(a.id(),10_000);
    ExecutorService pool=Executors.newFixedThreadPool(8);
    try {
      CountDownLatch start=new CountDownLatch(1);
      CompletableFuture<?>[] tasks=new CompletableFuture[20];
      for(int i=0;i<20;i++) {
        final int n=i;
        tasks[i]=CompletableFuture.runAsync(() -> {
          try { start.await(); transfers.transfer(new TransferRequest(a.id(),(n%2==0?b.id():c.id()),100L),"parallel-"+n); }
          catch (InterruptedException e) { Thread.currentThread().interrupt(); throw new RuntimeException(e); }
        },pool);
      }
      start.countDown();
      CompletableFuture.allOf(tasks).join();
    } finally { pool.shutdownNow(); }
    long total=accounts.balance(a.id()).balancePaise()+accounts.balance(b.id()).balancePaise()+accounts.balance(c.id()).balancePaise();
    assertThat(total).isEqualTo(10_000);
    assertThat(accounts.balance(a.id()).balancePaise()).isEqualTo(8_000);
  }
}
