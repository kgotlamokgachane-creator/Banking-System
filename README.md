# Banking System (CSE202 Part B)

Java 21, JavaFX 21 GUI, H2 database through JDBC, JUnit 5 tests, built with Maven.

## Run it in IntelliJ IDEA
1. **File > Open**, select `pom.xml`, choose **Open as Project**. Wait for Maven to import (it downloads JavaFX, H2 and JUnit).
2. **File > Project Structure > Project**: set the SDK to JDK 21 (or newer).
3. Open `src/main/java/bank/view/Launcher.java` and click the green run arrow.
   Run **Launcher**, not MainApp. Starting MainApp directly gives "JavaFX runtime components are missing".
4. Tests: right-click `src/test/java` > **Run 'All Tests'**, or run `mvn test` in the terminal.

The database is created on first start in `./data/banking` and filled with 10 sample customers.
Delete the `data` folder to reset it.

## Logins
| Who | Username | Password |
|---|---|---|
| Bank staff | `staff` | `staff123` |
| Customers | `thabo`, `neo`, `lesedi`, `boitumelo`, `kagiso`, `tumelo`, `naledi`, `onkarabile`, `kalahari`, `okavango` | `password123` |

`neo` has an Investment application waiting for approval: log in as staff > Pending applications.

## Run it in GitHub Codespaces
The `.devcontainer` folder installs Java 21, Maven and a virtual desktop. After the Codespace builds:
open the **Ports** tab, open port **6080** (password `vscode`), then in a terminal run `mvn javafx:run`.
The window appears in that browser desktop.

## Layout (matches the marking scheme)
| Layer | Package | Contents |
|---|---|---|
| Core model | `bank.model` | `Account` (abstract), `SavingsAccount`, `InvestmentAccount`, `ChequeAccount`, `InterestBearing`, `Customer`, `Transaction`, `Staff`, enums |
| Boundary (GUI) | `bank.view` | `LoginView`, `RegisterView`, `CustomerDashboardView`, `StaffDashboardView`, dialogs. Display and input only. |
| Controllers | `bank.controller` | `LoginController`, `CustomerController`, `AccountController`, `StaffController` |
| Data access | `bank.dao` | `CustomerDAO`, `AccountDAO`, `TransactionDAO`, `StaffDAO` (all JDBC code) |
| Database | `src/main/resources/schema.sql` | tables: customers, staff, accounts, transactions |

Views only call controllers. Controllers validate input and call the model and DAOs. The model has no GUI or SQL code.

## Rules from the brief and the interview
- Savings: deposits, 0.05% monthly interest, no withdrawals.
- Investment: opens with at least BWP500.00, 5% monthly interest, deposits and withdrawals.
- Cheque: employed customers only (employer name and address recorded), overdraft up to BWP1000.00, no interest.
- A customer (person or company) can hold any number and mix of accounts.
- New accounts are applications: staff approve or reject, a rejected customer applies again. The opening deposit is credited on approval.
- Staff run the month-end interest (it is never automatic). An account is paid at most once per month; a failed save is retried 3 times, then that account is cancelled and listed.
- Staff search by ID number, account number or name. Transactions cannot be changed or reversed (the DAO has no update or delete for them).
- Balance and transaction are saved in one database transaction.
- Money is rounded to 2 decimal places. Passwords are salted PBKDF2 hashes and usernames are stored as SHA-256 hashes.

Open decision: the overdraft limit is `ChequeAccount.DEFAULT_OVERDRAFT_LIMIT` (BWP1000.00). Part A says the size is still to be confirmed with the client.
