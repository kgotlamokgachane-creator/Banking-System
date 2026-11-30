package bank.util;

import bank.dao.AccountDAO;
import bank.dao.CustomerDAO;
import bank.dao.StaffDAO;
import bank.model.Account;
import bank.model.Customer;
import bank.model.Staff;

/**
 * Fills an empty database with sample data for the presentation:
 * 1 staff member, 10 customers (8 people, 2 companies), about 15 accounts and their transactions.
 * Staff login: staff / staff123.  Every customer's password: password123.
 */
public final class DataSeeder {
    private static final String CUSTOMER_PASSWORD = "password123";

    private final CustomerDAO customers;
    private final AccountDAO accounts;

    private DataSeeder(Database db) {
        this.customers = new CustomerDAO(db);
        this.accounts = new AccountDAO(db);
    }

    public static void seedIfEmpty(Database db) {
        StaffDAO staff = new StaffDAO(db);
        if (staff.count() == 0) {
            staff.create(new Staff(0, "Bank Staff", PasswordUtil.hashUsername("staff"),
                    PasswordUtil.hashPassword("staff123")));
        }
        if (new CustomerDAO(db).count() == 0) {
            new DataSeeder(db).seedCustomers();
        }
    }

    private void seedCustomers() {
        Customer thabo = person("Thabo", "Molefe", "401211101", "Plot 1021, Gaborone West", "+267 71 000 101", "thabo", true);
        approved(thabo, "Savings", 1500.00, "Gaborone Main").deposit(300.00, "Savings top-up");
        Account thaboCheque = cheque(thabo, "Botswana Telecom Ltd", "Plot 50, Gaborone");
        thaboCheque.deposit(8500.00, "Salary");
        thaboCheque.withdraw(1200.00);

        Customer neo = person("Neo", "Kgosi", "401211102", "Block 8, Francistown", "+267 72 000 102", "neo", true);
        approved(neo, "Investment", 5000.00, "Francistown Branch").deposit(2000.00, "Extra investment");
        neo.addAccount("Investment", 2000.00, "Francistown Branch"); // stays pending: waiting for staff approval

        Customer lesedi = person("Lesedi", "Mothibi", "401211103", "Plot 77, Maun", "+267 73 000 103", "lesedi", false);
        approved(lesedi, "Savings", 800.00, "Maun Branch").deposit(150.00, "Birthday money");

        Customer boitumelo = person("Boitumelo", "Seretse", "401211104", "Extension 12, Gaborone", "+267 74 000 104", "boitumelo", true);
        Account boiCheque = cheque(boitumelo, "Ministry of Finance", "Government Enclave, Gaborone");
        boiCheque.deposit(12000.00, "Salary");
        boiCheque.withdraw(3500.00);
        approved(boitumelo, "Investment", 1000.00, "Gaborone Main");

        Customer kagiso = person("Kagiso", "Dube", "401211105", "Plot 330, Lobatse", "+267 75 000 105", "kagiso", true);
        approved(kagiso, "Savings", 2500.00, "Lobatse Branch");
        Account kagisoInv = approved(kagiso, "Investment", 750.00, "Lobatse Branch");
        kagisoInv.withdraw(200.00);

        Customer tumelo = person("Tumelo", "Phiri", "401211106", "Plot 12, Palapye", "+267 76 000 106", "tumelo", false);
        approved(tumelo, "Savings", 600.00, "Palapye Branch").deposit(50.00, "Pocket money saved");

        Customer naledi = person("Naledi", "Moeng", "401211107", "Block 3, Gaborone North", "+267 77 000 107", "naledi", true);
        Account naledaCheque = cheque(naledi, "Choppies Enterprises", "Plot 14, Gaborone");
        naledaCheque.deposit(6400.00, "Salary");
        naledaCheque.withdraw(6900.00); // uses part of the overdraft
        approved(naledi, "Savings", 1200.00, "Gaborone Main");

        Customer onkarabile = person("Onkarabile", "Tau", "401211108", "Plot 9, Serowe", "+267 71 000 108", "onkarabile", true);
        approved(onkarabile, "Investment", 10000.00, "Serowe Branch");

        Customer kalahari = company("Kalahari Traders (Pty) Ltd", "BW00001234", "Plot 5, Broadhurst, Gaborone", "+267 31 000 109", "kalahari");
        approved(kalahari, "Investment", 25000.00, "Gaborone Main").withdraw(4000.00);
        Account kalahariCheque = cheque(kalahari, "Kalahari Traders (Pty) Ltd", "Plot 5, Broadhurst, Gaborone");
        kalahariCheque.deposit(18000.00, "Customer payments");

        Customer okavango = company("Okavango Logistics (Pty) Ltd", "BW00005678", "Plot 22, Maun Industrial", "+267 68 000 110", "okavango");
        approved(okavango, "Savings", 7500.00, "Maun Branch");
        Account okaInv = approved(okavango, "Investment", 3000.00, "Maun Branch");
        okaInv.deposit(1500.00, "Contract payment");
        saveAll(thabo, neo, lesedi, boitumelo, kagiso, tumelo, naledi, onkarabile, kalahari, okavango);
    }

    // ---------- small helpers that keep the seed data readable ----------

    private Customer person(String first, String surname, String idNumber, String address, String phone,
                            String username, boolean employed) {
        Customer c = new Customer(customers.nextCustomerId(), idNumber, first, surname, null, address, phone,
                PasswordUtil.hashUsername(username), PasswordUtil.hashPassword(CUSTOMER_PASSWORD), employed);
        customers.create(c);
        return c;
    }

    private Customer company(String name, String regNumber, String address, String phone, String username) {
        Customer c = new Customer(customers.nextCustomerId(), regNumber, null, null, name, address, phone,
                PasswordUtil.hashUsername(username), PasswordUtil.hashPassword(CUSTOMER_PASSWORD), true);
        customers.create(c);
        return c;
    }

    private Account approved(Customer owner, String type, double opening, String branch) {
        Account a = owner.addAccount(type, opening, branch);
        a.approve();
        accounts.create(a);
        return a;
    }

    private Account cheque(Customer owner, String employer, String employerAddress) {
        Account a = owner.addAccount("Cheque", 0, "Gaborone Main", employer, employerAddress);
        a.approve();
        accounts.create(a);
        return a;
    }

    /** Saves every change made to the sample accounts after they were first created. */
    private void saveAll(Customer... owners) {
        for (Customer owner : owners) {
            for (Account a : owner.getAccounts()) {
                if (accounts.findByNumber(a.getAccountNumber()).isEmpty()) {
                    accounts.create(a);
                } else {
                    accounts.update(a);
                }
            }
        }
    }
}
