package com.finbank;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public final class CurrentAccount extends BankAccount {
    private final BigDecimal overdraftLimit;

    public CurrentAccount(String owner, BigDecimal openingBalance, BigDecimal overdraftLimit) {
        this(null, owner, openingBalance, overdraftLimit, LocalDateTime.now());
    }

    public CurrentAccount(Long id, String owner, BigDecimal balance, BigDecimal overdraftLimit, LocalDateTime createdAt) {
        super(id, owner, balance, createdAt);
        if (overdraftLimit == null || overdraftLimit.signum() < 0) throw new IllegalArgumentException("Overdraft limit cannot be negative.");
        this.overdraftLimit = overdraftLimit.setScale(2, RoundingMode.HALF_UP);
    }

    @Override public String getType() { return "CURRENT"; }
    @Override public BigDecimal deposit(BigDecimal amount) {
        return getBalance().add(positiveAmount(amount)).setScale(2, RoundingMode.HALF_UP);
    }
    @Override public BigDecimal withdraw(BigDecimal amount) {
        BigDecimal value = positiveAmount(amount);
        BigDecimal next = getBalance().subtract(value).setScale(2, RoundingMode.HALF_UP);
        if (next.compareTo(overdraftLimit.negate()) < 0) throw new IllegalArgumentException("Withdrawal exceeds the current-account overdraft limit.");
        return next;
    }
    @Override public BigDecimal calculateInterest() { return BigDecimal.ZERO.setScale(2); }
    @Override public String getTerms() { return "overdraft limit $" + overdraftLimit; }
    public BigDecimal getOverdraftLimit() { return overdraftLimit; }
}