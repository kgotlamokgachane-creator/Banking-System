package bank.dao;

import bank.model.Customer;
import bank.util.BankException;
import bank.util.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** All JDBC code for the customers table (Create, Read, Update, Delete). */
public class CustomerDAO {
    private final Database db;

    public CustomerDAO(Database db) {
        this.db = db;
    }

    // ---------- Create ----------

    public void create(Customer c) {
        String sql = "INSERT INTO customers (customer_id, id_number, first_name, surname, company_name, "
                + "address, phone, username, password_hash, employed) VALUES (?,?,?,?,?,?,?,?,?,?)";
        try (Connection con = db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.getCustomerId());
            ps.setString(2, c.getIdNumber());
            ps.setString(3, c.getFirstName());
            ps.setString(4, c.getSurname());
            ps.setString(5, c.getCompanyName());
            ps.setString(6, c.getAddress());
            ps.setString(7, c.getPhone());
            ps.setString(8, c.getUsername());
            ps.setString(9, c.getPasswordHash());
            ps.setBoolean(10, c.isEmployed());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Database.error(e);
        }
    }

    // ---------- Read ----------

    public Optional<Customer> findById(String customerId) {
        return findOne("SELECT * FROM customers WHERE customer_id = ?", customerId);
    }

    public Optional<Customer> findByUsername(String hashedUsername) {
        return findOne("SELECT * FROM customers WHERE username = ?", hashedUsername);
    }

    public Optional<Customer> findByIdNumber(String idNumber) {
        return findOne("SELECT * FROM customers WHERE id_number = ?", idNumber);
    }

    public List<Customer> findAll() {
        List<Customer> list = new ArrayList<>();
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM customers ORDER BY customer_id");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            throw Database.error(e);
        }
        return list;
    }

    public int count() {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM customers");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw Database.error(e);
        }
    }

    /** Next free id such as C00001. */
    public String nextCustomerId() {
        String sql = "SELECT COALESCE(MAX(CAST(SUBSTRING(customer_id, 2) AS INT)), 0) + 1 FROM customers";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return String.format("C%05d", rs.getInt(1));
        } catch (SQLException e) {
            throw Database.error(e);
        }
    }

    // ---------- Update ----------

    public void update(Customer c) {
        String sql = "UPDATE customers SET first_name=?, surname=?, company_name=?, address=?, phone=?, employed=? "
                + "WHERE customer_id=?";
        try (Connection con = db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, c.getFirstName());
            ps.setString(2, c.getSurname());
            ps.setString(3, c.getCompanyName());
            ps.setString(4, c.getAddress());
            ps.setString(5, c.getPhone());
            ps.setBoolean(6, c.isEmployed());
            ps.setString(7, c.getCustomerId());
            if (ps.executeUpdate() == 0) {
                throw new BankException("Customer " + c.getCustomerId() + " was not found.");
            }
        } catch (SQLException e) {
            throw Database.error(e);
        }
    }

    // ---------- Delete ----------

    /** A customer who still holds accounts cannot be deleted (the foreign key blocks it). */
    public void delete(String customerId) {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM customers WHERE customer_id = ?")) {
            ps.setString(1, customerId);
            ps.executeUpdate();
        } catch (SQLException e) {
            if ("23503".equals(e.getSQLState())) {
                throw new BankException("This customer still has accounts and cannot be deleted.", e);
            }
            throw Database.error(e);
        }
    }

    // ---------- helpers ----------

    private Optional<Customer> findOne(String sql, String value) {
        try (Connection con = db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, value);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw Database.error(e);
        }
    }

    /** Reads the customer columns from the current row (also used by the account queries that join customers). */
    static Customer mapRow(ResultSet rs) throws SQLException {
        return new Customer(
                rs.getString("customer_id"), rs.getString("id_number"), rs.getString("first_name"),
                rs.getString("surname"), rs.getString("company_name"), rs.getString("address"),
                rs.getString("phone"), rs.getString("username"), rs.getString("password_hash"),
                rs.getBoolean("employed"));
    }
}
