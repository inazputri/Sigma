package sigma.gui;

import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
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
import sigma.service.AuthService;
import sigma.service.GedungService;
import sigma.service.ReservationService;
import sigma.util.SessionManager;

public class DashboardMahasiswa extends JFrame {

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
    private final ReservationService reservationService = new ReservationService();

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentCards = new JPanel(cardLayout);
    private final JLabel lblPageTitle = new JLabel("Overview");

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
    private final DefaultTableModel modelJadwal = new DefaultTableModel(
            new String[] { "ID", "Gedung", "Waktu Mulai", "Waktu Selesai", "Keperluan", "Status" }, 0) {
        @Override
        public boolean isCellEditable(int r, int c) {
            return false;
        }
    };

    private final JTable tblGedung = new JTable(modelGedung);
    private final JTable tblJadwal = new JTable(modelJadwal);
    private final JTable tblOverview = new JTable(modelJadwal);
    private final JTextArea txtDetailGedung = new JTextArea(8, 30);

    private final JComboBox<Gedung> cbGedung = new JComboBox<>();
    private final JTextField txtMulai = new JTextField("2026-12-25 08:00", 16);
    private final JTextField txtSelesai = new JTextField("2026-12-25 12:00", 16);
    private final JSpinner spnPeserta = new JSpinner(new SpinnerNumberModel(50, 1, 5000, 5));
    private final JTextField txtKeperluan = new JTextField(25);
    private List<Gedung> daftarGedung = new ArrayList<>();
    private int detailRequestSeq = 0;

    private record DetailGedungData(List<Fasilitas> fasilitas, List<Reservasi> jadwal) {}

    public DashboardMahasiswa() {
        if (!SessionManager.hasRole("MAHASISWA")) {
            throw new IllegalStateException("Akses hanya untuk Mahasiswa.");
        }

        User user = SessionManager.getCurrentUser();

        setTitle("SIGMA - Dashboard Mahasiswa");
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
        contentCards.add(buildReservasiPage(), "RESERVASI");
        contentCards.add(buildJadwalPage(), "JADWAL");

        mainArea.add(contentCards, BorderLayout.CENTER);
        root.add(mainArea, BorderLayout.CENTER);
        setContentPane(root);

        loadGedungAsync();
    }
    //Tamban untuk bagian service
    private long currentUserId() {
        return SessionManager.getCurrentUser().getUserId();
    }

    private List<Reservasi> fetchReservasiSaya() throws Exception {
        return reservationService.getByUser(currentUserId());
    }

    private void submitReservasi(Gedung gedung, String keperluan, int peserta,
            LocalDateTime mulai, LocalDateTime selesai) throws Exception {
        Reservasi baru = new Reservasi(currentUserId(), gedung.getIdGedung(),
                keperluan, peserta, mulai, selesai);
        reservationService.ajukan(baru);
    }

    private void cancelReservasi(long reservationId, String alasan) throws Exception {
        reservationService.batalkan(reservationId, currentUserId(), alasan);
    }

    private Object[] toRow(Reservasi r) {
        return new Object[] {
                r.getReservationId(),
                namaGedung(r.getBuildingId()),
                r.getStartTime().format(DT_FORMAT),
                r.getEndTime().format(DT_FORMAT),
                r.getPurpose(),
                r.getStatus().name()
        };
    }

    private String namaGedung(long buildingId) {
        for (Gedung g : daftarGedung) {
            if (g.getIdGedung() == buildingId)
                return g.getNamaGedung();
        }
        return "Gedung #" + buildingId;
    }

