package bank.model;

import bank.util.BankException;
import bank.util.Money;

/** Investment: opened with at least BWP500.00, pays 5% monthly interest, allows deposits and withdrawals. */
public class InvestmentAccount extends Account implements InterestBearing {
    private static final double MONTHLY_RATE = 0.05;
    public static final double MIN_OPENING_DEPOSIT = 500.00;

    public InvestmentAccount(String accountNumber, Customer owner, String branch, double initialDeposit) {
        super(accountNumber, owner, branch, initialDeposit);
        if (Money.round2(initialDeposit) < MIN_OPENING_DEPOSIT) {
            throw new BankException("An Investment account needs an opening deposit of at least "
                    + Money.format(MIN_OPENING_DEPOSIT) + ".");
        }
    }

    @Override
    public void withdraw(double amount) {
        requireApproved();
        double value = validateAmount(amount);
        if (value > getBalance()) {
            throw new BankException("Insufficient funds. Available balance: " + Money.format(getBalance()) + ".");
        }
        debit(value);
        recordTransaction(TransactionType.WITHDRAWAL, value, "Withdrawal");
    }

    @Override
    public String getAccountType() {
        return "Investment";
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
