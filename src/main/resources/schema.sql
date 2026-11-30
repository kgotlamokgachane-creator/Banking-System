-- Banking System schema (H2). Mirrors the Part A class diagram.

CREATE TABLE IF NOT EXISTS customers (
    customer_id    VARCHAR(10)  PRIMARY KEY,
    id_number      VARCHAR(20)  NOT NULL UNIQUE,
    first_name     VARCHAR(50),
    surname        VARCHAR(50),
    company_name   VARCHAR(100),
    address        VARCHAR(150) NOT NULL,
    phone          VARCHAR(20)  NOT NULL,
    username       VARCHAR(100) NOT NULL UNIQUE,
    password_hash  VARCHAR(200) NOT NULL,
    employed       BOOLEAN      NOT NULL DEFAULT FALSE
);

CREATE TABLE IF NOT EXISTS staff (
    staff_id       INT AUTO_INCREMENT PRIMARY KEY,
    full_name      VARCHAR(100) NOT NULL,
    username       VARCHAR(100) NOT NULL UNIQUE,
    password_hash  VARCHAR(200) NOT NULL
);

CREATE TABLE IF NOT EXISTS accounts (
    account_number   VARCHAR(12)   PRIMARY KEY,
    account_type     VARCHAR(12)   NOT NULL,
    customer_id      VARCHAR(10)   NOT NULL,
    balance          DECIMAL(15,2) NOT NULL DEFAULT 0,
    branch           VARCHAR(60)   NOT NULL,
    date_opened      DATE          NOT NULL,
    status           VARCHAR(10)   NOT NULL,
    initial_deposit  DECIMAL(15,2) NOT NULL DEFAULT 0,
    employer_name    VARCHAR(100),
    employer_address VARCHAR(150),
    overdraft_limit  DECIMAL(15,2) NOT NULL DEFAULT 0,
    FOREIGN KEY (customer_id) REFERENCES customers(customer_id)
);

CREATE TABLE IF NOT EXISTS transactions (
    transaction_id  INT AUTO_INCREMENT PRIMARY KEY,
    account_number  VARCHAR(12)   NOT NULL,
    tx_type         VARCHAR(12)   NOT NULL,
    amount          DECIMAL(15,2) NOT NULL,
    balance_after   DECIMAL(15,2) NOT NULL,
    tx_timestamp    TIMESTAMP     NOT NULL,
    note            VARCHAR(200),
    FOREIGN KEY (account_number) REFERENCES accounts(account_number)
)
