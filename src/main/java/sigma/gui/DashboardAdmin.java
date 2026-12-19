
package sigma.gui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

import sigma.model.Gedung;
import sigma.model.User;
import sigma.service.AuthService;
import sigma.service.GedungService;
import sigma.util.SessionManager;
public class DashboardAdmin extends JFrame {

    private final AuthService authService = new AuthService();
    private final GedungService gedungService = new GedungService();

    private final DefaultTableModel modelGedung = new DefaultTableModel(
            new String[]{"ID", "Kode", "Nama Gedung", "Lokasi", "Status"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final DefaultTableModel modelVerifikasi = new DefaultTableModel(
            new String[]{"ID", "Pemohon", "Gedung", "Waktu Mulai", "Waktu Selesai", "Keperluan", "Status", "Catatan"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };

    private final JTable tblGedung = new JTable(modelGedung);
    private final JTable tblVerifikasi = new JTable(modelVerifikasi);
    private List<Gedung> daftarGedung = new ArrayList<>();

    public DashboardAdmin() {

        if (!SessionManager.hasRole("ADMIN")) {
            throw new IllegalStateException("Akses hanya untuk Admin.");
        }

        User user = SessionManager.getCurrentUser();

        setTitle("SIGMA - Dashboard Admin");
        setSize(920, 580);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBorder(new EmptyBorder(15, 20, 15, 20));

        JLabel title = new JLabel("Dashboard Administrator");
        title.setFont(new Font("SansSerif", Font.BOLD, 22));
        JLabel welcome = new JLabel("Selamat datang, " + user.getFullName() + " (Admin)");

        JPanel headerLeft = new JPanel(new GridLayout(2, 1));
        headerLeft.add(title);
        headerLeft.add(welcome);

        JButton logoutButton = new JButton("Logout");
        logoutButton.addActionListener(e -> logout());

        JPanel header = new JPanel(new BorderLayout());
        header.add(headerLeft, BorderLayout.WEST);
        header.add(logoutButton, BorderLayout.EAST);

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Kelola Gedung", buildGedungTab());
        tabs.addTab("Verifikasi & Jadwal Reservasi", buildVerifikasiTab());

        mainPanel.add(header, BorderLayout.NORTH);
        mainPanel.add(tabs, BorderLayout.CENTER);
        add(mainPanel);

        loadGedungAsync();
        loadVerifikasiDummy();
    }

    private JPanel buildGedungTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JButton btnTambah = new JButton("Tambah Gedung");
        JButton btnUbah = new JButton("Ubah Gedung");
        JButton btnToggle = new JButton("Aktif / Nonaktifkan");
        JButton btnRefresh = new JButton("Refresh");

        btnTambah.addActionListener(e -> showGedungDialog(null));
        btnUbah.addActionListener(e -> {
            int row = tblGedung.getSelectedRow();
            if (row < 0) {
                JOptionPane.showMessageDialog(this, "Pilih gedung terlebih dahulu.");
                return;
            }
            showGedungDialog(daftarGedung.get(row));
        });
        btnToggle.addActionListener(e -> toggleStatusGedungAsync());
        btnRefresh.addActionListener(e -> loadGedungAsync());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(btnTambah);
        actions.add(btnUbah);
        actions.add(btnToggle);
        actions.add(btnRefresh);

        panel.add(new JScrollPane(tblGedung), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel buildVerifikasiTab() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(new EmptyBorder(10, 10, 10, 10));

        JButton btnSetuju = new JButton("Setujui");
        JButton btnTolak = new JButton("Tolak");
        btnSetuju.addActionListener(e -> verifikasiAsync(true));
        btnTolak.addActionListener(e -> verifikasiAsync(false));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.add(btnSetuju);
        actions.add(btnTolak);

        panel.add(new JScrollPane(tblVerifikasi), BorderLayout.CENTER);
        panel.add(actions, BorderLayout.SOUTH);
        return panel;
    }

    private void loadGedungAsync() {
        new SwingWorker<List<Gedung>, Void>() {
            @Override
            protected List<Gedung> doInBackground() throws Exception {
                return gedungService.getAllGedung();
            }

            @Override
            protected void done() {
                try {
                    daftarGedung = get();
                    modelGedung.setRowCount(0);
                    for (Gedung g : daftarGedung) {
                        modelGedung.addRow(new Object[]{
                                g.getIdGedung(),
                                g.getBuildingCode(),
                                g.getNamaGedung(),
                                g.getLocation() == null ? "-" : g.getLocation(),
                                g.isActive() ? "Aktif" : "Nonaktif"
                        });
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardAdmin.this,
                            "Gagal memuat gedung: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void showGedungDialog(Gedung existing) {
        JTextField txtCode = new JTextField(existing == null ? "" : existing.getBuildingCode());
        JTextField txtName = new JTextField(existing == null ? "" : existing.getNamaGedung());
        JTextField txtLoc = new JTextField(existing == null || existing.getLocation() == null ? "" : existing.getLocation());
        JTextField txtDesc = new JTextField(existing == null || existing.getDescription() == null ? "" : existing.getDescription());

        JPanel form = new JPanel(new GridLayout(0, 2, 6, 6));
        form.add(new JLabel("Kode Gedung:")); form.add(txtCode);
        form.add(new JLabel("Nama Gedung:")); form.add(txtName);
        form.add(new JLabel("Lokasi:")); form.add(txtLoc);
        form.add(new JLabel("Deskripsi:")); form.add(txtDesc);

        if (JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Tambah Gedung" : "Ubah Gedung",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (existing == null) {
                    gedungService.tambahGedung(txtCode.getText(), txtName.getText(), txtDesc.getText(), txtLoc.getText());
                } else {
                    gedungService.ubahGedung(existing.getIdGedung(), txtCode.getText(), txtName.getText(), txtDesc.getText(), txtLoc.getText());
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    loadGedungAsync();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(DashboardAdmin.this, cause.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void toggleStatusGedungAsync() {
        int row = tblGedung.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih gedung terlebih dahulu.");
            return;
        }
        Gedung g = daftarGedung.get(row);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (g.isActive()) {
                    gedungService.nonaktifkanGedung(g.getIdGedung());
                } else {
                    gedungService.aktifkanGedung(g.getIdGedung());
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    loadGedungAsync();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardAdmin.this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void verifikasiAsync(boolean approve) {
        int row = tblVerifikasi.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Pilih pengajuan reservasi terlebih dahulu.");
            return;
        }
        String catatan = JOptionPane.showInputDialog(this, approve ? "Catatan (opsional):" : "Alasan penolakan:");
        if (catatan == null) return;

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                return null;
            }

            @Override
            protected void done() {
                modelVerifikasi.setValueAt(approve ? "APPROVED" : "REJECTED", row, 6);
                modelVerifikasi.setValueAt(catatan.isBlank() ? "-" : catatan, row, 7);
            }
        }.execute();
    }

    private void loadVerifikasiDummy() {
        modelVerifikasi.addRow(new Object[]{1, "Baiq Aulia", "Auditorium Unram", "2026-12-20 08:00", "2026-12-20 13:00", "Seminar HIMATIKA", "PENDING", "-"});
        modelVerifikasi.addRow(new Object[]{2, "M. Rizki", "Ruang Sidang FT", "2026-12-22 13:00", "2026-12-22 16:00", "Workshop Gemastik", "APPROVED", "Koordinasi H-1"});
    }
    private void logout() {

        SessionManager.logout();

        dispose();

        new LoginFrame().setVisible(true);
    }
}