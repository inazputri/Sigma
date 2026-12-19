
package sigma.gui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import sigma.model.Gedung;
import sigma.model.User;
import sigma.service.AuthService;
import sigma.service.GedungService;
import sigma.util.SessionManager;

public class DashboardMahasiswa extends JFrame {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AuthService authService = new AuthService();
    private final GedungService gedungService = new GedungService();

    private final DefaultTableModel modelGedung = new DefaultTableModel(
            new String[]{"ID", "Kode", "Nama Gedung", "Lokasi", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel modelJadwal = new DefaultTableModel(
            new String[]{"ID", "Gedung", "Waktu Mulai", "Waktu Selesai", "Keperluan", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    private final JTable tblGedung = new JTable(modelGedung);
    private final JTable tblJadwal = new JTable(modelJadwal);
    private final JTextArea txtDetailGedung = new JTextArea(4, 30);
    private final JComboBox<Gedung> cbGedung = new JComboBox<>();
    private final JTextField txtMulai = new JTextField("2026-12-25 08:00", 16);
    private final JTextField txtSelesai = new JTextField("2026-12-25 12:00", 16);
    private final JSpinner spnPeserta = new JSpinner(new SpinnerNumberModel(50, 1, 5000, 5));
    private final JTextField txtKeperluan = new JTextField(25);
    private List<Gedung> daftarGedung = new ArrayList<>();

    public DashboardMahasiswa() {

        if (!SessionManager.hasRole("MAHASISWA")) {
            throw new IllegalStateException(
                "Akses hanya untuk Mahasiswa."
            );
        }

        User user = SessionManager.getCurrentUser();

        setTitle("SIGMA - Dashboard Mahasiswa");
        setSize(900, 580);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel title = new JLabel("Dashboard Mahasiswa");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        JLabel welcome = new JLabel("Selamat datang, " + user.getFullName());

        JPanel headerLeft = new JPanel(new GridLayout(2, 1));
        headerLeft.add(title);
        headerLeft.add(welcome);

        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> logout());

        JPanel header = new JPanel(new BorderLayout());
        header.add(headerLeft, BorderLayout.WEST);
        header.add(logoutButton, BorderLayout.EAST);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Daftar & Detail Gedung", buildGedungTab());
        tabs.addTab("Ajukan Reservasi", buildReservasiTab());
        tabs.addTab("Jadwal & Reservasi Saya", buildJadwalTab());

        mainPanel.add(header, BorderLayout.NORTH);
        mainPanel.add(tabs, BorderLayout.CENTER);
        add(mainPanel);

        loadGedungAsync();
        loadJadwalDummy();
    }

    private JPanel buildGedungTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        tblGedung.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tblGedung.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) tampilkanDetailGedung();
        });

        txtDetailGedung.setEditable(false);
        txtDetailGedung.setLineWrap(true);
        txtDetailGedung.setWrapStyleWord(true);
        txtDetailGedung.setBorder(BorderFactory.createTitledBorder("Detail Gedung"));

        JButton btnRefresh = new JButton("Refresh Data Gedung");
        btnRefresh.addActionListener(e -> loadGedungAsync());

        JPanel bottom = new JPanel(new BorderLayout(5, 5));
        bottom.add(new JScrollPane(txtDetailGedung), BorderLayout.CENTER);
        bottom.add(btnRefresh, BorderLayout.EAST);

        panel.add(new JScrollPane(tblGedung), BorderLayout.CENTER);
        panel.add(bottom, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildReservasiTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(15, 15, 15, 15));

