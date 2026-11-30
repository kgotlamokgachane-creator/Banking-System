package bank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import bank.model.Account;
import bank.model.AccountStatus;
import bank.model.ChequeAccount;
import bank.model.Customer;
import bank.model.InterestBearing;
import bank.model.InvestmentAccount;
import bank.model.SavingsAccount;
import bank.model.TransactionType;
import bank.util.BankException;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Unit tests for the core domain model (no database, no GUI). */
class AccountModelTest {

    private Customer customer(boolean employed) {
        return new Customer("C00001", "123456789", "Test", "User", null, "Plot 1, Gaborone", "71234567",
                "hashed-user", "hashed-pw", employed);
    }

    private <A extends Account> A approved(A account) {
        account.approve();
        return account;
    }

    @Test
    @DisplayName("Savings account refuses every withdrawal")
    void savingsRefusesWithdrawals() {
        Account savings = approved(customer(true).addAccount("Savings", 500, "Main"));
        BankException ex = assertThrows(BankException.class, () -> savings.withdraw(10));
        assertTrue(ex.getMessage().contains("not allowed"));
        assertEquals(500.00, savings.getBalance(), 0.001);
    }

    @Test
    @DisplayName("Investment account needs an opening deposit of at least BWP500.00")
    void investmentMinimumOpeningDeposit() {
        Customer c = customer(true);
        assertThrows(BankException.class, () -> c.addAccount("Investment", 499.99, "Main"));
        Account ok = c.addAccount("Investment", 500.00, "Main");
        assertEquals(AccountStatus.PENDING, ok.getStatus());
    }

    @Test
    @DisplayName("Investment withdrawal cannot exceed the balance")
    void investmentCannotOverdraw() {
        Account inv = approved(customer(true).addAccount("Investment", 1000, "Main"));
        inv.withdraw(400);
        assertEquals(600.00, inv.getBalance(), 0.001);
        assertThrows(BankException.class, () -> inv.withdraw(600.01));
        assertEquals(600.00, inv.getBalance(), 0.001);
    }

    @Test
    @DisplayName("Cheque account can be overdrawn up to its limit only")
    void chequeOverdraft() {
        Account cheque = approved(customer(true).addAccount("Cheque", 0, "Main", "Acme", "Plot 2"));
        cheque.withdraw(1000.00); // exactly the default limit
        assertEquals(-1000.00, cheque.getBalance(), 0.001);
        assertThrows(BankException.class, () -> cheque.withdraw(0.01));
    }

    @Test
    @DisplayName("Cheque account is only for working customers and needs employer details")
    void chequeNeedsEmployment() {
        assertThrows(BankException.class, () -> customer(false).addAccount("Cheque", 0, "Main", "Acme", "Plot 2"));
        assertThrows(BankException.class, () -> customer(true).addAccount("Cheque", 0, "Main", "", ""));
        assertThrows(BankException.class, () -> customer(true).addAccount("Cheque", 0, "Main")); // short overload
    }

    @Test
    @DisplayName("Deposits must be greater than zero and the account must be approved")
    void depositValidation() {
        Account pending = customer(true).addAccount("Savings", 0, "Main");
        assertThrows(BankException.class, () -> pending.deposit(50)); // still pending
        pending.approve();
        assertThrows(BankException.class, () -> pending.deposit(0));
        assertThrows(BankException.class, () -> pending.deposit(-5));
        pending.deposit(50);
        assertEquals(50.00, pending.getBalance(), 0.001);
    }

    @Test
    @DisplayName("Rejected application cannot be used")
    void rejectedAccountUnusable() {
        Account a = customer(true).addAccount("Savings", 100, "Main");
        a.reject();
        assertEquals(AccountStatus.REJECTED, a.getStatus());
        assertThrows(BankException.class, () -> a.deposit(10));
        assertThrows(BankException.class, a::approve);
    }

