
package sigma.gui;

import java.awt.*;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import sigma.model.User;
import sigma.service.AuthService;

public class LoginFrame extends JFrame {

    private final AuthService authService;
    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JButton loginButton;
    private final JLabel statusLabel;
    private final JLabel usernameAdmin;
    private final JLabel passwordAdmin;
    private final JLabel usernameMahasiswa;
    private final JLabel passwordMahasiswa;

    public LoginFrame() {
        authService = new AuthService();

        setTitle("SIGMA - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 340);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(25, 30, 25, 30));

        JLabel titleLabel = new JLabel(
            "SIGMA",
            SwingConstants.CENTER
        );
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 28));

        JLabel subtitleLabel = new JLabel(
            "Sistem Informasi Gedung Universitas Mataram",
            SwingConstants.CENTER
        );

        usernameAdmin = new JLabel("admin");
        passwordAdmin = new JLabel("admin123");
        usernameMahasiswa = new JLabel("mahasiswa");
        passwordMahasiswa = new JLabel("mahasiswa123");
        
        JPanel headerPanel = new JPanel(new GridLayout(2, 1, 5, 5));
        headerPanel.add(titleLabel);
        headerPanel.add(subtitleLabel);

        usernameField = new JTextField(20);
        passwordField = new JPasswordField(20);

        JPanel formPanel = new JPanel(new GridLayout(4, 1, 5, 5));

        formPanel.add(new JLabel("Username"));
        formPanel.add(usernameField);
        formPanel.add(new JLabel("Password"));
        formPanel.add(passwordField);

        loginButton = new JButton("Login");
        loginButton.setFont(new Font("SansSerif", Font.BOLD, 14));

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setForeground(Color.RED);

        JPanel bottomPanel = new JPanel(new BorderLayout(8, 8));
        bottomPanel.add(statusLabel, BorderLayout.NORTH);
        bottomPanel.add(loginButton, BorderLayout.CENTER);

        mainPanel.add(headerPanel, BorderLayout.NORTH);
        mainPanel.add(formPanel, BorderLayout.CENTER);
        mainPanel.add(bottomPanel, BorderLayout.SOUTH);

        add(mainPanel);

        loginButton.addActionListener(e -> performLogin());

        passwordField.addActionListener(
            e -> performLogin()
        );
    }

    private void performLogin() {

        String username = usernameField.getText().trim();
        char[] passwordChars = passwordField.getPassword();

        if (username.isBlank() || passwordChars.length == 0) {
            Arrays.fill(passwordChars, '\0');
            statusLabel.setText(
                "Username dan password wajib diisi."
            );
            return;
        }

        String password = new String(passwordChars);
        Arrays.fill(passwordChars, '\0');

        loginButton.setEnabled(false);
        statusLabel.setForeground(Color.BLUE);
        statusLabel.setText("Sedang memverifikasi akun...");

        SwingWorker<Optional<User>, Void> worker =
            new SwingWorker<>() {

            @Override
            protected Optional<User> doInBackground()
                    throws Exception {

                return authService.login(username, password);
            }

            @Override
            protected void done() {

                loginButton.setEnabled(true);
                passwordField.setText("");

                try {
                    Optional<User> result = get();

                    if (result.isEmpty()) {
                        usernameField.setText("");
                        passwordField.setText("");
                        usernameField.requestFocusInWindow();
                        statusLabel.setForeground(Color.RED);
                        statusLabel.setText("Username atau password salah.");
                        return;
                    }

                    User user = result.get();

                    switch (user.getRole()) {

                        case "ADMIN":
                            new DashboardAdmin().setVisible(true);
                            break;

                        case "MAHASISWA":
                            new DashboardMahasiswa().setVisible(true);
                            break;

                        default:
                            authService.logout();

                            statusLabel.setForeground(Color.RED);
                            statusLabel.setText(
                                "Role pengguna tidak dikenali."
                            );
                            return;
                    }

                    dispose();

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();

                    statusLabel.setText(
                        "Proses login terhenti."
                    );

                } catch (ExecutionException e) {
                    statusLabel.setForeground(Color.RED);
                    statusLabel.setText(
                        "Terjadi kesalahan koneksi database."
                    );

                    e.getCause().printStackTrace();
                }
            }
        };

        worker.execute();
    }
}