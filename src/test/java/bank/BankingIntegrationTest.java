package bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bank.controller.Controllers;
import bank.controller.InterestRunResult;
import bank.controller.RegistrationRequest;
import bank.dao.AccountDAO;
import bank.dao.CustomerDAO;
import bank.dao.TransactionDAO;
import bank.model.Account;
import bank.model.AccountStatus;
import bank.model.Customer;
import bank.model.Transaction;
import bank.model.TransactionType;
import bank.util.BankException;
import bank.util.DataSeeder;
import bank.util.Database;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Integration tests: controller -> core model -> DAO (JDBC) -> database, using a fresh in-memory H2 database
 * for every test. The JavaFX views only call these same controller methods, so the flows below are the
 * flows the screens trigger.
 */
class BankingIntegrationTest {
    private Database db;
    private Controllers app;

    @BeforeEach
    void setUp() {
        db = Database.inMemory("bank" + UUID.randomUUID().toString().replace("-", ""));
        db.createSchema();
        DataSeeder.seedIfEmpty(db); // creates the staff login (and sample customers)
        app = Controllers.create(db);
    }

    // ---------- helpers ----------

    private void registerPerson(String username, String idNumber, boolean employed) {
        app.customers().register(new RegistrationRequest(false, "Test", "Person-" + username, "", idNumber,
                "Plot 1, Gaborone", "71234567", employed, username, "secret1", "secret1"));
    }

    private void loginCustomer(String username) {
        app.login().loginCustomer(username, "secret1");
    }

    private void loginStaff() {
        app.login().loginStaff("staff", "staff123");
    }

    /** Customer applies, staff approve, customer is logged in again. Returns the account number. */
    private String openApproved(String username, String type, String deposit) {
        loginCustomer(username);
        Account applied = app.accounts().applyForAccount(type, deposit, "Gaborone Main", "Acme Ltd", "Plot 2");
        loginStaff();
        app.staff().approve(applied.getAccountNumber());
        loginCustomer(username);
        return applied.getAccountNumber();
    }

    // ---------- tests ----------

    @Test
    @DisplayName("Register, then log in: wrong password refused, duplicates refused, password stored hashed")
    void registerAndLogin() {
        registerPerson("alice", "A1234567", true);
        assertThrows(BankException.class, () -> app.login().loginCustomer("alice", "wrong"));
        assertThrows(BankException.class, () -> app.login().loginCustomer("nobody", "secret1"));
        Customer c = app.login().loginCustomer("alice", "secret1");
        assertEquals("Test Person-alice", c.getDisplayName());

        assertThrows(BankException.class, () -> registerPerson("alice", "B7654321", true)); // same username
        assertThrows(BankException.class, () -> registerPerson("alice2", "A1234567", true)); // same ID number

        Customer stored = new CustomerDAO(db).findById(c.getCustomerId()).orElseThrow();
        assertNotEquals("secret1", stored.getPasswordHash());
        assertNotEquals("alice", stored.getUsername());
    }

    @Test
    @DisplayName("Registration validation")
    void registrationValidation() {
        assertThrows(BankException.class, () -> app.customers().register(new RegistrationRequest(false, "", "X",
                "", "A1234567", "addr", "71234567", true, "user1", "secret1", "secret1")));
        assertThrows(BankException.class, () -> app.customers().register(new RegistrationRequest(false, "A", "B",
                "", "A1234567", "addr", "71234567", true, "user1", "abc", "abc"))); // short password
        assertThrows(BankException.class, () -> app.customers().register(new RegistrationRequest(false, "A", "B",
                "", "A1234567", "addr", "71234567", true, "user1", "secret1", "different")));
        assertThrows(BankException.class, () -> app.customers().register(new RegistrationRequest(false, "A", "B",
                "", "A1234567", "addr", "phone!", true, "user1", "secret1", "secret1")));
    }

