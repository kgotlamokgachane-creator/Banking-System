package bank.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/** Opens JDBC connections to the H2 database and creates the schema from schema.sql. */
public class Database {
    private final String url;

    public Database(String url) {
        this.url = url;
    }

    /** The real database: a file under ./data so the records survive restarts. */
    public static Database file() {
        return new Database("jdbc:h2:./data/banking");
    }

    /** A throw-away database for tests. */
    public static Database inMemory(String name) {
        return new Database("jdbc:h2:mem:" + name + ";DB_CLOSE_DELAY=-1");
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, "sa", "");
    }

    public void createSchema() {
        try (InputStream in = Database.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new BankException("schema.sql not found on the classpath.");
            }
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection con = getConnection(); Statement st = con.createStatement()) {
                for (String statement : sql.split(";")) {
                    if (!statement.isBlank()) {
                        st.execute(statement);
                    }
                }
            }
        } catch (IOException | SQLException e) {
            throw new BankException("Could not create the database schema: " + e.getMessage(), e);
        }
    }

    /** Converts a JDBC error into a BankException with a readable message. */
    public static BankException error(SQLException e) {
        String state = e.getSQLState() == null ? "" : e.getSQLState();
        return switch (state) {
            case "23505" -> new BankException("That record already exists.", e);
            case "23503" -> new BankException("That record is still referenced by other data.", e);
            default -> new BankException("Database error: " + e.getMessage(), e);
        };
    }
}
