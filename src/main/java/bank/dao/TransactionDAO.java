package bank.dao;

import bank.model.Transaction;
import bank.model.TransactionType;
import bank.util.Database;
import bank.util.Money;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC code for the transactions table.
 * Only create and read exist on purpose: transactions can never be changed or reversed.
 */
public class TransactionDAO {
    private final Database db;

    public TransactionDAO(Database db) {
        this.db = db;
    }

    /** Insert inside a connection that the caller controls, so it can share a database transaction. */
    static void insert(Connection con, Transaction t) throws SQLException {
        String sql = "INSERT INTO transactions (account_number, tx_type, amount, balance_after, tx_timestamp, note) "
                + "VALUES (?,?,?,?,?,?)";
        try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getAccountNumber());
            ps.setString(2, t.getType().name());
            ps.setBigDecimal(3, Money.toDecimal(t.getAmount()));
            ps.setBigDecimal(4, Money.toDecimal(t.getBalanceAfter()));
            ps.setTimestamp(5, Timestamp.valueOf(t.getTimestamp()));
            ps.setString(6, t.getNote());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    t.assignId(keys.getInt(1));
                }
            }
        }
    }

    static List<Transaction> findByAccount(Connection con, String accountNumber) throws SQLException {
        String sql = "SELECT * FROM transactions WHERE account_number = ? ORDER BY tx_timestamp, transaction_id";
        List<Transaction> list = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, accountNumber);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new Transaction(
                            rs.getInt("transaction_id"), rs.getString("account_number"),
                            TransactionType.valueOf(rs.getString("tx_type")),
                            rs.getBigDecimal("amount").doubleValue(),
                            rs.getBigDecimal("balance_after").doubleValue(),
                            rs.getTimestamp("tx_timestamp").toLocalDateTime(), rs.getString("note")));
                }
            }
        }
        return list;
    }

    public List<Transaction> findByAccount(String accountNumber) {
        try (Connection con = db.getConnection()) {
            return findByAccount(con, accountNumber);
        } catch (SQLException e) {
            throw Database.error(e);
        }
    }

    public int count() {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM transactions");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw Database.error(e);
        }
    }
}
