package sigma.gui;

import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.regex.Pattern;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

import sigma.model.Fasilitas;
import sigma.model.Gedung;
import sigma.model.Reservasi;
import sigma.model.ReservationStatusHistory;
import sigma.model.User;
import sigma.service.ApprovalService;
import sigma.service.AuthService;
import sigma.service.FasilitasService;
import sigma.service.GedungService;
import sigma.service.ReservationService;
import sigma.util.SessionManager;

public class DashboardAdmin extends JFrame {

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private static final Color SIDEBAR_BG = new Color(30, 27, 75);
    private static final Color SIDEBAR_CARD = new Color(49, 46, 129);
    private static final Color PRIMARY = new Color(79, 70, 229);
    private static final Color PRIMARY_HOVER = new Color(67, 56, 202);
    private static final Color BG_PAGE = new Color(244, 245, 250);
    private static final Color BORDER_GRAY = new Color(226, 232, 240);
    private static final Color TEXT_DARK = new Color(24, 24, 27);
    private static final Color TEXT_MUTED = new Color(113, 113, 122);
    private static final Color SUCCESS = new Color(22, 163, 74);
    private static final Color WARNING = new Color(217, 119, 6);
    private static final Color DANGER = new Color(220, 38, 38);

    private final AuthService authService = new AuthService();
    private final GedungService gedungService = new GedungService();
    private final FasilitasService fasilitasService = new FasilitasService();
    private final ReservationService reservationService = new ReservationService();
    private final ApprovalService approvalService = new ApprovalService();

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(cardLayout);
    private final JLabel lblPageTitle = new JLabel("Overview");

    private final JLabel kpiTotalGedung = new JLabel("0");
    private final JLabel kpiGedungAktif = new JLabel("0");
    private final JLabel kpiPending = new JLabel("0");
    private final JLabel kpiApproved = new JLabel("0");

