
package sigma.tools;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.Optional;
import javax.swing.*;
import sigma.model.User;
import sigma.service.AuthService;
import sigma.util.SessionManager;

public class AuthTest {

    public static void main(String[] args) {

        String username = JOptionPane.showInputDialog(
            null, "Masukkan username:"
        );

        if (username == null || username.isBlank()) {
            return;
        }

        JPasswordField passwordField = new JPasswordField(20);

        int choice = JOptionPane.showConfirmDialog(
            null,
            passwordField,
            "Masukkan Password",
            JOptionPane.OK_CANCEL_OPTION
        );

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        char[] passwordChars = passwordField.getPassword();
        String password = new String(passwordChars);
        Arrays.fill(passwordChars, '\0');

        AuthService authService = new AuthService();

        try {
            Optional<User> result =
                authService.login(username, password);

            if (result.isPresent()) {
                User user = result.get();

                JOptionPane.showMessageDialog(
                    null,
                    "Login berhasil!\n\n"
                    + "Nama: " + user.getFullName()
                    + "\nUsername: " + user.getUsername()
                    + "\nRole: " + user.getRole()
                    + "\nSession aktif: "
                    + SessionManager.isLoggedIn()
                );

                authService.logout();

            } else {
                JOptionPane.showMessageDialog(
                    null,
                    "Login gagal! Username atau password salah."
                );
            }

        } catch (SQLException e) {
            JOptionPane.showMessageDialog(
                null,
                "Kesalahan database: " + e.getMessage(),
                "Error",
                JOptionPane.ERROR_MESSAGE
            );

            e.printStackTrace();
        }
    }
}