    @Test
    @DisplayName("Interest: 5% for Investment, 0.05% for Savings, recorded as an INTEREST transaction")
    void interestRates() {
        Customer c = customer(true);
        Account inv = approved(c.addAccount("Investment", 1000, "Main"));
        Account sav = approved(c.addAccount("Savings", 1000, "Main"));
        assertEquals(50.00, ((InterestBearing) inv).calculateInterest(), 0.001);
        assertEquals(0.50, ((InterestBearing) sav).calculateInterest(), 0.001);

        ((InterestBearing) inv).payInterest();
        ((InterestBearing) sav).payInterest();
        assertEquals(1050.00, inv.getBalance(), 0.001);
        assertEquals(1000.50, sav.getBalance(), 0.001);
        assertEquals(TransactionType.INTEREST, inv.getTransactions().get(inv.getTransactions().size() - 1).getType());
    }

    @Test
    @DisplayName("Interest too small to pay (rounds to 0.00) records nothing")
    void tinyInterestSkipped() {
        Account sav = approved(customer(true).addAccount("Savings", 5, "Main")); // 5 x 0.0005 = 0.0025
        int before = sav.getTransactions().size();
        ((InterestBearing) sav).payInterest();
        assertEquals(before, sav.getTransactions().size());
        assertEquals(5.00, sav.getBalance(), 0.001);
    }

    @Test
    @DisplayName("Money is rounded to 2 decimal places")
    void twoDecimalPlaces() {
        Account sav = approved(customer(true).addAccount("Savings", 0, "Main"));
        sav.deposit(10.005);   // rounds half up
        assertEquals(10.01, sav.getBalance(), 0.0001);
        sav.deposit(0.1);
        sav.deposit(0.2);
        assertEquals(10.31, sav.getBalance(), 0.0001);
    }

    @Test
    @DisplayName("Polymorphism: one List<Account>, each subclass runs its own withdraw()")
    void polymorphism() {
        Customer c = customer(true);
        List<Account> accounts = List.of(
                approved(c.addAccount("Savings", 500, "Main")),
                approved(c.addAccount("Investment", 500, "Main")),
                approved(c.addAccount("Cheque", 0, "Main", "Acme", "Plot 2")));
        int refused = 0;
        for (Account a : accounts) {
            try {
                a.withdraw(100);
            } catch (BankException e) {
                refused++;
            }
        }
        assertEquals(1, refused); // only Savings refuses
        assertTrue(accounts.get(0) instanceof SavingsAccount);
        assertTrue(accounts.get(1) instanceof InvestmentAccount);
        assertTrue(accounts.get(2) instanceof ChequeAccount);
        assertTrue(!(accounts.get(2) instanceof InterestBearing)); // Cheque earns no interest
    }

    @Test
    @DisplayName("A customer can hold several accounts, and an account cannot exist without a customer")
    void multipleAccountsAndOwner() {
        Customer c = customer(true);
        c.addAccount("Savings", 100, "Main");
        c.addAccount("Savings", 200, "Main");
        c.addAccount("Investment", 600, "Main");
        c.addAccount("Cheque", 0, "Main", "Acme", "Plot 2");
        assertEquals(4, c.getAccounts().size());
        assertThrows(BankException.class, () -> new SavingsAccount("1000000001", null, "Main", 0));
    }

    @Test
    @DisplayName("Every transaction records the balance after it")
    void transactionHistory() {
        Account inv = approved(customer(true).addAccount("Investment", 1000, "Main"));
        inv.deposit(500, "Bonus");
        inv.withdraw(300);
        var history = inv.getTransactions();
        assertEquals(3, history.size()); // opening deposit, deposit, withdrawal
        assertEquals(1000.00, history.get(0).getBalanceAfter(), 0.001);
        assertEquals(1500.00, history.get(1).getBalanceAfter(), 0.001);
        assertEquals(1200.00, history.get(2).getBalanceAfter(), 0.001);
        assertEquals("Bonus", history.get(1).getNote());
    }
}
