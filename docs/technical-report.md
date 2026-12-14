# Technical Report: Banking and Financial Transaction Management System

**Project:** 1 — Banking and Financial Transaction Management System  
**Language:** Java 17+  
**Persistence:** SQLite through JDBC  
**Purpose:** Demonstrate object-oriented reuse, polymorphism, transaction validation, and durable transaction history.

<div style="page-break-after: always;"></div>

## 1. Introduction and requirements

The application models a small bank that manages Savings, Current, and Fixed Deposit accounts. It supports opening accounts, deposits, withdrawals, interest calculation and credit, account listing, and transaction-history display. Invalid requests—such as non-positive amounts, withdrawals beyond the available funds, or early Fixed Deposit withdrawals—are rejected with a clear message. This implementation is an educational example, not a real banking service.

The central design requirement is that banking operations work against a common account abstraction while each account type enforces its own rules. A caller can hold all three account types as `BankAccount` references and invoke the same methods. Java's dynamic dispatch selects the correct implementation without branching on account type in the service layer. This makes the domain extensible: a future account type can add its own rules by implementing the same abstract operations.

All monetary amounts use `BigDecimal`, rounded to two decimal places. This avoids binary floating-point representation errors that are inappropriate for currency arithmetic. The sample currency is represented with a dollar sign for display only; no currency conversion is provided.

<div style="page-break-after: always;"></div>

## 2. Design and object model

`BankAccount` is an abstract base class containing the common account ID, holder name, balance, and creation timestamp. It declares polymorphic `deposit`, `withdraw`, `calculateInterest`, and `getType` operations. The account operation methods validate input and return the resulting balance; the service persists that proposed balance and only then updates the in-memory object.

`SavingsAccount` permits positive deposits and withdrawals that do not exceed the balance. Its example annual interest rate is 3.5%. `CurrentAccount` allows the balance to become negative up to a configured overdraft limit and does not earn interest. `FixedDepositAccount` accepts its initial principal only, disallows withdrawals until the maturity date, and estimates simple interest at 6% per year prorated by whole months. These are explicit classroom assumptions rather than universal banking rules.

`BankingService` coordinates user use cases and is independent of console input. `BankingRepository` contains JDBC operations and maps SQL rows back to the appropriate subclass. `BankingApplication` provides the menu and translates input into service calls. `Transaction` is an immutable record representing a ledger entry with type, amount, balance after the operation, description, and timestamp. The class diagram is supplied in `docs/uml-class-diagram.puml`.

<div style="page-break-after: always;"></div>

## 3. JDBC persistence and transaction handling

SQLite was selected because it is a file-based relational database requiring no separate server for this single-user demonstration. The Maven build supplies the Xerial SQLite JDBC driver. On startup, `BankingRepository` opens `jdbc:sqlite:banking.db` and creates the schema if it does not exist. The `accounts` table stores a discriminator (`account_type`) and the attributes needed to rebuild each subtype. The `transactions` table stores each successful balance-changing operation and references its account with a foreign key. A compound index supports account-specific history lookups.

SQL statements that include user values use `PreparedStatement` parameters. Depositing, withdrawing, or crediting interest updates the account balance and inserts a corresponding ledger row inside one JDBC transaction. If either database operation fails, the transaction is rolled back and the account's in-memory balance remains unchanged. Failed validation is rejected before SQL is issued, so invalid transactions do not appear in the ledger. Account creation is persisted separately; the initial balance is represented in the account row, while transaction history records subsequent operations.

The executable schema is available at `database/schema.sql`. Running `mvn exec:java` initializes it automatically. Database records survive application restarts as long as the local `banking.db` file is retained.

<div style="page-break-after: always;"></div>

## 4. Demonstration, tests, and limitations

The optional `--demo` argument seeds one account of each subtype when the database is empty: a Savings Account, a Current Account with an overdraft limit, and a Fixed Deposit Account with a one-year maturity. The interactive menu can list accounts, open another account, deposit, withdraw, apply interest, and display a selected account's ledger.

JUnit tests in `BankAccountTest` exercise a `List<BankAccount>` containing each concrete class, demonstrating dynamic dispatch for deposits and interest calculations. They also verify insufficient-funds behavior, overdraft boundaries, Fixed Deposit lock-in, and amount validation. `BankingRepositoryTest` uses a temporary SQLite file to verify JDBC account creation, durable balance updates, and transaction-history retrieval. Run all tests with `mvn test`.

The system intentionally omits authentication, authorization, encryption, customer identity verification, account closure, transfer workflows, automatic interest schedules, concurrency control for multiple application instances, and production-grade auditing. The simple-interest and fixed whole-month rules are transparent assumptions for the assignment. A production system would require security review, stronger controls, reconciliation, schema migrations, operational monitoring, and domain rules approved by the relevant financial institution.

## 5. Conclusion

The project meets the requested demonstration goals with an extensible account hierarchy and dynamic method overriding, a menu-driven demonstration of three account types, validated financial operations, and relational persistence using JDBC. The transaction ledger and atomic balance update provide a useful foundation for explaining database consistency alongside object-oriented design. Build and execution steps are documented in the project README.