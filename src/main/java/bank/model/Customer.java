package bank.model;

import bank.util.BankException;
import bank.util.IdGenerator;
import bank.util.Money;
import bank.util.PasswordUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** An individual or a company that holds one or more accounts. */
public class Customer {
    private final String customerId;
    private final String idNumber;   // Omang / passport for a person, registration number for a company
    private String firstName;
    private String surname;
    private String companyName;      // null for an individual
    private String address;
    private String phone;
    private final String username;   // stored as a hash, see PasswordUtil
    private final String passwordHash;
    private boolean employed;
    private final List<Account> accounts = new ArrayList<>();

    public Customer(String customerId, String idNumber, String firstName, String surname, String companyName,
                    String address, String phone, String username, String passwordHash, boolean employed) {
        this.customerId = customerId;
        this.idNumber = idNumber;
        this.firstName = firstName;
        this.surname = surname;
        this.companyName = (companyName == null || companyName.isBlank()) ? null : companyName.trim();
        this.address = address;
        this.phone = phone;
        this.username = username;
        this.passwordHash = passwordHash;
        this.employed = employed;
    }

    // ---------- accounts ----------

    /** Adds an account that already exists (for example one loaded from the database). */
    public void addAccount(Account a) {
        if (a.getOwner() != this) {
            throw new BankException("That account belongs to a different customer.");
        }
        if (findAccount(a.getAccountNumber()) == null) {
            accounts.add(a);
        }
    }

    /** Overload: creates a Savings or Investment account and adds it. Cheque needs the longer overload below. */
    public Account addAccount(String type, double amt, String branch) {
        Account a = switch (type.trim().toUpperCase(Locale.ROOT)) {
            case "SAVINGS" -> new SavingsAccount(IdGenerator.newAccountNumber(), this, branch, amt);
            case "INVESTMENT" -> new InvestmentAccount(IdGenerator.newAccountNumber(), this, branch, amt);
            case "CHEQUE" -> throw new BankException("A Cheque account needs the employer's name and address.");
            default -> throw new BankException("Unknown account type: " + type);
        };
        accounts.add(a);
        return a;
    }

    /** Overload: also takes the employer details, so it can create a Cheque account. */
    public Account addAccount(String type, double amt, String branch, String employerName, String employerAddress) {
        if (!"CHEQUE".equals(type.trim().toUpperCase(Locale.ROOT))) {
            return addAccount(type, amt, branch);
        }
        Account a = new ChequeAccount(IdGenerator.newAccountNumber(), this, branch, amt,
                employerName, employerAddress, ChequeAccount.DEFAULT_OVERDRAFT_LIMIT);
        accounts.add(a);
        return a;
    }

    public Account findAccount(String accountNumber) {
        for (Account a : accounts) {
            if (a.getAccountNumber().equals(accountNumber)) {
                return a;
            }
        }
        return null;
    }

    public List<Account> getAccounts() {
        return Collections.unmodifiableList(accounts);
    }

    /** Total of the approved accounts only. */
    public double getTotalBalance() {
        double total = 0;
        for (Account a : accounts) {
            if (a.getStatus() == AccountStatus.APPROVED) {
                total += a.getBalance();
            }
        }
        return Money.round2(total);
    }

    public boolean checkPassword(String pw) {
        return PasswordUtil.verify(pw, passwordHash);
    }

    // ---------- details ----------

    public boolean isCompany() {
        return companyName != null;
    }

    public String getDisplayName() {
        if (isCompany()) {
            return companyName;
        }
        return ((firstName == null ? "" : firstName) + " " + (surname == null ? "" : surname)).trim();
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getIdNumber() {
        return idNumber;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getSurname() {
        return surname;
    }

    public String getCompanyName() {
        return companyName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getUsername() {
        return username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isEmployed() {
        return employed;
    }

    public void setEmployed(boolean employed) {
        this.employed = employed;
    }

    @Override
    public String toString() {
        return getDisplayName() + " (" + customerId + ")";
    }
}
