package com.finbank;

import java.math.BigDecimal;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** MariaDB-backed JDBC persistence for accounts and their immutable transaction ledger. */
public final class BankingRepository implements AutoCloseable {
    private final Connection connection;
    private final boolean sqlite;

    public BankingRepository(String jdbcUrl) throws SQLException {
        connection = DriverManager.getConnection(jdbcUrl);
        sqlite = jdbcUrl.startsWith("jdbc:sqlite:");
        initializeSchema();
    }

    public BankingRepository(String jdbcUrl, String username, String password) throws SQLException {
        connection = DriverManager.getConnection(jdbcUrl, username, password);
        sqlite = jdbcUrl.startsWith("jdbc:sqlite:");
        initializeSchema();
    }

    private void initializeSchema() throws SQLException {
        try (Statement statement = connection.createStatement()) {
            if (sqlite) {
                statement.execute("PRAGMA foreign_keys = ON");
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS bank_accounts (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        owner TEXT NOT NULL,
                        account_type TEXT NOT NULL,
                        balance DECIMAL(19,2) NOT NULL,
                        overdraft_limit DECIMAL(19,2),
                        maturity_date TEXT,
                        created_at TEXT NOT NULL
                    )
                    """);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS bank_transactions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        account_id INTEGER NOT NULL REFERENCES bank_accounts(id),
                        transaction_type TEXT NOT NULL,
                        amount DECIMAL(19,2) NOT NULL,
                        balance_after DECIMAL(19,2) NOT NULL,
                        description TEXT NOT NULL,
                        created_at TEXT NOT NULL
                    )
                    """);
                statement.execute("CREATE INDEX IF NOT EXISTS idx_bank_transactions_account_time ON bank_transactions(account_id, created_at)");
            } else {
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS bank_accounts (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        owner VARCHAR(200) NOT NULL,
                        account_type VARCHAR(30) NOT NULL,
                        balance DECIMAL(19,2) NOT NULL,
                        overdraft_limit DECIMAL(19,2) NULL,
                        maturity_date DATE NULL,
                        created_at DATETIME(6) NOT NULL
                    ) ENGINE=InnoDB
                    """);
                statement.execute("""
                    CREATE TABLE IF NOT EXISTS bank_transactions (
                        id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
                        account_id BIGINT NOT NULL,
                        transaction_type VARCHAR(30) NOT NULL,
                        amount DECIMAL(19,2) NOT NULL,
                        balance_after DECIMAL(19,2) NOT NULL,
                        description VARCHAR(255) NOT NULL,
                        created_at DATETIME(6) NOT NULL,
                        CONSTRAINT fk_bank_transactions_account FOREIGN KEY (account_id) REFERENCES bank_accounts(id),
                        INDEX idx_bank_transactions_account_time (account_id, created_at)
                    ) ENGINE=InnoDB
                    """);
            }
        }
    }

    public synchronized long createAccount(BankAccount account) throws SQLException {
        String sql = "INSERT INTO bank_accounts(owner, account_type, balance, overdraft_limit, maturity_date, created_at) VALUES(?,?,?,?,?,?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, account.getOwner());
            statement.setString(2, account.getType());
            statement.setBigDecimal(3, account.getBalance());
            if (account instanceof CurrentAccount current) statement.setBigDecimal(4, current.getOverdraftLimit());
            else statement.setNull(4, Types.DECIMAL);
            if (account instanceof FixedDepositAccount fixed) {
                if (sqlite) statement.setString(5, fixed.getMaturityDate().toString());
                else statement.setDate(5, Date.valueOf(fixed.getMaturityDate()));
            }
            else statement.setNull(5, Types.VARCHAR);
            if (sqlite) statement.setString(6, account.getCreatedAt().toString());
            else statement.setTimestamp(6, Timestamp.valueOf(account.getCreatedAt()));
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (!keys.next()) throw new SQLException("Database did not return an account ID.");
                long id = keys.getLong(1);
                account.assignId(id);
                return id;
            }
        }
    }

    /** Atomically writes the new balance and its matching ledger entry. */
    public synchronized void recordTransaction(BankAccount account, BigDecimal nextBalance,
                                                String type, BigDecimal amount, String description) throws SQLException {
        BigDecimal oldBalance = account.getBalance();
        connection.setAutoCommit(false);
           try (PreparedStatement update = connection.prepareStatement("UPDATE bank_accounts SET balance=? WHERE id=?");
               PreparedStatement insert = connection.prepareStatement("INSERT INTO bank_transactions(account_id, transaction_type, amount, balance_after, description, created_at) VALUES(?,?,?,?,?,?)")) {
            update.setBigDecimal(1, nextBalance);
            update.setLong(2, account.getId());
            if (update.executeUpdate() != 1) throw new SQLException("Account no longer exists.");
            insert.setLong(1, account.getId());
            insert.setString(2, type);
            insert.setBigDecimal(3, amount);
            insert.setBigDecimal(4, nextBalance);
            insert.setString(5, description);
            if (sqlite) insert.setString(6, LocalDateTime.now().toString());
            else insert.setTimestamp(6, Timestamp.valueOf(LocalDateTime.now()));
            insert.executeUpdate();
            connection.commit();
            account.setBalance(nextBalance);
        } catch (SQLException | RuntimeException exception) {
            connection.rollback();
            account.setBalance(oldBalance);
            throw exception;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    public synchronized List<BankAccount> findAllAccounts() throws SQLException {
        List<BankAccount> accounts = new ArrayList<>();
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery("SELECT * FROM bank_accounts ORDER BY id")) {
            while (result.next()) {
                long id = result.getLong("id");
                String owner = result.getString("owner");
                BigDecimal balance = result.getBigDecimal("balance");
                LocalDateTime createdAt = sqlite
                    ? LocalDateTime.parse(result.getString("created_at"))
                    : result.getTimestamp("created_at").toLocalDateTime();
                String type = result.getString("account_type");
                switch (type) {
                    case "SAVINGS" -> accounts.add(new SavingsAccount(id, owner, balance, createdAt));
                    case "CURRENT" -> accounts.add(new CurrentAccount(id, owner, balance, result.getBigDecimal("overdraft_limit"), createdAt));
                    case "FIXED_DEPOSIT" -> accounts.add(new FixedDepositAccount(id, owner, balance,
                            sqlite ? LocalDate.parse(result.getString("maturity_date")) : result.getDate("maturity_date").toLocalDate(), createdAt));
                    default -> throw new SQLException("Unsupported account type in database: " + type);
                }
            }
        }
        return accounts;
    }

    public synchronized List<Transaction> findTransactions(long accountId) throws SQLException {
        List<Transaction> transactions = new ArrayList<>();
        try (PreparedStatement statement = connection.prepareStatement("SELECT * FROM bank_transactions WHERE account_id=? ORDER BY id")) {
            statement.setLong(1, accountId);
            try (ResultSet result = statement.executeQuery()) {
                while (result.next()) {
                    transactions.add(new Transaction(result.getLong("id"), result.getLong("account_id"),
                            result.getString("transaction_type"), result.getBigDecimal("amount"),
                            result.getBigDecimal("balance_after"), result.getString("description"),
                            sqlite ? LocalDateTime.parse(result.getString("created_at")) : result.getTimestamp("created_at").toLocalDateTime()));
                }
            }
        }
        return transactions;
    }

    public synchronized long countAccounts() throws SQLException {
        try (Statement statement = connection.createStatement(); ResultSet result = statement.executeQuery("SELECT COUNT(*) FROM bank_accounts")) {
            result.next();
            return result.getLong(1);
        }
    }

    @Override public synchronized void close() throws SQLException { connection.close(); }
}