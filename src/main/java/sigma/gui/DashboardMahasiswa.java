
package sigma.gui;

import java.awt.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import sigma.model.User;
import sigma.util.SessionManager;

public class DashboardMahasiswa extends JFrame {

    public DashboardMahasiswa() {

        if (!SessionManager.hasRole("MAHASISWA")) {
            throw new IllegalStateException(
                "Akses hanya untuk Mahasiswa."
            );
        }

        User user = SessionManager.getCurrentUser();

        setTitle("SIGMA - Dashboard Mahasiswa");
        setSize(850, 550);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(15, 15));
        mainPanel.setBorder(new EmptyBorder(20, 25, 20, 25));

        JLabel title = new JLabel("Dashboard Mahasiswa");
        title.setFont(new Font("SansSerif", Font.BOLD, 24));

        JLabel welcome = new JLabel(
            "Selamat datang, " + user.getFullName()
        );

        JPanel header = new JPanel(new GridLayout(2, 1, 5, 5));
        header.add(title);
        header.add(welcome);

        JPanel content = new JPanel(new GridLayout(2, 2, 15, 15));

        content.add(createMenuCard("Daftar Gedung"));
        content.add(createMenuCard("Detail dan Fasilitas Gedung"));
        content.add(createMenuCard("Ajukan Reservasi"));
        content.add(createMenuCard("Reservasi Saya"));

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