        cbGedung.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                        boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Gedung g) {
                    setText(g.getBuildingCode() + " - " + g.getNamaGedung());
                }
                return this;
            }
        });

        JPanel form = new JPanel(new GridLayout(5, 2, 10, 10));
        form.add(new JLabel("Pilih Gedung:")); form.add(cbGedung);
        form.add(new JLabel("Waktu Mulai (YYYY-MM-DD HH:mm):")); form.add(txtMulai);
        form.add(new JLabel("Waktu Selesai (YYYY-MM-DD HH:mm):")); form.add(txtSelesai);
        form.add(new JLabel("Jumlah Peserta:")); form.add(spnPeserta);
        form.add(new JLabel("Keperluan:")); form.add(txtKeperluan);

        JButton btnAjukan = new JButton("Ajukan Reservasi");
        btnAjukan.addActionListener(e -> ajukanReservasiAsync());

        panel.add(form, BorderLayout.NORTH);
        panel.add(btnAjukan, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildJadwalTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JButton btnBatal = new JButton("Batalkan Pengajuan (PENDING)");
        btnBatal.addActionListener(e -> batalkanReservasiAsync());

        panel.add(new JScrollPane(tblJadwal), BorderLayout.CENTER);
        panel.add(btnBatal, BorderLayout.SOUTH);
        return panel;
    }

    private void loadGedungAsync() {
        new SwingWorker<List<Gedung>, Void>() {
            @Override
            protected List<Gedung> doInBackground() throws Exception {
                return gedungService.getGedungAktif();
            }

            @Override
            protected void done() {
                try {
                    daftarGedung = get();
                    modelGedung.setRowCount(0);
                    cbGedung.removeAllItems();
                    for (Gedung g : daftarGedung) {
                        modelGedung.addRow(new Object[]{
                                g.getIdGedung(),
                                g.getBuildingCode(),
                                g.getNamaGedung(),
                                g.getLocation() == null ? "-" : g.getLocation(),
                                g.isActive() ? "Aktif" : "Nonaktif"
                        });
                        cbGedung.addItem(g);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardMahasiswa.this,
                            "Gagal memuat gedung: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void tampilkanDetailGedung() {
        int row = tblGedung.getSelectedRow();
        if (row < 0 || row >= daftarGedung.size()) {
            txtDetailGedung.setText("");
            return;
        }
        Gedung g = daftarGedung.get(row);
        txtDetailGedung.setText(
                "Kode      : " + g.getBuildingCode() + "\n"
                + "Nama      : " + g.getNamaGedung() + "\n"
                + "Lokasi    : " + (g.getLocation() == null ? "-" : g.getLocation()) + "\n"
                + "Deskripsi : " + (g.getDescription() == null ? "-" : g.getDescription())
        );
    }

    private void ajukanReservasiAsync() {
        Gedung gedung = (Gedung) cbGedung.getSelectedItem();
        String keperluan = txtKeperluan.getText().trim();
        if (gedung == null || keperluan.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Gedung dan keperluan wajib diisi.");
            return;
        }

        LocalDateTime mulai, selesai;
        try {
            mulai = LocalDateTime.parse(txtMulai.getText().trim(), DT_FORMAT);
            selesai = LocalDateTime.parse(txtSelesai.getText().trim(), DT_FORMAT);
        } catch (DateTimeParseException ex) {
            JOptionPane.showMessageDialog(this, "Format waktu harus YYYY-MM-DD HH:mm.");
            return;
        }
        if (!mulai.isBefore(selesai)) {
            JOptionPane.showMessageDialog(this, "Waktu selesai harus setelah waktu mulai.");
            return;
        }

        int peserta = (int) spnPeserta.getValue();
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                return null;
            }

            @Override
            protected void done() {
                modelJadwal.addRow(new Object[]{
                        modelJadwal.getRowCount() + 1,
                        gedung.getNamaGedung(),
                        mulai.format(DT_FORMAT),
                        selesai.format(DT_FORMAT),
                        keperluan + " (" + peserta + " org)",
                        "PENDING"
                });
                txtKeperluan.setText("");
                JOptionPane.showMessageDialog(DashboardMahasiswa.this, "Pengajuan reservasi berhasil dikirim.");
            }
        }.execute();
    }

    private void batalkanReservasiAsync() {
        int row = tblJadwal.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih pengajuan yang ingin dibatalkan.");
            return;
        }
        if (!"PENDING".equals(modelJadwal.getValueAt(row, 5))) {
            JOptionPane.showMessageDialog(this, "Hanya status PENDING yang dapat dibatalkan.");
            return;
        }
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() { return null; }
            @Override protected void done() { modelJadwal.setValueAt("CANCELLED", row, 5); }
        }.execute();
    }

    private void loadJadwalDummy() {
        modelJadwal.addRow(new Object[]{1, "Auditorium Unram", "2026-12-20 08:00", "2026-12-20 13:00", "Seminar HIMATIKA", "APPROVED"});
    }

    private void logout() {

        SessionManager.logout();

        dispose();

        new LoginFrame().setVisible(true);
    }
}