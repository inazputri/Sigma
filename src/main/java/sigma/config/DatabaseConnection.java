package sigma.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {
    private DatabaseConnection() {
    }

    public static Connection getConnection() throws SQLException {
        DatabaseConfig config = DatabaseConfig.load();
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException exception) {
            throw new SQLException(
                "MariaDB JDBC Driver tidak ditemukan. Periksa JAR di folder lib.", exception
            );
        }

        return DriverManager.getConnection(
            config.getUrl(), config.getUsername(), config.getPassword()
        );
    }

    public static boolean testConnection() throws SQLException {
        try (Connection connection = getConnection()) {
            return connection.isValid(5);
        }
    }
}
