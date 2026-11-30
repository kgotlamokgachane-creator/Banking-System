package bank.model;

import bank.util.Money;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/** One line of an account's history. Immutable once created: transactions are never changed or reversed. */
public class Transaction {
    private int transactionId; // 0 until it has been saved by the DAO
    private final String accountNumber;
    private final TransactionType type;
    private final double amount;
    private final double balanceAfter;
    private final LocalDateTime timestamp;
    private final String note;

    /** A brand-new transaction, stamped with the current date and time. */
    public Transaction(String accountNumber, TransactionType type, double amount, double balanceAfter, String note) {
        this(0, accountNumber, type, amount, balanceAfter, LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), note);
    }

    /** Rebuilds a transaction read from the database. */
    public Transaction(int transactionId, String accountNumber, TransactionType type, double amount,
                       double balanceAfter, LocalDateTime timestamp, String note) {
        this.transactionId = transactionId;
        this.accountNumber = accountNumber;
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.timestamp = timestamp;
        this.note = note == null ? "" : note;
    }

    public int getTransactionId() {
        return transactionId;
    }

    /** Called once by the DAO after the insert; ignored if an id is already set. */
    public void assignId(int id) {
        if (transactionId == 0) {
            transactionId = id;
        }
    }

    public boolean isSaved() {
        return transactionId != 0;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public TransactionType getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public double getBalanceAfter() {
        return balanceAfter;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public String getNote() {
        return note;
    }

    @Override
    public String toString() {
        return timestamp.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + "  " + type
                + "  " + Money.format(amount) + "  (balance " + Money.format(balanceAfter) + ")";
    }
}
