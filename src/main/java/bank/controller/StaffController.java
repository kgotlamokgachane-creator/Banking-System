package bank.controller;

import bank.dao.AccountDAO;
import bank.model.Account;
import bank.model.AccountStatus;
import bank.model.InterestBearing;
import bank.model.Transaction;
import bank.model.TransactionType;
import bank.util.BankException;
import bank.util.Money;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Everything bank staff can do: review applications, search accounts, read history, pay interest. */
public class StaffController {
    private static final int MAX_ATTEMPTS = 3; // from the PayInterest state diagram: retry up to 3 times, then cancel

    private final AccountDAO accountDAO;
    private final Session session;

    public StaffController(AccountDAO accountDAO, Session session) {
        this.accountDAO = accountDAO;
        this.session = session;
    }

    public List<Account> getPendingApplications() {
        requireStaff();
        return accountDAO.findByStatus(AccountStatus.PENDING);
    }

    public void approve(String accountNumber) {
        requireStaff();
        Account account = load(accountNumber);
        account.approve();
        accountDAO.update(account);
    }

    public void reject(String accountNumber) {
        requireStaff();
        Account account = load(accountNumber);
        account.reject();
        accountDAO.update(account);
    }

    /** Search by ID number, account number or customer name. */
    public List<Account> search(String query) {
        requireStaff();
        if (query == null || query.isBlank()) {
            throw new BankException("Enter an ID number, account number or customer name.");
        }
        return accountDAO.search(query);
    }

    /** Staff can read history but there is no way to change or reverse a transaction. */
    public List<Transaction> getHistory(String accountNumber) {
        requireStaff();
        List<Transaction> history = new ArrayList<>(load(accountNumber).getTransactions());
        Collections.reverse(history);
        return history;
    }

    /**
     * Month-end run: pays interest into every approved Savings and Investment account.
     * An account that already got interest this month is skipped. A save that fails is retried
     * up to 3 times, then that account is cancelled and listed so staff can run it again.
     */
    public InterestRunResult payMonthlyInterest() {
        requireStaff();
        YearMonth thisMonth = YearMonth.now();
        int paid = 0;
        int skipped = 0;
        int alreadyPaid = 0;
        double total = 0;
        List<String> cancelled = new ArrayList<>();

        for (Account listed : accountDAO.findByStatus(AccountStatus.APPROVED)) {
            if (!(listed instanceof InterestBearing)) {
                continue; // Cheque accounts earn no interest
            }
            if (hasInterestIn(listed, thisMonth)) {
                alreadyPaid++;
                continue;
            }
            if (((InterestBearing) listed).calculateInterest() <= 0) {
                skipped++; // nothing to pay
                continue;
            }
            boolean saved = false;
            for (int attempt = 1; attempt <= MAX_ATTEMPTS && !saved; attempt++) {
                try {
                    Account fresh = load(listed.getAccountNumber()); // reload so a failed attempt leaves no trace
                    InterestBearing bearing = (InterestBearing) fresh;
                    double interest = bearing.calculateInterest();
                    bearing.payInterest();
                    accountDAO.update(fresh);
                    total += interest;
                    saved = true;
                } catch (RuntimeException e) {
                    // try again; after the last attempt the account is cancelled below
                }
            }
            if (saved) {
                paid++;
            } else {
                cancelled.add(listed.getAccountNumber());
            }
        }
        return new InterestRunResult(paid, skipped, alreadyPaid, Money.round2(total), cancelled);
    }

    // ---------- helpers ----------

    private boolean hasInterestIn(Account account, YearMonth month) {
        for (Transaction t : account.getTransactions()) {
            if (t.getType() == TransactionType.INTEREST && YearMonth.from(t.getTimestamp()).equals(month)) {
                return true;
            }
        }
        return false;
    }

    private Account load(String accountNumber) {
        return accountDAO.findByNumber(accountNumber).orElseThrow(() -> new BankException("Account not found."));
    }

    private void requireStaff() {
        if (session.getStaff() == null) {
            throw new BankException("Only logged-in bank staff can do this.");
        }
    }
}
