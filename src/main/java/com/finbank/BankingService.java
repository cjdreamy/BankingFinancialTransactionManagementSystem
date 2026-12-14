package com.finbank;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

/** Application use cases shared by the console UI and tests. */
public final class BankingService {
    private final BankingRepository repository;

    public BankingService(BankingRepository repository) { this.repository = repository; }

    public long openAccount(BankAccount account) throws SQLException { return repository.createAccount(account); }
    public List<BankAccount> getAccounts() throws SQLException { return repository.findAllAccounts(); }

    public void deposit(BankAccount account, BigDecimal amount) throws SQLException {
        BigDecimal next = account.deposit(amount);
        BigDecimal postedAmount = amount.setScale(2, RoundingMode.HALF_UP);
        repository.recordTransaction(account, next, "DEPOSIT", postedAmount, "Cash deposit");
    }

    public void withdraw(BankAccount account, BigDecimal amount) throws SQLException {
        BigDecimal next = account.withdraw(amount);
        BigDecimal postedAmount = amount.setScale(2, RoundingMode.HALF_UP);
        repository.recordTransaction(account, next, "WITHDRAWAL", postedAmount, "Cash withdrawal");
    }

    public BigDecimal applyInterest(BankAccount account) throws SQLException {
        BigDecimal interest = account.calculateInterest();
        if (interest.signum() > 0) {
            BigDecimal next = account.getBalance().add(interest);
            repository.recordTransaction(account, next, "INTEREST", interest, "Interest credit");
        }
        return interest;
    }

    public List<Transaction> getHistory(BankAccount account) throws SQLException {
        if (account.getId() == null) throw new IllegalArgumentException("Save the account before requesting its history.");
        return repository.findTransactions(account.getId());
    }

    public void createDemoAccounts() throws SQLException {
        if (repository.countAccounts() != 0) return;
        openAccount(new SavingsAccount("Jordan Lee", new BigDecimal("1500.00")));
        openAccount(new CurrentAccount("Morgan Patel", new BigDecimal("800.00"), new BigDecimal("500.00")));
        openAccount(new FixedDepositAccount("Taylor Kim", new BigDecimal("5000.00"), LocalDate.now().plusMonths(12)));
    }
}