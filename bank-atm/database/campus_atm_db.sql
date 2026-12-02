CREATE DATABASE IF NOT EXISTS campus_atm_db;
USE campus_atm_db;

CREATE TABLE IF NOT EXISTS accounts (
    account_id INT AUTO_INCREMENT PRIMARY KEY,
    account_number VARCHAR(20) NOT NULL UNIQUE,
    customer_name VARCHAR(100) NOT NULL,
    pin_hash CHAR(64) NOT NULL,
    balance DECIMAL(12,2) NOT NULL CHECK (balance >= 0),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS transactions (
    transaction_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    account_id INT NOT NULL,
    transaction_type VARCHAR(20) NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    balance_after DECIMAL(12,2) NOT NULL,
    transaction_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (account_id) REFERENCES accounts(account_id)
) ENGINE=InnoDB;

-- Fictional lab accounts only; SHA-256 alone is not suitable for real PIN storage.
INSERT IGNORE INTO accounts (account_number, customer_name, pin_hash, balance) VALUES
    ('00010001', 'Alex Demo', SHA2('1234', 256), 100.00),
    ('00010002', 'Sam Demo', SHA2('5678', 256), 100.00);