    @Test
    @DisplayName("Full flow: apply -> pending -> staff approve -> deposit -> withdraw refused -> history -> persisted")
    void fullCustomerJourney() {
        registerPerson("bobby", "B1234567", true);
        loginCustomer("bobby");
        Account applied = app.accounts().applyForAccount("Savings", "1000", "Gaborone Main", "", "");
        String number = applied.getAccountNumber();
        assertEquals(AccountStatus.PENDING, app.accounts().findMyAccounts(null).get(0).getStatus());
        assertThrows(BankException.class, () -> app.accounts().deposit(number, "100", "")); // not approved yet

        loginStaff();
        assertEquals(1, app.staff().getPendingApplications().size());
        app.staff().approve(number);
        assertTrue(app.staff().getPendingApplications().isEmpty());

        loginCustomer("bobby");
        assertEquals(1000.00, app.accounts().findMyAccounts(null).get(0).getBalance(), 0.001); // opening deposit
        assertEquals(1250.50, app.accounts().deposit(number, "250.50", ""), 0.001);
        assertThrows(BankException.class, () -> app.accounts().withdraw(number, "10")); // Savings
        assertThrows(BankException.class, () -> app.accounts().deposit(number, "-5", ""));
        assertThrows(BankException.class, () -> app.accounts().deposit(number, "abc", ""));

        List<Transaction> history = app.accounts().getHistory(number);
        assertEquals(2, history.size());
        assertEquals(250.50, history.get(0).getAmount(), 0.001); // newest first
        assertEquals("Opening deposit", history.get(1).getNote());
        assertTrue(history.get(0).isSaved());

        // a brand-new set of controllers on the same database sees the saved data
        Controllers fresh = Controllers.create(db);
        fresh.login().loginCustomer("bobby", "secret1");
        assertEquals(1250.50, fresh.accounts().findMyAccounts(null).get(0).getBalance(), 0.001);
        assertEquals(1250.50, fresh.accounts().getMyTotalBalance(), 0.001);
        assertEquals(2, new TransactionDAO(db).findByAccount(number).size());
    }

    @Test
    @DisplayName("Investment account rules end to end")
    void investmentRules() {
        registerPerson("carol", "C1234567", true);
        loginCustomer("carol");
        assertThrows(BankException.class,
                () -> app.accounts().applyForAccount("Investment", "400", "Main", "", "")); // below BWP500
        String number = openApproved("carol", "Investment", "1000");
        assertEquals(800.00, app.accounts().withdraw(number, "200"), 0.001);
        assertThrows(BankException.class, () -> app.accounts().withdraw(number, "5000")); // more than balance
        assertEquals(800.00, app.accounts().findMyAccounts(number).get(0).getBalance(), 0.001);
    }

    @Test
    @DisplayName("Cheque account rules end to end (employment, employer details, overdraft)")
    void chequeRules() {
        registerPerson("dave", "D1234567", false); // not working
        loginCustomer("dave");
        assertThrows(BankException.class,
                () -> app.accounts().applyForAccount("Cheque", "", "Main", "Acme", "Plot 2"));

        registerPerson("erin", "E1234567", true);
        loginCustomer("erin");
        assertThrows(BankException.class,
                () -> app.accounts().applyForAccount("Cheque", "", "Main", "", "")); // employer missing
        String number = openApproved("erin", "Cheque", "");
        assertEquals(-500.00, app.accounts().withdraw(number, "500"), 0.001);
        assertThrows(BankException.class, () -> app.accounts().withdraw(number, "600")); // past BWP1000 limit
        assertEquals(-500.00, app.accounts().findMyAccounts(null).get(0).getBalance(), 0.001);
    }

    @Test
    @DisplayName("A rejected application cannot be used and must be resubmitted")
    void rejectedApplication() {
        registerPerson("frank", "F1234567", true);
        loginCustomer("frank");
        String first = app.accounts().applyForAccount("Savings", "100", "Main", "", "").getAccountNumber();
        loginStaff();
        app.staff().reject(first);
        assertTrue(app.staff().getPendingApplications().isEmpty());
        assertThrows(BankException.class, () -> app.staff().approve(first)); // no longer pending

        loginCustomer("frank");
        assertEquals(AccountStatus.REJECTED, app.accounts().findMyAccounts(null).get(0).getStatus());
        assertThrows(BankException.class, () -> app.accounts().deposit(first, "50", ""));

        String second = app.accounts().applyForAccount("Savings", "100", "Main", "", "").getAccountNumber(); // resubmit
        assertNotEquals(first, second);
        assertEquals(2, app.accounts().findMyAccounts(null).size());
    }

