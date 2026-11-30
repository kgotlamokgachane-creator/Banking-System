package bank.controller;

import bank.dao.AccountDAO;
import bank.model.Account;
import bank.model.AccountStatus;
import bank.model.Customer;
import bank.model.Transaction;
import bank.util.BankException;
import bank.util.Money;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Everything a logged-in customer can do with their own accounts. */
public class AccountController {
    private final AccountDAO accountDAO;
    private final Session session;

    public AccountController(AccountDAO accountDAO, Session session) {
        this.accountDAO = accountDAO;
        this.session = session;
    }

    /** The customer's accounts, optionally filtered by (part of) an account number. */
    public List<Account> findMyAccounts(String filter) {
        Customer me = requireCustomer();
        List<Account> mine = accountDAO.findByCustomerId(me.getCustomerId());
        if (filter == null || filter.isBlank()) {
            return mine;
        }
        List<Account> matches = new ArrayList<>();
        for (Account a : mine) {
            if (a.getAccountNumber().contains(filter.trim())) {
                matches.add(a);
            }
        }
        return matches;
    }

    public double getMyTotalBalance() {
        double total = 0;
        for (Account a : findMyAccounts(null)) {
            if (a.getStatus() == AccountStatus.APPROVED) {
                total += a.getBalance();
            }
        }
        return Money.round2(total);
    }

    /** Applies for a new account. It starts as PENDING until bank staff approve it. */
    public Account applyForAccount(String type, String openingDepositText, String branch,
                                   String employerName, String employerAddress) {
        Customer me = requireCustomer();
        if (type == null || type.isBlank()) {
            throw new BankException("Please choose an account type.");
        }
        double opening = (openingDepositText == null || openingDepositText.isBlank())
                ? 0 : Money.parse(openingDepositText);
        Account account = "Cheque".equalsIgnoreCase(type)
                ? me.addAccount(type, opening, branch, employerName, employerAddress)
                : me.addAccount(type, opening, branch);
        accountDAO.create(account);
        return account;
    }

    /** Returns the new balance. */
    public double deposit(String accountNumber, String amountText, String note) {
        Account account = loadOwned(accountNumber);
        account.deposit(Money.parse(amountText), note);
        accountDAO.update(account);
        return account.getBalance();
    }

    /** Returns the new balance. */
    public double withdraw(String accountNumber, String amountText) {
        Account account = loadOwned(accountNumber);
        account.withdraw(Money.parse(amountText));
        accountDAO.update(account);
        return account.getBalance();
    }

    /** Transaction history for one of my accounts, newest first. */
    public List<Transaction> getHistory(String accountNumber) {
        List<Transaction> history = new ArrayList<>(loadOwned(accountNumber).getTransactions());
        Collections.reverse(history);
        return history;
    }

    // ---------- helpers ----------

    private Customer requireCustomer() {
        if (session.getCustomer() == null) {
            throw new BankException("Please log in first.");
        }
        return session.getCustomer();
    }

    /** Loads an account and makes sure it belongs to the logged-in customer. */
    private Account loadOwned(String accountNumber) {
        Customer me = requireCustomer();
        Account account = accountDAO.findByNumber(accountNumber).orElse(null);
        if (account == null || !account.getOwner().getCustomerId().equals(me.getCustomerId())) {
            throw new BankException("Account not found.");
        }
        return account;
    }
}
