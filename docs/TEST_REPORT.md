# Integration and Unit Test Report

Run with `mvn test` (or IntelliJ: right-click `src/test/java` > Run 'All Tests').
Integration tests use a fresh in-memory H2 database per test and go through
controller -> model -> DAO (JDBC) -> database. The JavaFX screens call the same controller methods.

Fill the Result column after running, and paste the Maven summary line at the bottom.

## BankingIntegrationTest
| # | Scenario | What is checked | Result |
|---|---|---|---|
| 1 | Register and log in | Wrong password and unknown user refused; duplicate username and ID number refused; password and username stored hashed | |
| 2 | Registration validation | Missing name, short password, mismatched passwords, bad phone all refused | |
| 3 | Full customer journey | Apply (PENDING) > deposit refused > staff approve > opening deposit credited > deposit BWP250.50 > Savings withdrawal refused > bad amounts refused > history newest first > data still there through a new set of controllers | |
| 4 | Investment rules | Opening deposit below BWP500 refused; withdrawal reduces balance; withdrawal above balance refused | |
| 5 | Cheque rules | Non-working customer refused; missing employer refused; overdraft to -BWP500 allowed; past BWP1000 limit refused | |
| 6 | Rejected application | Staff reject; cannot be approved again or used; customer resubmits a new application | |
| 7 | Month-end interest | Investment 2000 > 2100.00; Savings 1000 > 1000.50; Cheque unchanged; second run in the same month pays nothing | |
| 8 | Staff search | Search by ID number, account number, part of a name (any case); no match gives an empty list; blank refused; history is read only | |
| 9 | Security boundaries | A customer cannot touch another customer's account; customer cannot use staff functions and vice versa; nothing works after logout | |
| 10 | Sample data | 10 customers, at least 15 accounts, transactions, 1 pending application; seeding twice adds nothing | |

## AccountModelTest (no database)
13 unit tests of the core model: withdrawal rules per account type, minimum opening deposit,
overdraft limit, interest rates, 2-decimal rounding, polymorphism, overloading, history balances.
Result: 13 passed, 0 failed (run during development with a stand-in test runner).

## Maven summary
`Tests run: __, Failures: __, Errors: __, Skipped: __`
