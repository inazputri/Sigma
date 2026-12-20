package sigma.service;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;

import sigma.dao.ReservasiDAO;
import sigma.dao.ReservationHistoryDAO;
import sigma.model.Reservasi;
import sigma.model.Reservasi.Status;
import sigma.model.ReservationStatusHistory;
import sigma.util.ReservationException;
import sigma.util.TransactionRunner;

public class ReservationService {
    public static final int MAX_DURASI_HARI = 30;

    private final ReservasiDAO reservasiDAO;
    private final ReservationHistoryDAO historyDAO;

    public ReservationService() {
        this(new ReservasiDAO(), new ReservationHistoryDAO());
    }

    public ReservationService(ReservasiDAO reservasiDAO, ReservationHistoryDAO historyDAO) {
        this.reservasiDAO = reservasiDAO;
        this.historyDAO = historyDAO;
    }

    public boolean ajukan(Reservasi r) {
        if (r == null) {
            throw new ReservationException("Data reservasi tidak boleh kosong.");
        }
        if (r.getUserId() <= 0) {
            throw new ReservationException("Pengguna pengaju tidak valid.");
        }
        if (r.getBuildingId() <= 0) {
            throw new ReservationException("Gedung belum dipilih.");
        }
        if (r.getPurpose() == null || r.getPurpose().isBlank()) {
            throw new ReservationException("Tujuan penggunaan gedung wajib diisi.");
        }
        if (r.getParticipantCount() <= 0) {
            throw new ReservationException("Jumlah peserta harus lebih dari 0.");
        }
        cekRentang(r.getStartTime(), r.getEndTime());

        r.setPurpose(r.getPurpose().trim());
        r.setStatus(Status.PENDING);

        return TransactionRunner.run(conn -> {
            // 1) kunci gedung supaya pengajuan/persetujuan lain menunggu
            reservasiDAO.lockBuilding(conn, r.getBuildingId());

            if (!reservasiDAO.isBuildingActive(conn, r.getBuildingId())) {
                throw new ReservationException("Gedung tidak ditemukan atau sedang tidak aktif.");
            }

            // 2) tolak lebih awal jika sudah ada reservasi APPROVED yang beririsan
            if (reservasiDAO.hasConflict(conn, r.getBuildingId(), r.getStartTime(), r.getEndTime())) {
                throw new ReservationException(
                        "Gedung sudah dipesan pada rentang waktu tersebut. Silakan pilih waktu lain.");
            }

            // 3) simpan + catat riwayat (satu transaksi)
            if (!reservasiDAO.tambah(conn, r)) {
                throw new ReservationException("Pengajuan reservasi gagal disimpan.");
            }
            historyDAO.tambah(conn, new ReservationStatusHistory(
                    r.getReservationId(), r.getUserId(), null, Status.PENDING,
                    "Pengajuan reservasi dibuat"));
            return true;
        });
    }

    public boolean batalkan(long id, long userId, String alasan) {
        if (alasan == null || alasan.isBlank()) {
            throw new ReservationException("Alasan pembatalan wajib diisi.");
        }
        final String alasanBersih = alasan.trim();

        return TransactionRunner.run(conn -> {
            Reservasi r = reservasiDAO.findByIdForUpdate(conn, id);
            if (r == null) {
                throw new ReservationException("Reservasi tidak ditemukan.");
            }
            if (r.getUserId() != userId) {
                throw new ReservationException("Anda tidak berhak membatalkan reservasi ini.");
            }
            if (!r.isPending() && !r.isApproved()) {
                throw new ReservationException(
                        "Reservasi berstatus " + r.getStatus() + " tidak dapat dibatalkan.");
            }
            if (r.isApproved() && !r.getStartTime().isAfter(LocalDateTime.now())) {
                throw new ReservationException(
                        "Reservasi yang sudah disetujui dan sudah dimulai tidak dapat dibatalkan.");
            }

            Status lama = r.getStatus();
            boolean ok = reservasiDAO.updateStatus(conn, id, lama, Status.CANCELLED,
                    null, alasanBersih, null);
            if (!ok) {
                throw new ReservationException(
                        "Status reservasi baru saja berubah. Muat ulang data lalu coba lagi.");
            }
            historyDAO.tambah(conn, new ReservationStatusHistory(
                    id, userId, lama, Status.CANCELLED, alasanBersih));
            return true;
        });
    }

    public boolean validasiRentang(LocalDateTime mulai, LocalDateTime selesai) {
        try {
            cekRentang(mulai, selesai);
            return true;
        } catch (ReservationException e) {
            return false;
        }
    }

    private void cekRentang(LocalDateTime mulai, LocalDateTime selesai) {
        if (mulai == null || selesai == null) {
            throw new ReservationException("Waktu mulai dan waktu selesai wajib diisi.");
        }
        if (!mulai.isBefore(selesai)) {
            throw new ReservationException("Waktu selesai harus setelah waktu mulai.");
        }
        if (mulai.isBefore(LocalDateTime.now())) {
            throw new ReservationException("Waktu mulai tidak boleh di masa lalu.");
        }
        if (selesai.isAfter(mulai.plusDays(MAX_DURASI_HARI))) {
            throw new ReservationException(
                    "Durasi reservasi maksimal " + MAX_DURASI_HARI + " hari.");
        }
    }

    public List<Reservasi> getByUser(long userId) {
        try {
            return reservasiDAO.getByUser(userId);
        } catch (SQLException e) {
            throw new ReservationException("Gagal mengambil data reservasi: " + e.getMessage(), e);
        }
    }

    public List<Reservasi> getJadwalGedung(long buildingId) {
        try {
            return reservasiDAO.getJadwalByBuilding(buildingId);
        } catch (SQLException e) {
            throw new ReservationException("Gagal mengambil jadwal gedung: " + e.getMessage(), e);
        }
    }

    public List<ReservationStatusHistory> getRiwayat(long id) {
        try {
            return historyDAO.getByReservationId(id);
        } catch (SQLException e) {
            throw new ReservationException("Gagal mengambil riwayat reservasi: " + e.getMessage(), e);
        }
    }
}
