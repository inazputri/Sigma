
package sigma.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {

    private static final DatabaseConfig CONFIG =
            DatabaseConfig.load();

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(
                "MySQL Connector/J tidak ditemukan. Periksa folder lib."
            );
        }
    }

    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
            CONFIG.getUrl(),
            CONFIG.getUsername(),
            CONFIG.getPassword()
        );
    }

    public static boolean testConnection() throws SQLException {
        try (Connection connection = getConnection()) {
            return connection.isValid(5);
        }
    }
}