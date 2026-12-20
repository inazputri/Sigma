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

public class ApprovalService {

    private final ReservasiDAO reservasiDAO;
    private final ReservationHistoryDAO historyDAO;

    public ApprovalService() {
        this(new ReservasiDAO(), new ReservationHistoryDAO());
    }

    public ApprovalService(ReservasiDAO reservasiDAO, ReservationHistoryDAO historyDAO) {
        this.reservasiDAO = reservasiDAO;
        this.historyDAO = historyDAO;
    }

    public boolean setujui(long id, long adminId, String catatan) {
        final String catatanBersih = (catatan == null || catatan.isBlank()) ? null : catatan.trim();

        return TransactionRunner.run(conn -> {
            Reservasi awal = reservasiDAO.findById(conn, id);
            if (awal == null) {
                throw new ReservationException("Reservasi tidak ditemukan.");
            }
            reservasiDAO.lockBuilding(conn, awal.getBuildingId());

            Reservasi r = reservasiDAO.findByIdForUpdate(conn, id);
            if (r == null) {
                throw new ReservationException("Reservasi tidak ditemukan.");
            }
            if (!r.isPending()) {
                throw new ReservationException(
                        "Hanya reservasi berstatus PENDING yang dapat disetujui (status saat ini: "
                                + r.getStatus() + ").");
            }
            if (r.getEndTime().isBefore(LocalDateTime.now())) {
                throw new ReservationException("Rentang waktu reservasi sudah lewat, tidak dapat disetujui.");
            }
            if (!reservasiDAO.isBuildingActive(conn, r.getBuildingId())) {
                throw new ReservationException("Gedung sedang tidak aktif.");
            }
            if (reservasiDAO.hasConflict(conn, r.getBuildingId(), r.getStartTime(), r.getEndTime())) {
                throw new ReservationException(
                        "Tidak dapat disetujui: bentrok dengan reservasi lain yang sudah disetujui.");
            }

            boolean ok = reservasiDAO.updateStatus(conn, id, Status.PENDING, Status.APPROVED,
                    adminId, null, null);
            if (!ok) {
                throw new ReservationException(
                        "Status reservasi baru saja berubah. Muat ulang data lalu coba lagi.");
            }
            historyDAO.tambah(conn, new ReservationStatusHistory(
                    id, adminId, Status.PENDING, Status.APPROVED,
                    catatanBersih != null ? catatanBersih : "Reservasi disetujui"));
            return true;
        });
    }

    public boolean tolak(long id, long adminId, String alasan) {
        if (alasan == null || alasan.isBlank()) {
            throw new ReservationException("Alasan penolakan wajib diisi.");
        }
        final String alasanBersih = alasan.trim();

        return TransactionRunner.run(conn -> {
            Reservasi r = reservasiDAO.findByIdForUpdate(conn, id);
            if (r == null) {
                throw new ReservationException("Reservasi tidak ditemukan.");
            }
            if (!r.isPending()) {
                throw new ReservationException(
                        "Hanya reservasi berstatus PENDING yang dapat ditolak (status saat ini: "
                                + r.getStatus() + ").");
            }

            boolean ok = reservasiDAO.updateStatus(conn, id, Status.PENDING, Status.REJECTED,
                    adminId, null, alasanBersih);
            if (!ok) {
                throw new ReservationException(
                        "Status reservasi baru saja berubah. Muat ulang data lalu coba lagi.");
            }
            historyDAO.tambah(conn, new ReservationStatusHistory(
                    id, adminId, Status.PENDING, Status.REJECTED, alasanBersih));
            return true;
        });
    }

    public List<Reservasi> getPending() {
        try {
            return reservasiDAO.getByStatus(Status.PENDING);
        } catch (SQLException e) {
            throw new ReservationException("Gagal mengambil daftar pengajuan: " + e.getMessage(), e);
        }
    }
}