    private String pesanError(Exception ex) {
        Throwable t = (ex instanceof ExecutionException && ex.getCause() != null) ? ex.getCause() : ex;
        return t.getMessage() == null ? t.toString() : t.getMessage();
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
        JLabel lblRole = new JLabel("Mahasiswa");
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
        sidebar.add(createNavButton("Daftar & Detail Gedung", "GEDUNG"));
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(createNavButton("Ajukan Reservasi", "RESERVASI"));
        sidebar.add(Box.createVerticalStrut(8));
        sidebar.add(createNavButton("Jadwal & Reservasi Saya", "JADWAL"));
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
            if ("GEDUNG".equals(cardName) || "OVERVIEW".equals(cardName) || "RESERVASI".equals(cardName)) {
                loadGedungAsync();
            } else if ("JADWAL".equals(cardName)) {
                loadJadwalAsync();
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
        btnSync.addActionListener(e -> loadGedungAsync());

        topBar.add(lblPageTitle, BorderLayout.WEST);
        topBar.add(btnSync, BorderLayout.EAST);
        return topBar;
    }

    private JPanel buildOverviewPage() {
        JPanel page = new JPanel(new BorderLayout(0, 20));
        page.setOpaque(false);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 3, 16, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(createKpiCard("Gedung Tersedia", kpiGedungAktif, PRIMARY));
        kpiGrid.add(createKpiCard("Pengajuan Pending", kpiPending, WARNING));
        kpiGrid.add(createKpiCard("Reservasi Disetujui", kpiApproved, SUCCESS));

        RoundedPanel tableCard = new RoundedPanel(24, Color.WHITE);
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.setBorder(new EmptyBorder(20, 22, 20, 22));

        JLabel title = new JLabel("Riwayat Reservasi Saya");
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        title.setForeground(TEXT_DARK);

        styleTable(tblOverview, 5);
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
        JPanel page = new JPanel(new BorderLayout(0, 16));
        page.setOpaque(false);

        RoundedPanel tableCard = new RoundedPanel(24, Color.WHITE);
        tableCard.setLayout(new BorderLayout(0, 14));
        tableCard.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);

        JLabel heading = new JLabel("Daftar Gedung Tersedia");
        heading.setFont(new Font("SansSerif", Font.BOLD, 16));
        heading.setForeground(TEXT_DARK);

        JTextField txtSearch = createInputField("");
        txtSearch.setColumns(18);
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchPanel.setOpaque(false);
        searchPanel.add(new JLabel("Cari:"));
        searchPanel.add(txtSearch);

        header.add(heading, BorderLayout.WEST);
        header.add(searchPanel, BorderLayout.EAST);

        tblGedung.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        styleTable(tblGedung, 4);
        attachSearch(txtSearch, tblGedung);
        tblGedung.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting())
                tampilkanDetailGedung();
        });

        JScrollPane scroll = new JScrollPane(tblGedung);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));

        tableCard.add(header, BorderLayout.NORTH);
        tableCard.add(scroll, BorderLayout.CENTER);

        RoundedPanel detailCard = new RoundedPanel(24, Color.WHITE);
        detailCard.setLayout(new BorderLayout(12, 10));
        detailCard.setBorder(new EmptyBorder(18, 22, 18, 22));

        JLabel detailTitle = new JLabel("Detail Gedung Terpilih");
        detailTitle.setFont(new Font("SansSerif", Font.BOLD, 15));
        detailTitle.setForeground(TEXT_DARK);

        txtDetailGedung.setEditable(false);
        txtDetailGedung.setLineWrap(true);
        txtDetailGedung.setWrapStyleWord(true);
        txtDetailGedung.setFont(new Font("SansSerif", Font.PLAIN, 13));
        txtDetailGedung.setBackground(BG_PAGE);
        txtDetailGedung.setBorder(new EmptyBorder(10, 12, 10, 12));
        txtDetailGedung.setText("Pilih salah satu baris gedung pada tabel untuk melihat detailnya.");

        JScrollPane detailScroll = new JScrollPane(txtDetailGedung);
        detailScroll.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));

        PillButton btnPilih = new PillButton("Ajukan Reservasi Gedung Ini", SUCCESS, new Color(21, 128, 61));
        btnPilih.addActionListener(e -> {
            int viewRow = tblGedung.getSelectedRow();
            if (viewRow < 0) {
                JOptionPane.showMessageDialog(this, "Pilih gedung terlebih dahulu.");
                return;
            }
            Gedung selected = daftarGedung.get(tblGedung.convertRowIndexToModel(viewRow));
            cbGedung.setSelectedItem(selected);
            lblPageTitle.setText("Ajukan Reservasi");
            cardLayout.show(contentCards, "RESERVASI");
        });

        JPanel detailFooter = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        detailFooter.setOpaque(false);
        detailFooter.add(btnPilih);

        detailCard.add(detailTitle, BorderLayout.NORTH);
        detailCard.add(detailScroll, BorderLayout.CENTER);
        detailCard.add(detailFooter, BorderLayout.SOUTH);

        page.add(tableCard, BorderLayout.CENTER);
        page.add(detailCard, BorderLayout.SOUTH);
        return page;
    }

    private JPanel buildReservasiPage() {
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);

        RoundedPanel card = new RoundedPanel(24, Color.WHITE);
        card.setLayout(new BorderLayout(0, 18));
        card.setBorder(new EmptyBorder(24, 28, 24, 28));

        JLabel heading = new JLabel("Form Pengajuan Reservasi Gedung");
        heading.setFont(new Font("SansSerif", Font.BOLD, 17));
        heading.setForeground(TEXT_DARK);

        cbGedung.setFont(new Font("SansSerif", Font.PLAIN, 13));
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

        styleInput(txtMulai);
        styleInput(txtSelesai);
        styleInput(txtKeperluan);
        spnPeserta.setFont(new Font("SansSerif", Font.PLAIN, 13));

        JPanel form = new JPanel(new GridLayout(5, 2, 14, 14));
        form.setOpaque(false);
        form.add(createFormLabel("Pilih Gedung"));
        form.add(cbGedung);
        form.add(createFormLabel("Waktu Mulai (YYYY-MM-DD HH:mm)"));
        form.add(txtMulai);
        form.add(createFormLabel("Waktu Selesai (YYYY-MM-DD HH:mm)"));
        form.add(txtSelesai);
        form.add(createFormLabel("Jumlah Peserta"));
        form.add(spnPeserta);
        form.add(createFormLabel("Keperluan Kegiatan"));
        form.add(txtKeperluan);

        PillButton btnAjukan = new PillButton("Kirim Pengajuan Reservasi", PRIMARY, PRIMARY_HOVER);
        btnAjukan.addActionListener(e -> ajukanReservasiAsync());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        footer.add(btnAjukan);

        card.add(heading, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        wrapper.add(card, BorderLayout.NORTH);
        return wrapper;
    }

    private JPanel buildJadwalPage() {
        RoundedPanel card = new RoundedPanel(24, Color.WHITE);
        card.setLayout(new BorderLayout(0, 14));
        card.setBorder(new EmptyBorder(20, 22, 20, 22));

        JPanel header = new JPanel(new BorderLayout(10, 0));
        header.setOpaque(false);

        JLabel heading = new JLabel("Jadwal & Daftar Reservasi Saya");
        heading.setFont(new Font("SansSerif", Font.BOLD, 16));
        heading.setForeground(TEXT_DARK);

        JTextField txtSearch = createInputField("");
        txtSearch.setColumns(18);
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchPanel.setOpaque(false);
        searchPanel.add(new JLabel("Cari:"));
        searchPanel.add(txtSearch);

        header.add(heading, BorderLayout.WEST);
        header.add(searchPanel, BorderLayout.EAST);

        styleTable(tblJadwal, 5);
        tblJadwal.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        attachSearch(txtSearch, tblJadwal);

        JScrollPane scroll = new JScrollPane(tblJadwal);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_GRAY));

        PillButton btnRiwayat = new PillButton("Lihat Riwayat", PRIMARY, PRIMARY_HOVER);
        PillButton btnBatal = new PillButton("Batalkan Reservasi", DANGER, new Color(185, 28, 28));
        btnRiwayat.addActionListener(e -> lihatRiwayatAsync());
        btnBatal.addActionListener(e -> batalkanReservasiAsync());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(btnRiwayat);
        actions.add(btnBatal);

        card.add(header, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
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
                    Gedung prevSelected = (Gedung) cbGedung.getSelectedItem();
                    long prevId = prevSelected == null ? -1 : prevSelected.getIdGedung();

                    daftarGedung = get();
                    modelGedung.setRowCount(0);
                    cbGedung.removeAllItems();
                    for (Gedung g : daftarGedung) {
                        modelGedung.addRow(new Object[] {
                                g.getIdGedung(),
                                g.getBuildingCode(),
                                g.getNamaGedung(),
                                g.getLocation() == null ? "-" : g.getLocation(),
                                g.isActive() ? "Aktif" : "Nonaktif"
                        });
                        cbGedung.addItem(g);
                        if (g.getIdGedung() == prevId) {
                            cbGedung.setSelectedItem(g);
                        }
                    }
                    kpiGedungAktif.setText(String.valueOf(daftarGedung.size()));
                    loadJadwalAsync();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardMahasiswa.this,
                            "Gagal memuat gedung: " + pesanError(ex), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void loadJadwalAsync() {
        new SwingWorker<List<Reservasi>, Void>() {
            @Override
            protected List<Reservasi> doInBackground() throws Exception {
                return fetchReservasiSaya();
            }

            @Override
            protected void done() {
                try {
                    List<Reservasi> data = get();
                    modelJadwal.setRowCount(0);
                    for (Reservasi r : data) {
                        modelJadwal.addRow(toRow(r));
                    }
                    updateReservasiKpi();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardMahasiswa.this,
                            "Gagal memuat reservasi: " + pesanError(ex), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void tampilkanDetailGedung() {
        final int requestId = ++detailRequestSeq;
        int viewRow = tblGedung.getSelectedRow();
        if (viewRow < 0) {
            txtDetailGedung.setText("Pilih salah satu baris gedung pada tabel untuk melihat detailnya.");
            return;
        }
        int row = tblGedung.convertRowIndexToModel(viewRow);
        if (row < 0 || row >= daftarGedung.size())
            return;
        Gedung g = daftarGedung.get(row);
        String dasar = "Kode      : " + g.getBuildingCode() + "\n"
                + "Nama      : " + g.getNamaGedung() + "\n"
                + "Lokasi    : " + (g.getLocation() == null ? "-" : g.getLocation()) + "\n"
                + "Deskripsi : " + (g.getDescription() == null ? "-" : g.getDescription()) + "\n";
        txtDetailGedung.setText(dasar
                + "Fasilitas : memuat...\n"
                + "Jadwal Terpesan: memuat...");

        new SwingWorker<DetailGedungData, Void>() {
            @Override
            protected DetailGedungData doInBackground() throws Exception {
                List<Fasilitas> fasilitas = gedungService.getFasilitasByGedung(g.getIdGedung());
                List<Reservasi> jadwal = reservationService.getJadwalGedung(g.getIdGedung());
                return new DetailGedungData(fasilitas, jadwal);
            }

            @Override
            protected void done() {
                if (requestId != detailRequestSeq) {
                    return;
                }
                try {
                    DetailGedungData data = get();
                    StringBuilder sb = new StringBuilder();
                    sb.append(dasar).append("Fasilitas :");
                    if (data.fasilitas().isEmpty()) {
                        sb.append(" Belum ada data fasilitas.");
                    } else {
                        for (Fasilitas f : data.fasilitas()) {
                            sb.append("\n  - ")
                                    .append(f.getFacilityName())
                                    .append(" (").append(f.getQuantity()).append(" unit)");
                            if (f.getDescription() != null && !f.getDescription().isBlank()) {
                                sb.append(" - ").append(f.getDescription());
                            }
                        }
                    }
                    sb.append("\nJadwal Terpesan (PENDING/APPROVED):");
                    if (data.jadwal().isEmpty()) {
                        sb.append(" Belum ada jadwal terpesan.");
                    } else {
                        for (Reservasi r : data.jadwal()) {
                            sb.append("\n  - ")
                                    .append(r.getStartTime().format(DT_FORMAT))
                                    .append(" s/d ")
                                    .append(r.getEndTime().format(DT_FORMAT))
                                    .append(" [").append(r.getStatus().name()).append("] ")
                                    .append(r.getPurpose());
                        }
                    }
                    txtDetailGedung.setText(sb.toString());
                    txtDetailGedung.setCaretPosition(0);
                } catch (Exception ex) {
                    txtDetailGedung.setText(dasar + "\nGagal memuat fasilitas & jadwal: " + pesanError(ex));
                    txtDetailGedung.setCaretPosition(0);
                }
            }
        }.execute();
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
            protected Void doInBackground() throws Exception {
                submitReservasi(gedung, keperluan, peserta, mulai, selesai);
                return null;
            }

            //Mengatasi jadwal yang bentrok
            @Override
            protected void done() {
                try {
                    get();
                    txtKeperluan.setText("");
                    loadJadwalAsync();
                    JOptionPane.showMessageDialog(DashboardMahasiswa.this,
                            "Pengajuan reservasi berhasil dikirim.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardMahasiswa.this,
                            pesanError(ex), "Pengajuan Ditolak", JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
    }

    private void batalkanReservasiAsync() {
        int viewRow = tblJadwal.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Pilih pengajuan yang ingin dibatalkan.");
            return;
        }
        int row = tblJadwal.convertRowIndexToModel(viewRow);
        String status = String.valueOf(modelJadwal.getValueAt(row, 5));
        if (!"PENDING".equals(status) && !"APPROVED".equals(status)) {
            JOptionPane.showMessageDialog(this, "Hanya reservasi berstatus PENDING atau APPROVED yang dapat dibatalkan.");
            return;
        }
        long id = ((Number) modelJadwal.getValueAt(row, 0)).longValue();

        String input = JOptionPane.showInputDialog(this,
                "Alasan pembatalan:", "Batalkan Reservasi", JOptionPane.QUESTION_MESSAGE);
        if (input == null)
            return;
        if (input.isBlank()) {
            JOptionPane.showMessageDialog(this, "Alasan pembatalan wajib diisi.");
            return;
        }
        final String alasan = input.trim();

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                cancelReservasi(id, alasan);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    loadJadwalAsync();
                    JOptionPane.showMessageDialog(DashboardMahasiswa.this, "Reservasi berhasil dibatalkan.");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardMahasiswa.this,
                            pesanError(ex), "Gagal Membatalkan", JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
    }

    private void lihatRiwayatAsync() {
        int viewRow = tblJadwal.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Pilih reservasi terlebih dahulu untuk melihat riwayat.");
            return;
        }
        int row = tblJadwal.convertRowIndexToModel(viewRow);
        long id = ((Number) modelJadwal.getValueAt(row, 0)).longValue();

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
                                    .append(dari).append(" -> ").append(h.getNewStatus().name()).append("\n");
                            if (h.getNotes() != null && !h.getNotes().isBlank()) {
                                sb.append("   Catatan: ").append(h.getNotes()).append("\n");
                            }
                        }
                    }
                    JTextArea area = new JTextArea(sb.toString(), 10, 44);
                    area.setEditable(false);
                    area.setLineWrap(true);
                    area.setWrapStyleWord(true);
                    JOptionPane.showMessageDialog(DashboardMahasiswa.this, new JScrollPane(area),
                            "Riwayat Status Reservasi #" + id, JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(DashboardMahasiswa.this,
                            "Gagal memuat riwayat: " + pesanError(ex), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void updateReservasiKpi() {
        int pending = 0, approved = 0;
        for (int i = 0; i < modelJadwal.getRowCount(); i++) {
            String status = String.valueOf(modelJadwal.getValueAt(i, 5));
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

    private JLabel createFormLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("SansSerif", Font.BOLD, 13));
        lbl.setForeground(TEXT_DARK);
        return lbl;
    }

    private JTextField createInputField(String initial) {
        JTextField tf = new JTextField(initial);
        styleInput(tf);
        return tf;
    }

    private void styleInput(JTextField tf) {
        tf.setFont(new Font("SansSerif", Font.PLAIN, 13));
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_GRAY, 1),
                new EmptyBorder(6, 10, 6, 10)));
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
                    case "Nonaktif", "CANCELLED", "REJECTED" -> {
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
