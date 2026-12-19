package sigma.gui;

import java.awt.*;
import java.awt.event.*;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

import sigma.model.User;
import sigma.service.AuthService;

public class LoginFrame extends JFrame {

    private static final Color PRIMARY_COLOR = new Color(79, 70, 229);
    private static final Color PRIMARY_HOVER = new Color(67, 56, 202);
    private static final Color BORDER_GRAY = new Color(218, 222, 230);
    private static final Color TEXT_DARK = new Color(24, 24, 27);
    private static final Color TEXT_MUTED = new Color(113, 113, 122);

    private final AuthService authService = new AuthService();
    private final RoundedTextField usernameField;
    private final RoundedPasswordField passwordField;
    private final RoundedButton loginButton;
    private final JLabel statusLabel;
    private final JLabel usernameAdmin;
    private final JLabel passwordAdmin;
    private final JLabel usernameMahasiswa;
    private final JLabel passwordMahasiswa;

    public LoginFrame() {
        setTitle("SIGMA - Login");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(960, 580);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setLocationRelativeTo(null);

        BackgroundPanel backgroundPanel = new BackgroundPanel();
        backgroundPanel.setLayout(new GridBagLayout());

        RoundedCardPanel card = new RoundedCardPanel(28);
        card.setPreferredSize(new Dimension(380, 480));
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(42, 36, 30, 36));

