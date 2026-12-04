CREATE TABLE IF NOT EXISTS accounts (
  id VARCHAR(36) PRIMARY KEY,
  owner_name VARCHAR(120) NOT NULL,
  balance_paise BIGINT NOT NULL DEFAULT 0,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_account_balance CHECK (balance_paise >= 0)
);
CREATE TABLE IF NOT EXISTS wallet_transfers (
  id VARCHAR(36) PRIMARY KEY,
  from_account_id VARCHAR(36) NOT NULL,
  to_account_id VARCHAR(36) NOT NULL,
  amount_paise BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT chk_transfer_amount CHECK (amount_paise > 0),
  CONSTRAINT fk_transfer_from FOREIGN KEY (from_account_id) REFERENCES accounts(id),
  CONSTRAINT fk_transfer_to FOREIGN KEY (to_account_id) REFERENCES accounts(id)
);
CREATE TABLE IF NOT EXISTS idempotency_records (
  idempotency_key VARCHAR(120) PRIMARY KEY,
  request_hash VARCHAR(64) NOT NULL,
  transfer_id VARCHAR(36) NOT NULL,
  from_account_id VARCHAR(36) NOT NULL,
  to_account_id VARCHAR(36) NOT NULL,
  amount_paise BIGINT NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
