package com.finbank;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;

public final class SavingsAccount extends BankAccount {
    public static final BigDecimal ANNUAL_RATE = new BigDecimal("0.035");

    public SavingsAccount(String owner, BigDecimal openingBalance) {
        this(null, owner, openingBalance, LocalDateTime.now());
    }

    public SavingsAccount(Long id, String owner, BigDecimal balance, LocalDateTime createdAt) {
        super(id, owner, balance, createdAt);
    }

    @Override public String getType() { return "SAVINGS"; }
    @Override public BigDecimal deposit(BigDecimal amount) {
        return getBalance().add(positiveAmount(amount)).setScale(2, RoundingMode.HALF_UP);
    }
    @Override public BigDecimal withdraw(BigDecimal amount) {
        BigDecimal value = positiveAmount(amount);
        if (value.compareTo(getBalance()) > 0) throw new IllegalArgumentException("Insufficient funds in savings account.");
        return getBalance().subtract(value).setScale(2, RoundingMode.HALF_UP);
    }
    @Override public BigDecimal calculateInterest() {
        return getBalance().multiply(ANNUAL_RATE).setScale(2, RoundingMode.HALF_UP);
    }
    @Override public String getTerms() { return "annual rate " + ANNUAL_RATE.multiply(new BigDecimal("100")) + "%"; }
}