    private final DefaultTableModel modelGedung = new DefaultTableModel(
            new String[] { "ID", "Kode", "Nama Gedung", "Lokasi", "Status" }, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final DefaultTableModel modelFasilitas = new DefaultTableModel(
            new String[] { "ID", "Nama Fasilitas", "Deskripsi" }, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };
    private final DefaultTableModel modelVerifikasi = new DefaultTableModel(
            new String[] { "ID", "Pemohon", "Gedung", "Waktu Mulai", "Waktu Selesai", "Keperluan", "Status",
                    "Catatan" },
            0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    private final JTable tblGedung = new JTable(modelGedung);
    private final JTable tblFasilitas = new JTable(modelFasilitas);
    private final JTable tblVerifikasi = new JTable(modelVerifikasi);
    private final JTable tblOverview = new JTable(modelVerifikasi);
    private List<Gedung> daftarGedung = new ArrayList<>();
    private List<Fasilitas> daftarFasilitas = new ArrayList<>();

    //
    private record DataVerifikasi(Map<Long, String> namaGedung, List<Reservasi> reservasi) {
    }

    public DashboardAdmin() {
        if (!SessionManager.hasRole("ADMIN")) {
            throw new IllegalStateException("Akses hanya untuk Admin.");
        }

        User user = SessionManager.getCurrentUser();

        setTitle("SIGMA - Dashboard Admin");
        setSize(1120, 680);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BG_PAGE);

        root.add(buildSidebar(user), BorderLayout.WEST);

        JPanel mainArea = new JPanel(new BorderLayout());
        mainArea.setBackground(BG_PAGE);
        mainArea.add(buildTopBar(), BorderLayout.NORTH);

        contentCards.setOpaque(false);
        contentCards.setBorder(new EmptyBorder(20, 24, 20, 24));
        contentCards.add(buildOverviewPage(), "OVERVIEW");
        contentCards.add(buildGedungPage(), "GEDUNG");
        contentCards.add(buildFasilitasPage(), "FASILITAS");
        contentCards.add(buildVerifikasiPage(), "VERIFIKASI");

        mainArea.add(contentCards, BorderLayout.CENTER);
        root.add(mainArea, BorderLayout.CENTER);
        setContentPane(root);

        loadGedungAsync();
        loadFasilitasAsync();
        loadVerifikasiAsync();
    }

    // Penambahan untuk pemanggilan persetujuan dan penolakan reservasi
    private long currentAdminId() {
        return SessionManager.getCurrentUser().getUserId();
    }

    private List<Reservasi> fetchPending() throws Exception {
        return approvalService.getPending();
    }

    private List<Reservasi> fetchJadwal(long buildingId) throws Exception {
        return reservationService.getJadwalGedung(buildingId);
    }

    private void approveReservasi(long reservationId, String catatan) throws Exception {
        approvalService.setujui(reservationId, currentAdminId(), catatan);
    }

    private void rejectReservasi(long reservationId, String alasan) throws Exception {
        approvalService.tolak(reservationId, currentAdminId(), alasan);
    }

    private String namaPemohon(long userId) {
        return "User #" + userId;
    }

    // =====================================================================
    private String pesanError(Exception ex) {
        Throwable t = (ex instanceof ExecutionException && ex.getCause() != null) ? ex.getCause() : ex;
        return t.getMessage() == null ? t.toString() : t.getMessage();
    }

    private Object[] toRow(Reservasi r, Map<Long, String> namaGedung) {
        String catatan = "-";
        if (r.getStatus() == Reservasi.Status.REJECTED && r.getRejectionReason() != null) {
            catatan = r.getRejectionReason();
        } else if (r.getStatus() == Reservasi.Status.CANCELLED && r.getCancellationReason() != null) {
            catatan = r.getCancellationReason();
        }
        return new Object[] {
                r.getReservationId(),
                namaPemohon(r.getUserId()),
                namaGedung.getOrDefault(r.getBuildingId(), "Gedung #" + r.getBuildingId()),
                r.getStartTime().format(DT_FORMAT),
                r.getEndTime().format(DT_FORMAT),
                r.getPurpose(),
                r.getStatus().name(),
                catatan
        };
    }

    private JPanel buildSidebar(User user) {
        JPanel sidebar = new JPanel();
        sidebar.setPreferredSize(new Dimension(255, 0));
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(new EmptyBorder(26, 18, 22, 18));

        JLabel logo = new JLabel("SIGMA");
        logo.setFont(new Font("SansSerif", Font.BOLD, 24));
        logo.setForeground(Color.WHITE);
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subLogo = new JLabel("Universitas Mataram");
        subLogo.setFont(new Font("SansSerif", Font.PLAIN, 12));
        subLogo.setForeground(new Color(165, 180, 252));
        subLogo.setAlignmentX(Component.LEFT_ALIGNMENT);

        RoundedPanel profileCard = new RoundedPanel(18, SIDEBAR_CARD);
        profileCard.setLayout(new BoxLayout(profileCard, BoxLayout.Y_AXIS));
        profileCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        profileCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        profileCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lblName = new JLabel(user.getFullName());
        lblName.setFont(new Font("SansSerif", Font.BOLD, 13));
        lblName.setForeground(Color.WHITE);
        JLabel lblRole = new JLabel("Administrator");
        lblRole.setFont(new Font("SansSerif", Font.PLAIN, 11));
        lblRole.setForeground(new Color(199, 210, 254));
        profileCard.add(lblName);
        profileCard.add(Box.createVerticalStrut(3));
        profileCard.add(lblRole);

        sidebar.add(logo);
        sidebar.add(Box.createVerticalStrut(2));
        sidebar.add(subLogo);
        sidebar.add(Box.createVerticalStrut(20));
        sidebar.add(profileCard);
        sidebar.add(Box.createVerticalStrut(24));

        sidebar.add(createNavButton("Overview", "OVERVIEW"));
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(createNavButton("Kelola Gedung", "GEDUNG"));
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(createNavButton("Kelola Fasilitas", "FASILITAS"));
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(createNavButton("Verifikasi & Jadwal", "VERIFIKASI"));
        sidebar.add(Box.createVerticalGlue());

        PillButton logoutBtn = new PillButton("Logout", DANGER, new Color(185, 28, 28));
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        logoutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutBtn.addActionListener(e -> logout());
        sidebar.add(logoutBtn);

        return sidebar;
    }

    private JButton createNavButton(String title, String cardName) {
        PillButton btn = new PillButton(title, SIDEBAR_BG, SIDEBAR_CARD);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(new EmptyBorder(10, 16, 10, 16));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> {
            lblPageTitle.setText(title);
            cardLayout.show(contentCards, cardName);
            if ("GEDUNG".equals(cardName) || "OVERVIEW".equals(cardName)) {
                loadGedungAsync();
            }
            if ("FASILITAS".equals(cardName)) {
                loadFasilitasAsync();
            }
            if ("OVERVIEW".equals(cardName) || "VERIFIKASI".equals(cardName)) {
                loadVerifikasiAsync();
            }
        });
        return btn;
    }

