package bank.dao;

import bank.model.Staff;
import bank.util.Database;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/** JDBC code for the staff table. */
public class StaffDAO {
    private final Database db;

    public StaffDAO(Database db) {
        this.db = db;
    }

    public void create(Staff s) {
        String sql = "INSERT INTO staff (full_name, username, password_hash) VALUES (?,?,?)";
        try (Connection con = db.getConnection(); PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, s.getFullName());
            ps.setString(2, s.getUsername());
            ps.setString(3, s.getPasswordHash());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw Database.error(e);
        }
    }

    public Optional<Staff> findByUsername(String hashedUsername) {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT * FROM staff WHERE username = ?")) {
            ps.setString(1, hashedUsername);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                return Optional.of(new Staff(rs.getInt("staff_id"), rs.getString("full_name"),
                        rs.getString("username"), rs.getString("password_hash")));
            }
        } catch (SQLException e) {
            throw Database.error(e);
        }
    }

    public int count() {
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement("SELECT COUNT(*) FROM staff");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw Database.error(e);
        }
    }
}
