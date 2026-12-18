
package sigma.gui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import sigma.model.User;
import sigma.util.SessionManager;

public class DashboardAdmin extends JFrame {

    public DashboardAdmin() {

        if (!SessionManager.hasRole("ADMIN")) {
            throw new IllegalStateException(
                "Akses hanya untuk Admin."
            );
        }

        User user = SessionManager.getCurrentUser();

        setTitle("SIGMA - Dashboard Admin");
        setSize(850, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(20, 25, 20, 25));

        JLabel title = new JLabel("Dashboard Administrator");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));

        JLabel welcome = new JLabel(
            "Selamat datang, " + user.getFullName()
            + " (Admin)"
        );

        JPanel header = new JPanel(new GridLayout(2, 1, 5, 5));
        header.add(title);
        header.add(welcome);

        JPanel content = new JPanel(new GridLayout(2, 2, 15, 15));

        content.add(createMenuCard("Kelola Gedung"));
        content.add(createMenuCard("Kelola Fasilitas"));
        content.add(createMenuCard("Persetujuan Reservasi"));
        content.add(createMenuCard("Jadwal dan Riwayat"));

        JButton logoutButton = new JButton("Logout");

        logoutButton.addActionListener(e -> logout());

        mainPanel.add(header, BorderLayout.NORTH);
        mainPanel.add(content, BorderLayout.CENTER);
        mainPanel.add(logoutButton, BorderLayout.SOUTH);

        add(mainPanel);
    }

    private JPanel createMenuCard(String title) {

        JPanel card = new JPanel(new BorderLayout());
        card.setBorder(
            BorderFactory.createTitledBorder(title)
        );

        JLabel label = new JLabel(
            "Fitur akan diimplementasikan pada tahap berikutnya.",
            SwingConstants.CENTER
        );

        card.add(label, BorderLayout.CENTER);

        return card;
    }

    private void logout() {

        SessionManager.logout();

        dispose();

        new LoginFrame().setVisible(true);
    }
}