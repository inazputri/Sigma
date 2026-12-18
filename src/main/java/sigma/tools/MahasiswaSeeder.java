package sigma.tools;

import java.awt.*;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Arrays;
import javax.swing.*;
import sigma.config.DatabaseConnection;
import sigma.util.PasswordUtil;

public class MahasiswaSeeder {

    public static void main(String[] args) {

        String fullName = JOptionPane.showInputDialog(
            null, "Nama lengkap mahasiswa:"
        );

        if (fullName == null || fullName.isBlank()) return;

        String username = JOptionPane.showInputDialog(
            null, "Username mahasiswa:"
        );

        if (username == null || username.isBlank()) return;

        String nim = JOptionPane.showInputDialog(
            null, "NIM mahasiswa:"
        );

        if (nim == null || nim.isBlank()) return;

        JPasswordField passwordField = new JPasswordField(20);

        JPanel panel = new JPanel(new GridLayout(0, 1, 5, 5));
        panel.add(new JLabel("Password (minimal 12 karakter):"));
        panel.add(passwordField);

        int choice = JOptionPane.showConfirmDialog(
            null,
            panel,
            "Buat Akun Mahasiswa SIGMA",
            JOptionPane.OK_CANCEL_OPTION,
            JOptionPane.PLAIN_MESSAGE
        );

        if (choice != JOptionPane.OK_OPTION) return;

        char[] passwordChars = passwordField.getPassword();

        if (passwordChars.length < 12) {
            Arrays.fill(passwordChars, '\0');
            JOptionPane.showMessageDialog(
                null, "Password minimal 12 karakter."
            );
            return;
        }

        String password = new String(passwordChars);
        Arrays.fill(passwordChars, '\0');

        String sql = """
            INSERT INTO users
                (full_name, username, password_hash,
                 role, nim_nip, is_active)
            VALUES (?, ?, ?, 'MAHASISWA', ?, TRUE)
            """;

        try {
            String passwordHash =
                PasswordUtil.hashPassword(password);

            try (Connection connection =
                    DatabaseConnection.getConnection();
                 PreparedStatement statement =
                    connection.prepareStatement(sql)) {

                statement.setString(1, fullName.trim());
                statement.setString(2, username.trim());
                statement.setString(3, passwordHash);
                statement.setString(4, nim.trim());

                int affectedRows = statement.executeUpdate();

                if (affectedRows > 0) {
                    JOptionPane.showMessageDialog(
                        null,
                        "Akun Mahasiswa berhasil dibuat!"
                    );
                }
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(
                null,
                "Gagal membuat akun.\n"
                + "Pastikan username dan NIM belum digunakan.\n"
                + e.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE
            );

            e.printStackTrace();

        } catch (Exception e) {
            JOptionPane.showMessageDialog(
                null,
                "Terjadi kesalahan: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE
            );

            e.printStackTrace();
        }
    }
}
