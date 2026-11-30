package bank.dao;

import bank.model.Account;
import bank.model.AccountStatus;
import bank.model.ChequeAccount;
import bank.model.Customer;
import bank.model.InvestmentAccount;
import bank.model.SavingsAccount;
import bank.model.Transaction;
import bank.util.BankException;
import bank.util.Database;
import bank.util.Money;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * All JDBC code for accounts (Create, Read, Update, Delete).
 * create() and update() save the account row and its new transactions in ONE database transaction,
 * so a balance and its transaction record are saved together or not at all.
 */
public class AccountDAO {
    private static final String SELECT =
            "SELECT a.account_number, a.account_type, a.balance, a.branch, a.date_opened, a.status, "
                    + "a.initial_deposit, a.employer_name, a.employer_address, a.overdraft_limit, c.* "
                    + "FROM accounts a JOIN customers c ON a.customer_id = c.customer_id ";

    private final Database db;

    public AccountDAO(Database db) {
        this.db = db;
    }

    // ---------- Create ----------

    public void create(Account a) {
        String sql = "INSERT INTO accounts (account_number, account_type, customer_id, balance, branch, date_opened, "
                + "status, initial_deposit, employer_name, employer_address, overdraft_limit) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        saveInTransaction(a, con -> {
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ps.setString(1, a.getAccountNumber());
                ps.setString(2, a.getAccountType());
                ps.setString(3, a.getOwner().getCustomerId());
                ps.setBigDecimal(4, Money.toDecimal(a.getBalance()));
                ps.setString(5, a.getBranch());
                ps.setDate(6, Date.valueOf(a.getDateOpened()));
                ps.setString(7, a.getStatus().name());
                ps.setBigDecimal(8, Money.toDecimal(a.getInitialDeposit()));
                if (a instanceof ChequeAccount cheque) {
                    ps.setString(9, cheque.getEmployerName());
                    ps.setString(10, cheque.getEmployerAddress());
                    ps.setBigDecimal(11, Money.toDecimal(cheque.getOverdraftLimit()));
                } else {
                    ps.setString(9, null);
                    ps.setString(10, null);
                    ps.setBigDecimal(11, Money.toDecimal(0));
                }
                ps.executeUpdate();
            }
        });
    }

    // ---------- Read ----------

    public Optional<Account> findByNumber(String accountNumber) {
        List<Account> list = query("WHERE a.account_number = ?", accountNumber);
        return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
    }

    public List<Account> findByCustomerId(String customerId) {
        return query("WHERE a.customer_id = ?", customerId);
    }

    public List<Account> findByStatus(AccountStatus status) {
        return query("WHERE a.status = ?", status.name());
    }

    /** Staff search: exact account number, exact ID number, or part of a name (person or company). */
    public List<Account> search(String text) {
        String q = text.trim();
        String like = "%" + q.toLowerCase() + "%";
        String where = "WHERE a.account_number = ? OR c.id_number = ? OR LOWER(COALESCE(c.first_name,'') || ' ' || "
                + "COALESCE(c.surname,'') || ' ' || COALESCE(c.company_name,'')) LIKE ?";
        return query(where, q, q, like);
    }

    public int count() {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM accounts");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw Database.error(e);
        }
    }

    // ---------- Update ----------

    /** Saves the new balance and status plus any transactions that have not been saved yet. */
    public void update(Account a) {
        saveInTransaction(a, con -> {
            try (PreparedStatement ps = con.prepareStatement(
                    "UPDATE accounts SET balance = ?, status = ? WHERE account_number = ?")) {
                ps.setBigDecimal(1, Money.toDecimal(a.getBalance()));
                ps.setString(2, a.getStatus().name());
                ps.setString(3, a.getAccountNumber());
                if (ps.executeUpdate() == 0) {
                    throw new BankException("Account " + a.getAccountNumber() + " was not found.");
                }
            }
        });
    }

    // ---------- Delete ----------

    /** Only an account with no transactions (for example a rejected application) can be deleted. */
    public void delete(String accountNumber) {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM accounts WHERE account_number = ?")) {
            ps.setString(1, accountNumber);
            ps.executeUpdate();
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                throw new BankException("An account with transactions cannot be deleted.", e);
            }
            throw Database.error(e);
        }
    }

    // ---------- helpers ----------

    private interface SqlWork {
        void run(Connection con) throws SQLException;
    }

    private void saveInTransaction(Account a, SqlWork work) {
        try (Connection con = db.getConnection()) {
            con.setAutoCommit(false);
            try {
                work.run(con);
                for (Transaction t : a.getTransactions()) {
                    if (!t.isSaved()) {
                        TransactionDAO.insert(con, t);
                    }
                }
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw Database.error(e);
        }
    }

    private List<Account> query(String where, Object... params) {
        List<Account> list = new ArrayList<>();
        Map<String, Customer> customers = new HashMap<>(); // accounts of one customer share one Customer object
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + where + " ORDER BY a.account_number")) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String customerId = rs.getString("customer_id");
                    Customer owner = customers.get(customerId);
                    if (owner == null) {
                        owner = CustomerDAO.mapRow(rs);
                        customers.put(customerId, owner);
                    }
                    Account a = mapAccount(rs, owner);
                    a.loadState(rs.getBigDecimal("balance").doubleValue(),
                            AccountStatus.valueOf(rs.getString("status")),
                            rs.getDate("date_opened").toLocalDate(),
                            TransactionDAO.findByAccount(con, a.getAccountNumber()));
                    owner.addAccount(a);
                    list.add(a);
                }
            }
        } catch (SQLException e) {
            throw Database.error(e);
        }
        return list;
    }

    private Account mapAccount(ResultSet rs, Customer owner) throws SQLException {
        String number = rs.getString("account_number");
        String branch = rs.getString("branch");
        double initial = rs.getBigDecimal("initial_deposit").doubleValue();
        String type = rs.getString("account_type");
        return switch (type) {
            case "Savings" -> new SavingsAccount(number, owner, branch, initial);
            case "Investment" -> new InvestmentAccount(number, owner, branch, initial);
            case "Cheque" -> new ChequeAccount(number, owner, branch, initial, rs.getString("employer_name"),
                    rs.getString("employer_address"), rs.getBigDecimal("overdraft_limit").doubleValue());
            default -> throw new BankException("Unknown account type in the database: " + type);
        };
    }
}
