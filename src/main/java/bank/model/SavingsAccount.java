package bank.model;

import bank.util.BankException;
import bank.util.Money;

/** Savings: deposits and 0.05% monthly interest, but no withdrawals. */
public class SavingsAccount extends Account implements InterestBearing {
    private static final double MONTHLY_RATE = 0.0005;

    public SavingsAccount(String accountNumber, Customer owner, String branch, double initialDeposit) {
        super(accountNumber, owner, branch, initialDeposit);
    }

    @Override
    public void withdraw(double amount) {
        throw new BankException("Withdrawals are not allowed from a Savings account.");
    }

    @Override
    public String getAccountType() {
        return "Savings";
    }

    @Override
    public double getInterestRate() {
        return MONTHLY_RATE;
    }

    @Override
    public double calculateInterest() {
        return Money.round2(getBalance() * MONTHLY_RATE);
    }

    @Override
    public void payInterest() {
        requireApproved();
        double interest = calculateInterest();
        if (interest > 0) {
            credit(interest);
            recordTransaction(TransactionType.INTEREST, interest, "Monthly interest");
        }
    }
}