    private JPanel buildTopBar() {
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_GRAY),
                new EmptyBorder(16, 24, 16, 24)));

        lblPageTitle.setFont(new Font("SansSerif", Font.BOLD, 22));
        lblPageTitle.setForeground(TEXT_DARK);

        PillButton btnSync = new PillButton("Refresh Data", PRIMARY, PRIMARY_HOVER);
        btnSync.addActionListener(e -> {
            loadGedungAsync();
            loadFasilitasAsync();
            loadVerifikasiAsync();
        });

        topBar.add(lblPageTitle, BorderLayout.WEST);
        topBar.add(btnSync, BorderLayout.EAST);
        return topBar;
    }

    private JPanel buildOverviewPage() {
        JPanel page = new JPanel(new BorderLayout(0, 20));
        page.setOpaque(false);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 16, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(createKpiCard("Total Gedung", kpiTotalGedung, PRIMARY));
        kpiGrid.add(createKpiCard("Gedung Aktif", kpiGedungAktif, SUCCESS));
        kpiGrid.add(createKpiCard("Menunggu Verifikasi", kpiPending, WARNING));
        kpiGrid.add(createKpiCard("Reservasi Disetujui", kpiApproved, new Color(14, 165, 233)));

        RoundedPanel tableCard = new RoundedPanel(24, Color.WHITE);
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel title = new JLabel("Aktivitas Pengajuan Reservasi Terbaru");
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        title.setForeground(TEXT_DARK);

        styleTable(tblOverview, 6);
        JScrollPane scroll = new JScrollPane(tblOverview);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));

        tableCard.add(title, BorderLayout.NORTH);
        tableCard.add(scroll, BorderLayout.CENTER);

        page.add(kpiGrid, BorderLayout.NORTH);
        page.add(tableCard, BorderLayout.CENTER);
        return page;
    }

    private JPanel createKpiCard(String title, JLabel valueLabel, Color accent) {
        RoundedPanel card = new RoundedPanel(20, Color.WHITE);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel bar = new JPanel();
        bar.setPreferredSize(new Dimension(36, 4));
        bar.setBackground(accent);

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        top.setOpaque(false);
        top.add(bar);

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("SansSerif", Font.PLAIN, 12));
        lblTitle.setForeground(TEXT_MUTED);

        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 28));
        valueLabel.setForeground(TEXT_DARK);

        JPanel textPanel = new JPanel(new GridLayout(2, 1, 0, 4));
        textPanel.setOpaque(false);
        textPanel.add(lblTitle);
        textPanel.add(valueLabel);

        card.add(top, BorderLayout.NORTH);
        card.add(textPanel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildGedungPage() {
        RoundedPanel card = new RoundedPanel(24, Color.WHITE);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);

        JLabel heading = new JLabel("Daftar Gedung Universitas Mataram");
        heading.setFont(new Font("SansSerif", Font.BOLD, 16));
        heading.setForeground(TEXT_DARK);

        JTextField txtSearch = new JTextField(18);
        txtSearch.setFont(new Font("SansSerif", Font.PLAIN, 13));
        txtSearch.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1),
                new EmptyBorder(6, 10, 6, 10)));
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchPanel.setOpaque(false);
        searchPanel.add(new JLabel("Cari:"));
        searchPanel.add(txtSearch);

        header.add(heading, BorderLayout.WEST);
        header.add(searchPanel, BorderLayout.EAST);

        styleTable(tblGedung, 4);
        tblGedung.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        attachSearch(txtSearch, tblGedung);

        JScrollPane scroll = new JScrollPane(tblGedung);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));

        PillButton btnTambah = new PillButton("Tambah Gedung", SUCCESS, new Color(21, 128, 61));
        PillButton btnUbah = new PillButton("Ubah Gedung", PRIMARY, PRIMARY_HOVER);
        PillButton btnToggle = new PillButton("Aktif / Nonaktifkan", WARNING, new Color(180, 83, 9));
        PillButton btnRefresh = new PillButton("Refresh", new Color(100, 116, 139), new Color(71, 85, 105));

        btnTambah.addActionListener(e -> showGedungDialog(null));
        btnUbah.addActionListener(e -> {
            int viewRow = tblGedung.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(this, "Pilih gedung terlebih dahulu.");
                return;
            }
            int modelRow = tblGedung.convertRowIndexToModel(viewRow);
            showGedungDialog(daftarGedung.get(modelRow));
        });
        btnToggle.addActionListener(e -> toggleStatusGedungAsync());
        btnRefresh.addActionListener(e -> loadGedungAsync());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(btnTambah);
        actions.add(btnUbah);
        actions.add(btnToggle);
        actions.add(btnRefresh);

        card.add(header, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildFasilitasPage() {
        RoundedPanel card = new RoundedPanel(24, Color.WHITE);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);

        JLabel heading = new JLabel("Master Data Fasilitas Gedung");
        heading.setFont(new Font("SansSerif", Font.BOLD, 16));
        heading.setForeground(TEXT_DARK);

        JTextField txtSearch = new JTextField(18);
        txtSearch.setFont(new Font("SansSerif", Font.PLAIN, 13));
        txtSearch.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1),
                new EmptyBorder(6, 10, 6, 10)));
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchPanel.setOpaque(false);
        searchPanel.add(new JLabel("Cari:"));
        searchPanel.add(txtSearch);

        header.add(heading, BorderLayout.WEST);
        header.add(searchPanel, BorderLayout.EAST);

        styleTable(tblFasilitas, -1);
        tblFasilitas.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        attachSearch(txtSearch, tblFasilitas);

        JScrollPane scroll = new JScrollPane(tblFasilitas);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));

        PillButton btnTambah = new PillButton("Tambah Fasilitas", SUCCESS, new Color(21, 128, 61));
        PillButton btnUbah = new PillButton("Ubah Fasilitas", PRIMARY, PRIMARY_HOVER);
        PillButton btnHapus = new PillButton("Hapus Fasilitas", DANGER, new Color(185, 28, 28));
        PillButton btnRefresh = new PillButton("Refresh", new Color(100, 116, 139), new Color(71, 85, 105));

        btnTambah.addActionListener(e -> showFasilitasDialog(null));
        btnUbah.addActionListener(e -> {
            int viewRow = tblFasilitas.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(this, "Pilih fasilitas terlebih dahulu.");
                return;
            }
            int modelRow = tblFasilitas.convertRowIndexToModel(viewRow);
            showFasilitasDialog(daftarFasilitas.get(modelRow));
        });
        btnHapus.addActionListener(e -> hapusFasilitasAsync());
        btnRefresh.addActionListener(e -> loadFasilitasAsync());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(btnTambah);
        actions.add(btnUbah);
        actions.add(btnHapus);
        actions.add(btnRefresh);

        card.add(header, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildVerifikasiPage() {
        RoundedPanel card = new RoundedPanel(24, Color.WHITE);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);

        JLabel heading = new JLabel("Verifikasi & Jadwal Reservasi");
        heading.setFont(new Font("SansSerif", Font.BOLD, 16));
        heading.setForeground(TEXT_DARK);

        JTextField txtSearch = new JTextField(18);
        txtSearch.setFont(new Font("SansSerif", Font.PLAIN, 13));
        txtSearch.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1),
                new EmptyBorder(6, 10, 6, 10)));
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchPanel.setOpaque(false);
        searchPanel.add(new JLabel("Cari:"));
        searchPanel.add(txtSearch);

        header.add(heading, BorderLayout.WEST);
        header.add(searchPanel, BorderLayout.EAST);

        styleTable(tblVerifikasi, 6);
        tblVerifikasi.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        attachSearch(txtSearch, tblVerifikasi);

        JScrollPane scroll = new JScrollPane(tblVerifikasi);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));

        PillButton btnRiwayat = new PillButton("Lihat Riwayat", PRIMARY, PRIMARY_HOVER);
        PillButton btnSetuju = new PillButton("Setujui", SUCCESS, new Color(21, 128, 61));
        PillButton btnTolak = new PillButton("Tolak", DANGER, new Color(185, 28, 28));
        btnRiwayat.addActionListener(e -> lihatRiwayatAsync());
        btnSetuju.addActionListener(e -> verifikasiAsync(true));
        btnTolak.addActionListener(e -> verifikasiAsync(false));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(btnRiwayat);
        actions.add(btnSetuju);
        actions.add(btnTolak);

        card.add(header, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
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
                    int aktif = 0;
                    for (Gedung g : daftarGedung) {
                        if (g.isActive())
                            aktif++;
                        modelGedung.addRow(new Object[] {
                                g.getIdGedung(),
                                g.getBuildingCode(),
                                g.getNamaGedung(),
                                g.getLocation() == null ? "-" : g.getLocation(),
                                g.isActive() ? "Aktif" : "Nonaktif"
                        });
                    }
                    kpiTotalGedung.setText(String.valueOf(daftarGedung.size()));
                    kpiGedungAktif.setText(String.valueOf(aktif));
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardAdmin.this,
                            "Gagal memuat gedung: " + pesanError(ex), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void loadFasilitasAsync() {
        new SwingWorker<List<Fasilitas>, Void>() {
            @Override
            protected List<Fasilitas> doInBackground() throws Exception {
                return fasilitasService.getAllFasilitas();
            }

            @Override
            protected void done() {
                try {
                    daftarFasilitas = get();
                    modelFasilitas.setRowCount(0);
                    for (Fasilitas f : daftarFasilitas) {
                        modelFasilitas.addRow(new Object[] {
                                f.getFacilityId(),
                                f.getFacilityName(),
                                f.getDescription() == null ? "-" : f.getDescription()
                        });
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardAdmin.this,
                            "Gagal memuat fasilitas: " + pesanError(ex), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void showFasilitasDialog(Fasilitas existing) {
        JTextField txtName = new JTextField(existing == null ? "" : existing.getFacilityName());
        JTextField txtDesc = new JTextField(
                existing == null || existing.getDescription() == null ? "" : existing.getDescription());

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Nama Fasilitas:"));
        form.add(txtName);
        form.add(new JLabel("Deskripsi:"));
        form.add(txtDesc);

        if (JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Tambah Fasilitas" : "Ubah Fasilitas",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (existing == null) {
                    fasilitasService.tambahFasilitas(txtName.getText(), txtDesc.getText());
                } else {
                    fasilitasService.ubahFasilitas(existing.getFacilityId(), txtName.getText(), txtDesc.getText());
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    loadFasilitasAsync();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardAdmin.this, pesanError(ex), "Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void hapusFasilitasAsync() {
        int viewRow = tblFasilitas.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Pilih fasilitas terlebih dahulu.");
            return;
        }
        int modelRow = tblFasilitas.convertRowIndexToModel(viewRow);
        Fasilitas f = daftarFasilitas.get(modelRow);

        if (JOptionPane.showConfirmDialog(this,
                "Hapus fasilitas \"" + f.getFacilityName() + "\"?",
                "Konfirmasi Hapus", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                fasilitasService.hapusFasilitas(f.getFacilityId());
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    loadFasilitasAsync();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardAdmin.this, pesanError(ex), "Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void lihatRiwayatAsync() {
        int viewRow = tblVerifikasi.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Pilih reservasi terlebih dahulu untuk melihat riwayat.");
            return;
        }
        int row = tblVerifikasi.convertRowIndexToModel(viewRow);
        long id = ((Number) modelVerifikasi.getValueAt(row, 0)).longValue();

        new SwingWorker<List<ReservationStatusHistory>, Void>() {
            @Override
            protected List<ReservationStatusHistory> doInBackground() {
                return reservationService.getRiwayat(id);
            }

            @Override
            protected void done() {
                try {
                    List<ReservationStatusHistory> list = get();
                    StringBuilder sb = new StringBuilder();
                    if (list.isEmpty()) {
                        sb.append("Belum ada riwayat perubahan status.");
                    } else {
                        for (ReservationStatusHistory h : list) {
                            String waktu = h.getChangedAt() == null ? "-" : h.getChangedAt().format(DT_FORMAT);
                            String dari = h.getOldStatus() == null ? "BARU" : h.getOldStatus().name();
                            sb.append("[").append(waktu).append("] ")
                                    .append(dari).append(" -> ").append(h.getNewStatus().name())
                                    .append(" (User #").append(h.getChangedBy()).append(")\n");
                            if (h.getNotes() != null && !h.getNotes().isBlank()) {
                                sb.append("   Catatan: ").append(h.getNotes()).append("\n");
                            }
                        }
                    }
                    JTextArea area = new JTextArea(sb.toString(), 10, 44);
                    area.setEditable(false);
                    area.setLineWrap(true);
                    area.setWrapStyleWord(true);
                    JOptionPane.showMessageDialog(DashboardAdmin.this, new JScrollPane(area),
                            "Riwayat Status Reservasi #" + id, JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardAdmin.this,
                            "Gagal memuat riwayat: " + pesanError(ex), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    // Memuat data reservasi untuk admin secara asynchronous
    private void loadVerifikasiAsync() {
        new SwingWorker<DataVerifikasi, Void>() {
            @Override
            protected DataVerifikasi doInBackground() throws Exception {
                Map<Long, String> nama = new HashMap<>();
                Map<Long, Reservasi> gabung = new LinkedHashMap<>();

                for (Reservasi r : fetchPending()) {
                    gabung.put(r.getReservationId(), r);
                }
                for (Gedung g : gedungService.getAllGedung()) {
                    long idGedung = g.getIdGedung();
                    nama.put(idGedung, g.getNamaGedung());
                    for (Reservasi r : fetchJadwal(idGedung)) {
                        gabung.putIfAbsent(r.getReservationId(), r);
                    }
                }

                List<Reservasi> daftar = new ArrayList<>(gabung.values());
                daftar.sort((a, b) -> Long.compare(b.getReservationId(), a.getReservationId()));
                return new DataVerifikasi(nama, daftar);
            }

            @Override
            protected void done() {
                try {
                    DataVerifikasi data = get();
                    modelVerifikasi.setRowCount(0);
                    for (Reservasi r : data.reservasi()) {
                        modelVerifikasi.addRow(toRow(r, data.namaGedung()));
                    }
                    updateReservasiKpi();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardAdmin.this,
                            "Gagal memuat reservasi: " + pesanError(ex), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void showGedungDialog(Gedung existing) {
        JTextField txtCode = new JTextField(existing == null ? "" : existing.getBuildingCode());
        JTextField txtName = new JTextField(existing == null ? "" : existing.getNamaGedung());
        JTextField txtLoc = new JTextField(
                existing == null || existing.getLocation() == null ? "" : existing.getLocation());
        JTextField txtDesc = new JTextField(
                existing == null || existing.getDescription() == null ? "" : existing.getDescription());

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Kode Gedung:"));
        form.add(txtCode);
        form.add(new JLabel("Nama Gedung:"));
        form.add(txtName);
        form.add(new JLabel("Lokasi:"));
        form.add(txtLoc);
        form.add(new JLabel("Deskripsi:"));
        form.add(txtDesc);

        if (JOptionPane.showConfirmDialog(this, form,
                existing == null ? "Tambah Gedung" : "Ubah Gedung",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) {
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (existing == null) {
                    gedungService.tambahGedung(txtCode.getText(), txtName.getText(), txtDesc.getText(),
                            txtLoc.getText());
                } else {
                    gedungService.ubahGedung(existing.getIdGedung(), txtCode.getText(), txtName.getText(),
                            txtDesc.getText(), txtLoc.getText());
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    loadGedungAsync();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardAdmin.this, pesanError(ex), "Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void toggleStatusGedungAsync() {
        int viewRow = tblGedung.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Pilih gedung terlebih dahulu.");
            return;
        }
        int modelRow = tblGedung.convertRowIndexToModel(viewRow);
        Gedung g = daftarGedung.get(modelRow);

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
                    JOptionPane.showMessageDialog(DashboardAdmin.this, pesanError(ex), "Error",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void verifikasiAsync(boolean approve) {
        int viewRow = tblVerifikasi.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Pilih pengajuan reservasi terlebih dahulu.");
            return;
        }
        int row = tblVerifikasi.convertRowIndexToModel(viewRow);
        if (!"PENDING".equals(modelVerifikasi.getValueAt(row, 6))) {
            JOptionPane.showMessageDialog(this, "Hanya pengajuan berstatus PENDING yang dapat diverifikasi.");
            return;
        }
        long id = ((Number) modelVerifikasi.getValueAt(row, 0)).longValue();

        String input = JOptionPane.showInputDialog(this,
                approve ? "Catatan (opsional):" : "Alasan penolakan:");
        if (input == null)
            return; // dibatalkan oleh admin
        final String catatan = input.trim();
        if (!approve && catatan.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Alasan penolakan wajib diisi.");
            return;
        }

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                if (approve) {
                    approveReservasi(id, catatan);
                } else {
                    rejectReservasi(id, catatan);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    loadVerifikasiAsync();
                    JOptionPane.showMessageDialog(DashboardAdmin.this,
                            approve ? "Reservasi disetujui." : "Reservasi ditolak.");
                } catch (Exception ex) {
                    // Pesan dari service, misalnya bentrok dengan reservasi lain yang sudah disetujui.
                    JOptionPane.showMessageDialog(DashboardAdmin.this,
                            pesanError(ex), "Verifikasi Gagal", JOptionPane.WARNING_MESSAGE);
                    loadVerifikasiAsync();
                }
            }
        }.execute();
    }

    private void updateReservasiKpi() {
        int pending = 0, approved = 0;
        for (int i = 0; i < modelVerifikasi.getRowCount(); i++) {
            String status = String.valueOf(modelVerifikasi.getValueAt(i, 6));
            if ("PENDING".equals(status))
                pending++;
            else if ("APPROVED".equals(status))
                approved++;
        }
        kpiPending.setText(String.valueOf(pending));
        kpiApproved.setText(String.valueOf(approved));
    }

    private void logout() {
        authService.logout();
        dispose();
        new LoginFrame().setVisible(true);
    }

    private void styleTable(JTable table, int statusCol) {
        table.setRowHeight(34);
        table.setFont(new Font("SansSerif", Font.PLAIN, 13));
        table.setShowVerticalLines(false);
        table.setGridColor(BORDER_GRAY);
        table.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 13));
        table.getTableHeader().setBackground(new Color(248, 250, 252));
        table.getTableHeader().setForeground(TEXT_DARK);
        table.setSelectionBackground(new Color(224, 231, 255));
        table.setSelectionForeground(TEXT_DARK);
        table.setFillsViewportHeight(true);

        if (statusCol >= 0 && statusCol < table.getColumnCount()) {
            table.getColumnModel().getColumn(statusCol).setCellRenderer(new StatusRenderer());
        }
    }

    private void attachSearch(JTextField field, JTable table) {
        TableRowSorter<TableModel> sorter = new TableRowSorter<>(table.getModel());
        table.setRowSorter(sorter);
        field.getDocument().addDocumentListener(new DocumentListener() {
            private void filter() {
                String text = field.getText().trim();
                sorter.setRowFilter(text.isEmpty() ? null : RowFilter.regexFilter("(?i)" + Pattern.quote(text)));
            }

            @Override
            public void insertUpdate(DocumentEvent e) {
                filter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                filter();
            }
        });
    }

    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bg;

        RoundedPanel(int radius, Color bg) {
            this.radius = radius;
            this.bg = bg;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class PillButton extends JButton {
        private final Color normalBg;
        private final Color hoverBg;

        PillButton(String text, Color normalBg, Color hoverBg) {
            super(text);
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setForeground(Color.WHITE);
            setFocusPainted(false);
            setBorderPainted(false);
            setContentAreaFilled(false);
            setBorder(new EmptyBorder(9, 18, 9, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int arc = getHeight();
            g2.setColor(getModel().isRollover() ? hoverBg : normalBg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class StatusRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                boolean isSelected, boolean hasFocus, int row, int column) {
            JLabel lbl = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            lbl.setHorizontalAlignment(SwingConstants.CENTER);
            lbl.setFont(new Font("SansSerif", Font.BOLD, 12));
            String s = value == null ? "" : value.toString();

            if (!isSelected) {
                switch (s) {
                    case "Aktif", "APPROVED" -> {
                        lbl.setBackground(new Color(220, 252, 231));
                        lbl.setForeground(new Color(21, 128, 61));
                    }
                    case "PENDING" -> {
                        lbl.setBackground(new Color(254, 243, 199));
                        lbl.setForeground(new Color(180, 83, 9));
                    }
                    case "Nonaktif", "REJECTED", "CANCELLED" -> {
                        lbl.setBackground(new Color(254, 226, 226));
                        lbl.setForeground(new Color(185, 28, 28));
                    }
                    default -> {
                        lbl.setBackground(Color.WHITE);
                        lbl.setForeground(TEXT_DARK);
                    }
                }
            }
            return lbl;
        }
    }
}
