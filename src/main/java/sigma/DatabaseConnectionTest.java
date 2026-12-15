package sigma;

import java.sql.SQLException;

import sigma.config.DatabaseConnection;

public final class DatabaseConnectionTest {
    private DatabaseConnectionTest() {
    }

    public static void main(String[] args) {
        try {
            boolean connected = DatabaseConnection.testConnection();
            System.out.println(connected
                ? "Koneksi ke database SIGMA berhasil."
                : "Koneksi ke database SIGMA gagal: koneksi tidak valid.");
        } catch (SQLException | IllegalStateException exception) {
            System.err.println("Gagal menghubungkan database SIGMA.");
            System.err.println("Detail: " + exception.getMessage());
            System.exit(1);
        }
    }
}