        JLabel titleLabel = new JLabel("SIGMA");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 24));
        titleLabel.setForeground(TEXT_DARK);
        titleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Sistem Informasi Gedung Universitas Mataram");
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subtitleLabel.setForeground(TEXT_MUTED);
        subtitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        usernameField = new RoundedTextField("Username");
        usernameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        usernameField.setAlignmentX(Component.CENTER_ALIGNMENT);

        passwordField = new RoundedPasswordField("Password");
        EyeIcon eyeIcon = new EyeIcon();
        JToggleButton showPasswordButton = new JToggleButton(eyeIcon);
        showPasswordButton.setFocusable(false);
        showPasswordButton.setContentAreaFilled(false);
        showPasswordButton.setBorderPainted(false);
        showPasswordButton.setFocusPainted(false);
        showPasswordButton.setOpaque(false);
        showPasswordButton.setBorder(new EmptyBorder(0, 6, 0, 14));
        showPasswordButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        showPasswordButton.setToolTipText("Tampilkan password");
        showPasswordButton.addActionListener(e -> {
            boolean visible = showPasswordButton.isSelected();
            passwordField.setPasswordVisible(visible);
            eyeIcon.setPasswordVisible(visible);
            showPasswordButton.setToolTipText(visible ? "Sembunyikan password" : "Tampilkan password");
            showPasswordButton.repaint();
        });

        RoundedPillPanel passwordPanel = new RoundedPillPanel();
        passwordPanel.setLayout(new BorderLayout());
        passwordPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        passwordPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        passwordPanel.add(passwordField, BorderLayout.CENTER);
        passwordPanel.add(showPasswordButton, BorderLayout.EAST);

        loginButton = new RoundedButton("Login");
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        loginButton.setAlignmentX(Component.CENTER_ALIGNMENT);

        statusLabel = new JLabel(" ", SwingConstants.CENTER);
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        statusLabel.setForeground(Color.RED);
        statusLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        usernameAdmin = new JLabel("admin");
        passwordAdmin = new JLabel("admin123");
        usernameMahasiswa = new JLabel("mahasiswa");
        passwordMahasiswa = new JLabel("mahasiswa123");

        Font infoFont = new Font("SansSerif", Font.PLAIN, 12);
        for (JLabel lbl : new JLabel[]{usernameAdmin, passwordAdmin, usernameMahasiswa, passwordMahasiswa}) {
            lbl.setFont(infoFont);
            lbl.setForeground(TEXT_MUTED);
        }

        JPanel infoPanel = new JPanel(new GridLayout(2, 3, 6, 4));
        infoPanel.setOpaque(false);
        infoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        infoPanel.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel lblAdmin = new JLabel("Admin:");
        lblAdmin.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblAdmin.setForeground(TEXT_DARK);
        JLabel lblMhs = new JLabel("Mahasiswa:");
        lblMhs.setFont(new Font("SansSerif", Font.BOLD, 12));
        lblMhs.setForeground(TEXT_DARK);

        infoPanel.add(lblAdmin);
        infoPanel.add(usernameAdmin);
        infoPanel.add(passwordAdmin);
        infoPanel.add(lblMhs);
        infoPanel.add(usernameMahasiswa);
        infoPanel.add(passwordMahasiswa);

        card.add(titleLabel);
        card.add(Box.createVerticalStrut(8));
        card.add(subtitleLabel);
        card.add(Box.createVerticalStrut(32));
        card.add(usernameField);
        card.add(Box.createVerticalStrut(16));
        card.add(passwordPanel);
        card.add(Box.createVerticalStrut(24));
        card.add(loginButton);
        card.add(Box.createVerticalStrut(12));
        card.add(statusLabel);
        card.add(Box.createVerticalStrut(14));
        card.add(infoPanel);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 1.0;
        gbc.weighty = 1.0;
        gbc.anchor = GridBagConstraints.EAST;
        gbc.insets = new Insets(30, 30, 30, 100);
        backgroundPanel.add(card, gbc);

        setContentPane(backgroundPanel);

        loginButton.addActionListener(e -> performLogin());
        passwordField.addActionListener(e -> performLogin());
    }

    private void performLogin() {
        String username = usernameField.getActualText().trim();
        char[] passwordChars = passwordField.getActualPassword();

        if (username.isBlank() || passwordChars.length == 0) {
            Arrays.fill(passwordChars, '\0');
            statusLabel.setForeground(Color.RED);
            statusLabel.setText("Username dan password wajib diisi.");
            return;
        }

        String password = new String(passwordChars);
        Arrays.fill(passwordChars, '\0');

        loginButton.setEnabled(false);
        statusLabel.setForeground(PRIMARY_COLOR);
        statusLabel.setText("Sedang memverifikasi akun...");

        new SwingWorker<Optional<User>, Void>() {
            @Override
            protected Optional<User> doInBackground() throws Exception {
                return authService.login(username, password);
            }

            @Override
            protected void done() {
                loginButton.setEnabled(true);
                passwordField.clearInput();

                try {
                    Optional<User> result = get();
                    if (result.isEmpty()) {
                        usernameField.clearInput();
                        passwordField.clearInput();
                        usernameField.requestFocusInWindow();
                        statusLabel.setForeground(Color.RED);
                        statusLabel.setText("Username atau password salah.");
                        return;
                    }

                    User user = result.get();
                    switch (user.getRole()) {
                        case "ADMIN" -> new DashboardAdmin().setVisible(true);
                        case "MAHASISWA" -> new DashboardMahasiswa().setVisible(true);
                        default -> {
                            authService.logout();
                            statusLabel.setForeground(Color.RED);
                            statusLabel.setText("Role pengguna tidak dikenali.");
                            return;
                        }
                    }
                    dispose();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    statusLabel.setText("Proses login terhenti.");
                } catch (ExecutionException e) {
                    statusLabel.setForeground(Color.RED);
                    statusLabel.setText("Terjadi kesalahan koneksi database.");
                    e.getCause().printStackTrace();
                }
            }
        }.execute();
    }
    private static class BackgroundPanel extends JPanel {
        private final Image image;

        BackgroundPanel() {
            ImageIcon icon = new ImageIcon("assets/gedungR.jpg");
            this.image = icon.getIconWidth() > 0 ? icon.getImage() : null;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);

            if (image != null) {
                int imgW = image.getWidth(this);
                int imgH = image.getHeight(this);
                if (imgW > 0 && imgH > 0) {
                    double scale = Math.max((double) getWidth() / imgW, (double) getHeight() / imgH);
                    int drawW = (int) Math.round(imgW * scale);
                    int drawH = (int) Math.round(imgH * scale);
                    int x = (getWidth() - drawW) / 2;
                    int y = (getHeight() - drawH) / 2;
                    g2.drawImage(image, x, y, drawW, drawH, this);
                }

                // Overlay tipis agar kartu putih tetap kontras
                g2.setColor(new Color(15, 23, 42, 45));
                g2.fillRect(0, 0, getWidth(), getHeight());
            } else {
                g2.setPaint(new GradientPaint(0, 0, new Color(79, 70, 229), getWidth(), getHeight(), new Color(129, 140, 248)));
                g2.fillRect(0, 0, getWidth(), getHeight());
            }
            g2.dispose();
        }
    }

    private static class RoundedCardPanel extends JPanel {
        private final int radius;

        RoundedCardPanel(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedTextField extends JTextField {
        private final String placeholder;
        private boolean showingPlaceholder = true;

        RoundedTextField(String placeholder) {
            this.placeholder = placeholder;
            setOpaque(false);
            setFont(new Font("SansSerif", Font.PLAIN, 13));
            setBorder(new EmptyBorder(10, 18, 10, 18));
            showPlaceholder();

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    if (showingPlaceholder) {
                        setText("");
                        setForeground(TEXT_DARK);
                        showingPlaceholder = false;
                    }
                }

                @Override
                public void focusLost(FocusEvent e) {
                    if (getText().isEmpty()) {
                        showPlaceholder();
                    }
                }
            });
        }

        private void showPlaceholder() {
            showingPlaceholder = true;
            setText(placeholder);
            setForeground(TEXT_MUTED);
        }

        String getActualText() {
            return showingPlaceholder ? "" : getText();
        }

        void clearInput() {
            showPlaceholder();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int arc = getHeight();
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.setColor(BORDER_GRAY);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedPillPanel extends JPanel {
        RoundedPillPanel() {
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int arc = getHeight();
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.setColor(BORDER_GRAY);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedPasswordField extends JPasswordField {
        private final String placeholder;
        private final char defaultEcho;
        private boolean showingPlaceholder = true;
        private boolean passwordVisible = false;

        RoundedPasswordField(String placeholder) {
            this.placeholder = placeholder;
            this.defaultEcho = getEchoChar();
            setOpaque(false);
            setFont(new Font("SansSerif", Font.PLAIN, 13));
            setBorder(new EmptyBorder(10, 18, 10, 6));
            showPlaceholder();

            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    if (showingPlaceholder) {
                        setText("");
                        setForeground(TEXT_DARK);
                        setEchoChar(passwordVisible ? (char) 0 : defaultEcho);
                        showingPlaceholder = false;
                    }
                }

                @Override
                public void focusLost(FocusEvent e) {
                    if (getPassword().length == 0) {
                        showPlaceholder();
                    }
                }
            });
        }

        private void showPlaceholder() {
            showingPlaceholder = true;
            setEchoChar((char) 0);
            setText(placeholder);
            setForeground(TEXT_MUTED);
        }

        void setPasswordVisible(boolean visible) {
            this.passwordVisible = visible;
            if (!showingPlaceholder) {
                setEchoChar(visible ? (char) 0 : defaultEcho);
            }
        }

        char[] getActualPassword() {
            return showingPlaceholder ? new char[0] : getPassword();
        }

        void clearInput() {
            showPlaceholder();
        }
    }

    private static class EyeIcon implements Icon {
        private boolean passwordVisible = false;

        void setPasswordVisible(boolean visible) {
            this.passwordVisible = visible;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(TEXT_MUTED);
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            g2.drawArc(x + 1, y + 3, 18, 12, 0, 180);
            g2.drawArc(x + 1, y + 3, 18, 12, 180, 180);
            // Pupil mata
            g2.fillOval(x + 7, y + 6, 6, 6);

            if (!passwordVisible) {
                g2.drawLine(x + 3, y + 15, x + 17, y + 3);
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 20;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }
    }

    private static class RoundedButton extends JButton {
        RoundedButton(String text) {
            super(text);
            setFont(new Font("SansSerif", Font.BOLD, 14));
            setForeground(Color.WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int arc = getHeight();
            g2.setColor(getModel().isRollover() ? PRIMARY_HOVER : PRIMARY_COLOR);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
