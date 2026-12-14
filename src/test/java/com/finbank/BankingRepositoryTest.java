package com.finbank;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BankingRepositoryTest {
    @TempDir Path tempDir;

    @Test
    void jdbcStoresAccountsBalancesAndTransactionHistory() throws SQLException {
        Path databaseFile = tempDir.resolve("bank-test.db");
        try (BankingRepository repository = new BankingRepository("jdbc:sqlite:" + databaseFile)) {
            BankingService service = new BankingService(repository);
            SavingsAccount account = new SavingsAccount("Jamie", new BigDecimal("200.00"));
            long id = service.openAccount(account);
            service.deposit(account, new BigDecimal("25.50"));

            List<BankAccount> persisted = service.getAccounts();
            assertEquals(1, persisted.size());
            assertEquals(id, persisted.get(0).getId());
            assertEquals(0, persisted.get(0).getBalance().compareTo(new BigDecimal("225.50")));
            List<Transaction> history = service.getHistory(persisted.get(0));
            assertEquals(1, history.size());
            assertEquals("DEPOSIT", history.get(0).type());
            assertEquals(0, history.get(0).balanceAfter().compareTo(new BigDecimal("225.50")));
        }
    }
}