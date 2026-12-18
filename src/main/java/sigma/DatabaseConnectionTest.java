package sigma;
import java.sql.Connection;
import java.sql.SQLException;
import sigma.config.DatabaseConnection;

public class DatabaseConnectionTest {

    public static void main(String[] args) {
        try (Connection connection =
                DatabaseConnection.getConnection()) {

            System.out.println("Koneksi database berhasil!");
            System.out.println("Database: " +
                    connection.getCatalog());
            System.out.println("Status: " +
                    connection.isValid(5));

        } catch (SQLException e) {
            System.err.println("Koneksi database gagal!");
            e.printStackTrace();
        }
    }
}