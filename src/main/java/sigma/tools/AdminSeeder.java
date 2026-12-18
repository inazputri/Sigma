
package sigma.tools;

import java.awt.GridLayout;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import sigma.config.DatabaseConnection;
import sigma.util.PasswordUtil;

public class AdminSeeder {

    public static void main(String[] args) {

        String fullName = JOptionPane.showInputDialog(
            null, "Nama administrator:"
        );

        if (fullName == null || fullName.isBlank()) return;

        String username = JOptionPane.showInputDialog(
            null, "Username administrator:"
        );

        if (username == null || username.isBlank()) return;

        JPasswordField passwordField = new JPasswordField(20);

        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.add(new JLabel("Password (minimal 12 karakter):"));
        panel.add(passwordField);

        int choice = JOptionPane.showConfirmDialog(
            null,
            panel,
            "Buat Akun Admin SIGMA",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (choice != JOptionPane.OK_OPTION) return;

        char[] passwordChars = passwordField.getPassword();

        if (passwordChars.length < 12) {
            JOptionPane.showMessageDialog(
                null,
                "Password minimal 12 karakter."
            );

            java.util.Arrays.fill(passwordChars, '\0');
            return;
        }

        String password = new String(passwordChars);
        java.util.Arrays.fill(passwordChars, '\0');

        try {
            String passwordHash =
                    PasswordUtil.hashPassword(password);

            String checkSQL =
                    "SELECT COUNT(*) FROM users WHERE role = 'ADMIN'";

            String insertSQL = """
                INSERT INTO users
                    (full_name, username, password_hash, role, is_active)
                VALUES (?, ?, ?, 'ADMIN', TRUE)
                """;

            try (Connection connection =
                        DatabaseConnection.getConnection()) {

                try (PreparedStatement check =
                            connection.prepareStatement(checkSQL);
                     ResultSet result = check.executeQuery()) {

                    result.next();

                    if (result.getInt(1) > 0) {
                        JOptionPane.showMessageDialog(
                            null,
                            "Akun Admin sudah tersedia."
                        );
                        return;
                    }
                }

                try (PreparedStatement insert =
                            connection.prepareStatement(insertSQL)) {

                    insert.setString(1, fullName.trim());
                    insert.setString(2, username.trim());
                    insert.setString(3, passwordHash);

                    insert.executeUpdate();
                }
            }

            JOptionPane.showMessageDialog(
                null,
                "Akun Admin berhasil dibuat!"
            );

        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                null,
                "Gagal membuat akun Admin: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE
            );

            e.printStackTrace();
        }
    }
}