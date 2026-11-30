package bank.model;

import bank.util.BankException;
import bank.util.Money;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Abstract parent of every account type. Holds the shared data and the shared rules.
 * Each subclass decides for itself how withdraw() behaves (overriding / polymorphism).
 */
public abstract class Account {
    private final String accountNumber;
    private final Customer owner; // an account cannot exist without a customer
    private final String branch;
    private final double initialDeposit;
    private double balance;
    private LocalDate dateOpened;
    private AccountStatus status;
    private final List<Transaction> transactions = new ArrayList<>();

    protected Account(String accountNumber, Customer owner, String branch, double initialDeposit) {
        if (owner == null) {
            throw new BankException("An account must be held by a customer.");
        }
        if (accountNumber == null || accountNumber.isBlank()) {
            throw new BankException("An account number is required.");
        }
        if (branch == null || branch.isBlank()) {
            throw new BankException("Please enter the branch.");
        }
        if (initialDeposit < 0) {
            throw new BankException("The opening deposit cannot be negative.");
        }
        this.accountNumber = accountNumber;
        this.owner = owner;
        this.branch = branch.trim();
        this.initialDeposit = Money.round2(initialDeposit);
        this.dateOpened = LocalDate.now();
        this.status = AccountStatus.PENDING; // every new account is an application
    }

    // ---------- business logic ----------

    /** Deposit with the default note. Overloaded below. */
    public void deposit(double amount) {
        deposit(amount, "Deposit");
    }

    public void deposit(double amount, String note) {
        requireApproved();
        double value = validateAmount(amount);
        credit(value);
        recordTransaction(TransactionType.DEPOSIT, value, (note == null || note.isBlank()) ? "Deposit" : note.trim());
    }

    /** Each account type has its own withdrawal rule. */
    public abstract void withdraw(double amount);

    public abstract String getAccountType();

    /** Staff approve the application. The opening deposit is credited at this point. */
    public void approve() {
        if (status != AccountStatus.PENDING) {
            throw new BankException("Only a pending application can be approved.");
        }
        status = AccountStatus.APPROVED;
        if (initialDeposit > 0) {
            credit(initialDeposit);
            recordTransaction(TransactionType.DEPOSIT, initialDeposit, "Opening deposit");
        }
    }

    /** Staff reject the application. The customer has to apply again. */
    public void reject() {
        if (status != AccountStatus.PENDING) {
            throw new BankException("Only a pending application can be rejected.");
        }
        status = AccountStatus.REJECTED;
    }

    // ---------- helpers for subclasses ----------

    protected void credit(double amount) {
        balance = Money.round2(balance + amount);
    }

    protected void debit(double amount) {
        balance = Money.round2(balance - amount);
    }

    protected void recordTransaction(TransactionType type, double amount) {
        recordTransaction(type, amount, type.name());
    }

    protected void recordTransaction(TransactionType type, double amount, String note) {
        transactions.add(new Transaction(accountNumber, type, amount, balance, note));
    }

    protected void requireApproved() {
        if (status != AccountStatus.APPROVED) {
            throw new BankException("This account is " + status.name().toLowerCase() + " and cannot be used yet.");
        }
    }

    /** Amounts must be greater than zero. Returns the amount rounded to 2 decimal places. */
    protected static double validateAmount(double amount) {
        double value = Money.round2(amount);
        if (!(value > 0)) {
            throw new BankException("The amount must be greater than zero.");
        }
        return value;
    }

    /** Used by the DAO to rebuild an account from the database. Not for normal business code. */
    public void loadState(double balance, AccountStatus status, LocalDate dateOpened, List<Transaction> history) {
        this.balance = balance;
        this.status = status;
        this.dateOpened = dateOpened;
        this.transactions.clear();
        this.transactions.addAll(history);
    }

    // ---------- getters ----------

    public String getAccountNumber() {
        return accountNumber;
    }

    public double getBalance() {
        return balance;
    }

    public String getBranch() {
        return branch;
    }

    public LocalDate getDateOpened() {
        return dateOpened;
    }

    public Customer getOwner() {
        return owner;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public double getInitialDeposit() {
        return initialDeposit;
    }

    public List<Transaction> getTransactions() {
        return Collections.unmodifiableList(transactions);
    }

    @Override
    public String toString() {
        return getAccountType() + " " + accountNumber + " [" + status + "] " + Money.format(balance);
    }
}
