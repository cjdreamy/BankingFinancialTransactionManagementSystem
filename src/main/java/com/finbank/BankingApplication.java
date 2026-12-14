package com.finbank;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Scanner;

public final class BankingApplication {
    private BankingApplication() { }

    public static void main(String[] args) {
        boolean demo = List.of(args).contains("--demo");
        String jdbcUrl = System.getenv().getOrDefault("BANK_DB_URL", "jdbc:mariadb://localhost:3306/novaEcommerce");
        String dbUser = System.getenv("BANK_DB_USER");
        String dbPassword = System.getenv("BANK_DB_PASSWORD");
        if (dbUser == null || dbPassword == null) {
            System.err.println("Set BANK_DB_USER and BANK_DB_PASSWORD before starting the application.");
            System.exit(1);
            return;
        }
        try (BankingRepository repository = new BankingRepository(jdbcUrl, dbUser, dbPassword); Scanner scanner = new Scanner(System.in)) {
            BankingService service = new BankingService(repository);
            if (demo) service.createDemoAccounts();
            System.out.println("Banking & Financial Transaction Management System (MariaDB/JDBC)");
            runMenu(scanner, service);
        } catch (SQLException exception) {
            System.err.println("Database error: " + exception.getMessage());
            System.exit(1);
        }
    }

    private static void runMenu(Scanner scanner, BankingService service) throws SQLException {
        while (true) {
            System.out.println("\n1 List accounts  2 Open account  3 Deposit  4 Withdraw  5 Calculate/apply interest  6 Transaction history  0 Exit");
            System.out.print("Select: ");
            String choice = scanner.nextLine().trim();
            try {
                switch (choice) {
                    case "1" -> listAccounts(service);
                    case "2" -> openAccount(scanner, service);
                    case "3" -> transact(scanner, service, true);
                    case "4" -> transact(scanner, service, false);
                    case "5" -> applyInterest(scanner, service);
                    case "6" -> showHistory(scanner, service);
                    case "0" -> { System.out.println("Goodbye."); return; }
                    default -> System.out.println("Choose one of the listed options.");
                }
            } catch (IllegalArgumentException exception) {
                System.out.println("Transaction rejected: " + exception.getMessage());
            }
        }
    }

    private static void listAccounts(BankingService service) throws SQLException {
        List<BankAccount> accounts = service.getAccounts();
        if (accounts.isEmpty()) System.out.println("No accounts yet.");
        else accounts.forEach(System.out::println);
    }

    private static void openAccount(Scanner scanner, BankingService service) throws SQLException {
        System.out.print("Holder name: "); String owner = scanner.nextLine();
        System.out.print("Type (1 Savings, 2 Current, 3 Fixed deposit): "); String type = scanner.nextLine().trim();
        System.out.print("Opening deposit: $"); BigDecimal opening = new BigDecimal(scanner.nextLine().trim());
        BankAccount account = switch (type) {
            case "1" -> new SavingsAccount(owner, opening);
            case "2" -> {
                System.out.print("Overdraft limit: $");
                yield new CurrentAccount(owner, opening, new BigDecimal(scanner.nextLine().trim()));
            }
            case "3" -> {
                System.out.print("Maturity date (YYYY-MM-DD): ");
                yield new FixedDepositAccount(owner, opening, LocalDate.parse(scanner.nextLine().trim()));
            }
            default -> throw new IllegalArgumentException("Unknown account type.");
        };
        long id = service.openAccount(account);
        System.out.println("Created account #" + id + ".");
    }

    private static void transact(Scanner scanner, BankingService service, boolean deposit) throws SQLException {
        BankAccount account = selectAccount(scanner, service);
        System.out.print("Amount: $"); BigDecimal amount = new BigDecimal(scanner.nextLine().trim());
        if (deposit) service.deposit(account, amount); else service.withdraw(account, amount);
        System.out.println("Success. Updated balance: $" + account.getBalance());
    }

    private static void applyInterest(Scanner scanner, BankingService service) throws SQLException {
        BankAccount account = selectAccount(scanner, service);
        BigDecimal interest = service.applyInterest(account);
        System.out.println("Interest calculated: $" + interest + ". Balance: $" + account.getBalance());
    }

    private static void showHistory(Scanner scanner, BankingService service) throws SQLException {
        BankAccount account = selectAccount(scanner, service);
        List<Transaction> history = service.getHistory(account);
        if (history.isEmpty()) System.out.println("No transactions recorded.");
        history.forEach(transaction -> System.out.printf("%s | %-10s | $%s | balance $%s | %s%n",
                transaction.createdAt(), transaction.type(), transaction.amount(), transaction.balanceAfter(), transaction.description()));
    }

    private static BankAccount selectAccount(Scanner scanner, BankingService service) throws SQLException {
        listAccounts(service);
        System.out.print("Account ID: ");
        long id = Long.parseLong(scanner.nextLine().trim());
        return service.getAccounts().stream().filter(account -> account.getId() == id).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Account not found."));
    }
}