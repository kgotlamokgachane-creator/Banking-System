package bank.model;

import bank.util.BankException;
import bank.util.Money;

/** Cheque: for working customers (salary account). Any deposit or withdrawal, with an overdraft limit. No interest. */
public class ChequeAccount extends Account {
    public static final double DEFAULT_OVERDRAFT_LIMIT = 1000.00; // size still to be confirmed with the client

    private final String employerName;
    private final String employerAddress;
    private final double overdraftLimit;

    public ChequeAccount(String accountNumber, Customer owner, String branch, double initialDeposit,
                         String employerName, String employerAddress, double overdraftLimit) {
        super(accountNumber, owner, branch, initialDeposit);
        if (!owner.isEmployed()) {
            throw new BankException("A Cheque account can only be opened for a person who is working.");
        }
        if (employerName == null || employerName.isBlank() || employerAddress == null || employerAddress.isBlank()) {
            throw new BankException("Please give the employer's name and address.");
        }
        if (overdraftLimit < 0) {
            throw new BankException("The overdraft limit cannot be negative.");
        }
        this.employerName = employerName.trim();
        this.employerAddress = employerAddress.trim();
        this.overdraftLimit = Money.round2(overdraftLimit);
    }

    @Override
    public void withdraw(double amount) {
        requireApproved();
        double value = validateAmount(amount);
        if (Money.round2(getBalance() - value) < -overdraftLimit) {
            throw new BankException("This withdrawal goes past the overdraft limit of "
                    + Money.format(overdraftLimit) + ".");
        }
        debit(value);
        recordTransaction(TransactionType.WITHDRAWAL, value, "Withdrawal");
    }

    @Override
    public String getAccountType() {
        return "Cheque";
    }

    public String getEmployerName() {
        return employerName;
    }

    public String getEmployerAddress() {
        return employerAddress;
    }

    public double getOverdraftLimit() {
        return overdraftLimit;
    }
}
