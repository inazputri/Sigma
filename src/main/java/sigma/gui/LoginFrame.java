package sigma.gui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;

import sigma.model.User;
import sigma.service.AuthService;

public class LoginFrame extends JFrame {
    private final AuthService authService = new AuthService();
    private final JTextField usernameField;
    private final JPasswordField passwordField;
    private final JButton loginButton;
    private final JLabel statusLabel;
    private final JToggleButton showPasswordButton;
    private final EyeIcon eyeIcon;
    private final char passwordEchoChar;

    public LoginFrame() {
        setTitle("SIGMA - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(420, 340);
        setResizable(false);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(
            new BorderLayout(15, 15)
        );

        mainPanel.setBorder(
            new EmptyBorder(25, 30, 25, 30)
        );

        JLabel titleLabel = new JLabel("SIGMA", SwingConstants.CENTER);

        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 28));

        JLabel subtitleLabel = new JLabel("Sistem Informasi Gedung Universitas Mataram", SwingConstants.CENTER);

        JPanel headerPanel = new JPanel(new GridLayout(2, 1, 5, 5));

        headerPanel.add(titleLabel);
        headerPanel.add(subtitleLabel);

        usernameField = new JTextField(20);
        passwordField = new JPasswordField(20);
        passwordEchoChar = passwordField.getEchoChar();

        eyeIcon = new EyeIcon();
        showPasswordButton = new JToggleButton(eyeIcon);

        showPasswordButton.setFocusable(false);
        showPasswordButton.setToolTipText("Tampilkan password");
        showPasswordButton.setContentAreaFilled(false);
        showPasswordButton.setBorderPainted(false);
        showPasswordButton.setFocusPainted(false);
        showPasswordButton.setOpaque(false);

        showPasswordButton.setMargin(new Insets(0, 5, 0, 5));
        showPasswordButton.addActionListener(e -> {

            boolean visible = showPasswordButton.isSelected();

            if (visible) {
                passwordField.setEchoChar((char) 0);
                showPasswordButton.setToolTipText("Sembunyikan password");
            } else {
                passwordField.setEchoChar(passwordEchoChar);
                showPasswordButton.setToolTipText("Tampilkan password");
            }
            eyeIcon.setVisible(visible);
            showPasswordButton.repaint();
        });

        JPanel passwordPanel = new JPanel(new BorderLayout());

        passwordPanel.setBorder(passwordField.getBorder());
        passwordPanel.setBackground(passwordField.getBackground());
        passwordPanel.setOpaque(true);
        passwordField.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));

        passwordPanel.add(passwordField, BorderLayout.CENTER);

        passwordPanel.add(showPasswordButton, BorderLayout.EAST);

        JPanel formPanel = new JPanel(new GridLayout(4, 1, 5, 5));

        formPanel.add(new JLabel("Username"));
        formPanel.add(usernameField);
        formPanel.add(new JLabel("Password"));
        formPanel.add(passwordPanel);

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
        passwordField.addActionListener(e -> performLogin());
    }

    private void performLogin() {
        if (!loginButton.isEnabled()) {
            return;
        }

        String username = usernameField.getText().trim();
        char[] passwordChars = passwordField.getPassword();

        if (username.isBlank() || passwordChars.length == 0) {
            Arrays.fill(passwordChars, '\0');
            statusLabel.setForeground(Color.RED);
            statusLabel.setText("Username dan password wajib diisi.");
            return;
        }

        String password = new String(passwordChars);

        Arrays.fill(passwordChars, '\0');

        loginButton.setEnabled(false);
        usernameField.setEnabled(false);
        passwordField.setEnabled(false);
        showPasswordButton.setEnabled(false);

        passwordField.setEchoChar(passwordEchoChar);

        showPasswordButton.setSelected(false);
        showPasswordButton.setToolTipText("Tampilkan password");

        eyeIcon.setVisible(false);
        showPasswordButton.repaint();

        statusLabel.setForeground(Color.BLUE);
        statusLabel.setText("Sedang memverifikasi akun...");

        SwingWorker<Optional<User>, Void> worker = new SwingWorker<>() {

            @Override
            protected Optional<User> doInBackground() throws SQLException {
                return authService.login(username, password);
            }

            @Override
            protected void done() {
                try {
                    Optional<User> result = get();
                    if (result.isEmpty()) {
                        statusLabel.setForeground(Color.RED);
                        statusLabel.setText("Username atau password salah.");

                        usernameField.setText("");
                        passwordField.requestFocusInWindow();

                        return;
                    }

                    User user = result.get();

                    statusLabel.setForeground(Color.GREEN.darker());
                    statusLabel.setText("Login berhasil.");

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
                            statusLabel.setText("Role pengguna tidak dikenali.");
                            return;
                    }
                    dispose();

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    statusLabel.setForeground(Color.RED);
                    statusLabel.setText("Proses login terhenti.");

                } catch (ExecutionException e) {
                    statusLabel.setForeground(Color.RED);
                    statusLabel.setText("Terjadi kesalahan koneksi database.");
                    if (e.getCause() != null) {
                        e.getCause().printStackTrace();
                    }

                } finally {
                    loginButton.setEnabled(true);
                    usernameField.setEnabled(true);
                    passwordField.setEnabled(true);

                    passwordField.setEchoChar(passwordEchoChar);

                    showPasswordButton.setSelected(false);
                    showPasswordButton.setEnabled(true);
                    showPasswordButton.setToolTipText("Tampilkan password");
                    eyeIcon.setVisible(false);
                    showPasswordButton.repaint();
                    passwordField.setText("");
                }
            }
        };
        worker.execute();
    }

    private static class EyeIcon implements Icon {
        private boolean visible = false;

        public void setVisible(boolean visible) {
            this.visible = visible;
        }

        @Override
        public int getIconWidth() {
            return 20;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }

        @Override
        public void paintIcon(Component component, Graphics graphics, int x, int y) {
            Graphics2D g2 = (Graphics2D) graphics.create();
            
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(100, 100, 100));
                g2.setStroke(new BasicStroke(1.5f));

                int centerY = y + 9;
                Path2D.Double eye = new Path2D.Double();

                eye.moveTo(x + 2, centerY);
                eye.quadTo(x + 10, y + 1, x + 18, centerY);
                eye.quadTo(x + 10, y + 17, x + 2, centerY);
                g2.draw(eye);
                g2.drawOval(x + 7, y + 6, 6, 6);

                g2.fillOval(x + 9, y + 8, 2, 2);

                if (!visible) {
                    g2.setStroke(new BasicStroke(1.8f));
                    g2.drawLine(x + 2, y + 16, x + 18, y + 2);
                }
            } finally {
                g2.dispose();
            }
        }
    }
}