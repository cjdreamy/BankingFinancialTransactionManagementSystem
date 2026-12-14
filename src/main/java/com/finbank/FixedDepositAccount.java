package com.finbank;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

public final class FixedDepositAccount extends BankAccount {
    public static final BigDecimal ANNUAL_RATE = new BigDecimal("0.060");
    private final LocalDate maturityDate;

    public FixedDepositAccount(String owner, BigDecimal principal, LocalDate maturityDate) {
        this(null, owner, principal, maturityDate, LocalDateTime.now());
    }

    public FixedDepositAccount(Long id, String owner, BigDecimal balance, LocalDate maturityDate, LocalDateTime createdAt) {
        super(id, owner, balance, createdAt);
        if (maturityDate == null || !maturityDate.isAfter(getCreatedAt().toLocalDate())) {
            throw new IllegalArgumentException("Maturity date must be after the account opening date.");
        }
        this.maturityDate = maturityDate;
    }

    @Override public String getType() { return "FIXED_DEPOSIT"; }
    @Override public BigDecimal deposit(BigDecimal amount) {
        positiveAmount(amount);
        throw new IllegalArgumentException("Additional deposits are not allowed on a fixed deposit.");
    }
    @Override public BigDecimal withdraw(BigDecimal amount) {
        BigDecimal value = positiveAmount(amount);
        if (LocalDate.now().isBefore(maturityDate)) throw new IllegalArgumentException("Fixed deposit cannot be withdrawn before " + maturityDate + ".");
        if (value.compareTo(getBalance()) > 0) throw new IllegalArgumentException("Insufficient funds in fixed deposit.");
        return getBalance().subtract(value).setScale(2, RoundingMode.HALF_UP);
    }
    @Override public BigDecimal calculateInterest() {
        long months = Math.max(1, ChronoUnit.MONTHS.between(getCreatedAt().toLocalDate(), maturityDate));
        return getBalance().multiply(ANNUAL_RATE).multiply(BigDecimal.valueOf(months))
                .divide(new BigDecimal("12"), 2, RoundingMode.HALF_UP);
    }
    @Override public String getTerms() { return "matures " + maturityDate + ", annual rate " + ANNUAL_RATE.multiply(new BigDecimal("100")) + "%"; }
    public LocalDate getMaturityDate() { return maturityDate; }
}