    @Test
    @DisplayName("Month-end interest: 5% Investment, 0.05% Savings, none for Cheque, never twice in a month")
    void monthEndInterest() {
        registerPerson("grace", "G1234567", true);
        String inv = openApproved("grace", "Investment", "2000");
        String sav = openApproved("grace", "Savings", "1000");
        String chq = openApproved("grace", "Cheque", "");

        loginStaff();
        long baseline = new AccountDAO(db).findByStatus(AccountStatus.APPROVED).stream()
                .filter(a -> a instanceof bank.model.InterestBearing).count(); // includes the sample data accounts
        InterestRunResult run = app.staff().payMonthlyInterest();
        assertEquals(baseline, run.paid() + run.skipped() + run.cancelledAccounts().size());
        assertTrue(run.cancelledAccounts().isEmpty());

        AccountDAO dao = new AccountDAO(db);
        assertEquals(2100.00, dao.findByNumber(inv).orElseThrow().getBalance(), 0.001);
        assertEquals(1000.50, dao.findByNumber(sav).orElseThrow().getBalance(), 0.001);
        assertEquals(0.00, dao.findByNumber(chq).orElseThrow().getBalance(), 0.001);
        List<Transaction> invTx = dao.findByNumber(inv).orElseThrow().getTransactions();
        assertEquals(TransactionType.INTEREST, invTx.get(invTx.size() - 1).getType());

        InterestRunResult again = app.staff().payMonthlyInterest(); // same month: nothing is paid twice
        assertEquals(0, again.paid());
        assertEquals(run.paid(), again.alreadyPaid());
        assertEquals(2100.00, dao.findByNumber(inv).orElseThrow().getBalance(), 0.001);
    }

    @Test
    @DisplayName("Staff search by ID number, account number and name; staff cannot change transactions")
    void staffSearch() {
        registerPerson("henry", "H1234567", true);
        String number = openApproved("henry", "Savings", "300");

        loginStaff();
        assertEquals(1, app.staff().search("H1234567").size());                 // ID number
        assertEquals(number, app.staff().search(number).get(0).getAccountNumber()); // account number
        assertEquals(1, app.staff().search("person-henry").size());             // part of name, any case
        assertTrue(app.staff().search("zzz-no-such-person").isEmpty());
        assertThrows(BankException.class, () -> app.staff().search("  "));
        assertEquals(1, app.staff().getHistory(number).size());

        assertFalse(app.staff().search("Kalahari").isEmpty()); // company name from the sample data
        List<Transaction> before = app.staff().getHistory(number);
        assertEquals(before.size(), new TransactionDAO(db).findByAccount(number).size()); // read only
    }

    @Test
    @DisplayName("Customers only reach their own accounts; roles are enforced")
    void securityBoundaries() {
        registerPerson("ivana", "I1234567", true);
        registerPerson("jack", "J1234567", true);
        String ivyAccount = openApproved("ivana", "Savings", "500");

        loginCustomer("jack");
        assertThrows(BankException.class, () -> app.accounts().deposit(ivyAccount, "10", ""));
        assertThrows(BankException.class, () -> app.accounts().getHistory(ivyAccount));
        assertTrue(app.accounts().findMyAccounts(null).isEmpty());
        assertThrows(BankException.class, () -> app.staff().approve(ivyAccount)); // customer is not staff
        assertThrows(BankException.class, () -> app.staff().payMonthlyInterest());

        loginStaff();
        assertThrows(BankException.class, () -> app.accounts().findMyAccounts(null)); // staff is not a customer

        app.login().logout();
        assertThrows(BankException.class, () -> app.accounts().findMyAccounts(null));
        assertThrows(BankException.class, () -> app.staff().getPendingApplications());
    }

    @Test
    @DisplayName("Sample data: 10 customers, staff login, accounts with transactions, a pending application")
    void sampleData() {
        CustomerDAO customers = new CustomerDAO(db);
        assertEquals(10, customers.count());
        assertTrue(new AccountDAO(db).count() >= 15);
        assertTrue(new TransactionDAO(db).count() > 15);

        app.login().loginCustomer("thabo", "password123");
        List<Account> accounts = app.accounts().findMyAccounts(null);
        assertEquals(2, accounts.size()); // Savings + Cheque
        assertTrue(app.accounts().getMyTotalBalance() > 0);

        app.login().loginCustomer("kalahari", "password123"); // a company customer
        assertEquals(2, app.accounts().findMyAccounts(null).size());

        loginStaff();
        assertEquals(1, app.staff().getPendingApplications().size());

        DataSeeder.seedIfEmpty(db); // running it again must not duplicate anything
        assertEquals(10, customers.count());
    }
}
