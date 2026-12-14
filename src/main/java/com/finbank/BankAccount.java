package com.finbank;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

/** Base type for accounts; concrete classes define withdrawal, deposit and interest rules. */
public abstract class BankAccount {
    private Long id;
    private final String owner;
    private BigDecimal balance;
    private final LocalDateTime createdAt;

    protected BankAccount(Long id, String owner, BigDecimal balance, LocalDateTime createdAt) {
        if (owner == null || owner.isBlank()) throw new IllegalArgumentException("Account holder is required.");
        this.id = id;
        this.owner = owner.trim();
        this.balance = money(balance);
        this.createdAt = createdAt == null ? LocalDateTime.now() : createdAt;
        if (this.balance.signum() < 0) throw new IllegalArgumentException("Opening balance cannot be negative.");
    }

    public abstract String getType();
    public abstract BigDecimal deposit(BigDecimal amount);
    public abstract BigDecimal withdraw(BigDecimal amount);
    public abstract BigDecimal calculateInterest();
    public abstract String getTerms();

    protected final BigDecimal positiveAmount(BigDecimal amount) {
        BigDecimal normalized = money(amount);
        if (normalized.signum() <= 0) throw new IllegalArgumentException("Amount must be greater than zero.");
        return normalized;
    }

    protected static BigDecimal money(BigDecimal amount) {
        if (amount == null) throw new IllegalArgumentException("Amount is required.");
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    public Long getId() { return id; }
    public void assignId(long id) { this.id = id; }
    public String getOwner() { return owner; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = money(balance); }
    public LocalDateTime getCreatedAt() { return createdAt; }

    @Override
    public String toString() {
        return "#" + id + " | " + getType() + " | " + owner + " | balance $" + balance + " | " + getTerms();
    }
}