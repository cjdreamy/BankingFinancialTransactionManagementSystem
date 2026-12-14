package com.finbank;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BankAccountTest {
    @Test
    void polymorphicDepositAndInterestUseConcreteAccountRules() {
        List<BankAccount> accounts = List.of(
                new SavingsAccount("A", new BigDecimal("1000.00")),
                new CurrentAccount("B", new BigDecimal("1000.00"), new BigDecimal("250.00")),
                new FixedDepositAccount("C", new BigDecimal("1000.00"), LocalDate.now().plusMonths(12))
        );

        assertEquals(0, accounts.get(0).deposit(new BigDecimal("50")).compareTo(new BigDecimal("1050.00")));
        assertEquals(0, accounts.get(1).deposit(new BigDecimal("50")).compareTo(new BigDecimal("1050.00")));
        assertRejected(() -> accounts.get(2).deposit(new BigDecimal("50")), "Additional deposits");

        assertEquals(0, accounts.get(0).calculateInterest().compareTo(new BigDecimal("35.00")));
        assertEquals(0, accounts.get(1).calculateInterest().compareTo(new BigDecimal("0.00")));
        assertEquals(0, accounts.get(2).calculateInterest().compareTo(new BigDecimal("60.00")));
        assertEquals("SAVINGS", accounts.get(0).getType());
        assertEquals("CURRENT", accounts.get(1).getType());
        assertEquals("FIXED_DEPOSIT", accounts.get(2).getType());
    }

    @Test
    void savingsRejectsInsufficientBalanceAndCurrentEnforcesOverdraftLimit() {
        SavingsAccount savings = new SavingsAccount("Sam", new BigDecimal("100"));
        assertRejected(() -> savings.withdraw(new BigDecimal("100.01")), "Insufficient funds");
        assertEquals(0, savings.withdraw(new BigDecimal("40")).compareTo(new BigDecimal("60.00")));

        CurrentAccount current = new CurrentAccount("Alex", new BigDecimal("100"), new BigDecimal("50"));
        assertEquals(0, current.withdraw(new BigDecimal("150")).compareTo(new BigDecimal("-50.00")));
        assertRejected(() -> current.withdraw(new BigDecimal("150.01")), "overdraft limit");
    }

    @Test
    void fixedDepositCannotBeWithdrawnBeforeMaturity() {
        FixedDepositAccount fixed = new FixedDepositAccount("Pat", new BigDecimal("1000"), LocalDate.now().plusDays(30));
        assertRejected(() -> fixed.withdraw(new BigDecimal("10")), "cannot be withdrawn");
    }

    @Test
    void allAccountsRejectNonPositiveAmounts() {
        BankAccount savings = new SavingsAccount("Casey", new BigDecimal("10"));
        assertRejected(() -> savings.deposit(BigDecimal.ZERO), "greater than zero");
        assertRejected(() -> savings.withdraw(new BigDecimal("-1")), "greater than zero");
    }

    private static void assertRejected(Executable operation, String messageFragment) {
        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, operation);
        assertTrue(exception.getMessage().contains(messageFragment));
    }
}