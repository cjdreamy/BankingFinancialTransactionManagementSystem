# Banking and Financial Transaction Management System

A Java 17+ console application demonstrating inheritance, runtime polymorphism, account-specific rules, and JDBC persistence with SQLite.

## Requirements

- JDK 17 or newer
- Maven 3.8+

## Build, test, and run

From the project directory:

```sh
mvn test
mvn exec:java
```

The application creates `banking.db` in the current directory on first launch. To prepopulate one Savings, Current, and Fixed Deposit account before opening the menu:

```sh
mvn exec:java -Dexec.args="--demo"
```

Demo seeding only runs when the database contains no accounts. Select `0` in the menu to exit.

## Account rules in this demonstration

| Type | Deposits | Withdrawals | Interest calculation |
| --- | --- | --- | --- |
| Savings | Any positive amount | Cannot exceed balance | 3.5% simple annual estimate |
| Current | Any positive amount | May use configured overdraft limit | No interest |
| Fixed deposit | Opening principal only | Locked until maturity; cannot exceed balance | 6.0% simple interest prorated by whole months to maturity |

Interest is explicitly calculated and credited through the menu; it is not automatically paid on a schedule. Rates and rules are educational examples, not financial advice.

## Database and design

The SQLite database contains `accounts` and `transactions` tables. Balances use `BigDecimal` in Java; JDBC writes an account's new balance and its ledger entry in one transaction. The schema is also provided in [database/schema.sql](database/schema.sql), and the class diagram is in [docs/uml-class-diagram.puml](docs/uml-class-diagram.puml). The implementation creates the same schema automatically when the repository opens.

See [docs/technical-report.md](docs/technical-report.md) for the short technical report and [src/test/java/com/finbank/BankAccountTest.java](src/test/java/com/finbank/BankAccountTest.java) for polymorphism and rule tests.

## Scope and limitations

This is a local educational simulation. It has no authentication, authorization, encryption, multi-user concurrency strategy, currency conversion, audit-log tamper protection, or production-grade account controls. Use the `--demo` option only against a disposable database if it is important to keep the current local records separate from sample data.