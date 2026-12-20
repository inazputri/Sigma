package sigma.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import sigma.config.DatabaseConnection;
import sigma.interfaces.KelolaData;
import sigma.model.Reservasi;
import sigma.model.Reservasi.Status;

public class ReservasiDAO implements KelolaData<Reservasi> {

    private static final String SELECT_BASE = """
            SELECT reservation_id,
                user_id,
                building_id,
                verified_by,
                purpose,
                participant_count,
                start_time,
                end_time,
                status,
                cancellation_reason,
                rejection_reason,
                verified_at,
                created_at,
                updated_at
            FROM reservations
            """;

    private static final String INSERT = """
            INSERT INTO reservations
                (user_id, building_id, purpose, participant_count, start_time, end_time, status)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE = """
            UPDATE reservations
            SET purpose = ?,
                participant_count = ?,
                start_time = ?,
                end_time = ?
            WHERE reservation_id = ?
            AND status = 'PENDING'
            """;

    private static final String DELETE = "DELETE FROM reservations WHERE reservation_id = ?";

    private static final String UPDATE_STATUS = """
            UPDATE reservations
            SET status = ?,
                verified_by = COALESCE(?, verified_by),
                verified_at = COALESCE(?, verified_at),
                cancellation_reason = COALESCE(?, cancellation_reason),
                rejection_reason = COALESCE(?, rejection_reason)
            WHERE reservation_id = ?
            AND status = ?
            """;

    private static final String LOCK_BUILDING =
            "SELECT building_id FROM buildings WHERE building_id = ? FOR UPDATE";

    private static final String BUILDING_ACTIVE =
            "SELECT is_active FROM buildings WHERE building_id = ?";

    private static final String CONFLICT = """
            SELECT 1
            FROM reservations
            WHERE building_id = ?
            AND status = ?
            AND start_time < ?
            AND end_time > ?
            LIMIT 1
            FOR UPDATE
            """;

    @Override
    public boolean tambah(Reservasi data) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return tambah(conn, data);
        }
    }

    public boolean tambah(Connection conn, Reservasi data) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, data.getUserId());
            ps.setLong(2, data.getBuildingId());
            ps.setString(3, data.getPurpose());
            ps.setInt(4, data.getParticipantCount());
            ps.setTimestamp(5, Timestamp.valueOf(data.getStartTime()));
            ps.setTimestamp(6, Timestamp.valueOf(data.getEndTime()));
            ps.setString(7, data.getStatus().name());

            if (ps.executeUpdate() == 0) {
                return false;
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    data.setReservationId(keys.getLong(1));
                }
            }
            return true;
        }
    }

    @Override
    public boolean ubah(Reservasi data) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(UPDATE)) {
            ps.setString(1, data.getPurpose());
            ps.setInt(2, data.getParticipantCount());
            ps.setTimestamp(3, Timestamp.valueOf(data.getStartTime()));
            ps.setTimestamp(4, Timestamp.valueOf(data.getEndTime()));
            ps.setLong(5, data.getReservationId());
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public boolean hapus(long id) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(DELETE)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    @Override
    public List<Reservasi> getAll() throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " ORDER BY created_at DESC, reservation_id DESC");
            ResultSet rs = ps.executeQuery()) {
            return mapList(rs);
        }
    }

    @Override
    public Reservasi getById(long id) throws SQLException {
        return findById(id);
    }

    public Reservasi findById(long id) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return findById(conn, id);
        }
    }

    public Reservasi findById(Connection conn, long id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " WHERE reservation_id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public Reservasi findByIdForUpdate(Connection conn, long id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT_BASE + " WHERE reservation_id = ? FOR UPDATE")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    public List<Reservasi> getByUser(long userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                    SELECT_BASE + " WHERE user_id = ? ORDER BY start_time DESC, reservation_id DESC")) {
            ps.setLong(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return mapList(rs);
            }
        }
    }

    public List<Reservasi> getByStatus(Status status) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                    SELECT_BASE + " WHERE status = ? ORDER BY created_at ASC, reservation_id ASC")) {
            ps.setString(1, status.name());
            try (ResultSet rs = ps.executeQuery()) {
                return mapList(rs);
            }
        }
    }

    public List<Reservasi> getJadwalByBuilding(long buildingId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(
                    SELECT_BASE + " WHERE building_id = ? AND status IN (?, ?) ORDER BY start_time ASC")) {
            ps.setLong(1, buildingId);
            ps.setString(2, Status.PENDING.name());
            ps.setString(3, Status.APPROVED.name());
            try (ResultSet rs = ps.executeQuery()) {
                return mapList(rs);
            }
        }
    }

    public boolean updateStatus(Connection conn, long id, Status expectedOld, Status newStatus,
                                Long verifiedBy, String cancellationReason, String rejectionReason)
            throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(UPDATE_STATUS)) {
            ps.setString(1, newStatus.name());

            if (verifiedBy == null) {
                ps.setNull(2, Types.BIGINT);
                ps.setNull(3, Types.TIMESTAMP);
            } else {
                ps.setLong(2, verifiedBy);
                ps.setTimestamp(3, Timestamp.valueOf(LocalDateTime.now()));
            }

            if (cancellationReason == null) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, cancellationReason);
            }

            if (rejectionReason == null) {
                ps.setNull(5, Types.VARCHAR);
            } else {
                ps.setString(5, rejectionReason);
            }

            ps.setLong(6, id);
            ps.setString(7, expectedOld.name());
            return ps.executeUpdate() > 0;
        }
    }

    public void lockBuilding(Connection conn, long buildingId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(LOCK_BUILDING)) {
            ps.setLong(1, buildingId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
            }
        }
    }

    public boolean isBuildingActive(Connection conn, long buildingId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(BUILDING_ACTIVE)) {
            ps.setLong(1, buildingId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getBoolean("is_active");
            }
        }
    }

    public boolean hasConflict(Connection conn, long buildingId,
                            LocalDateTime mulai, LocalDateTime selesai) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(CONFLICT)) {
            ps.setLong(1, buildingId);
            ps.setString(2, Status.APPROVED.name());
            ps.setTimestamp(3, Timestamp.valueOf(selesai));
            ps.setTimestamp(4, Timestamp.valueOf(mulai));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private List<Reservasi> mapList(ResultSet rs) throws SQLException {
        List<Reservasi> hasil = new ArrayList<>();
        while (rs.next()) {
            hasil.add(mapRow(rs));
        }
        return hasil;
    }

    private Reservasi mapRow(ResultSet rs) throws SQLException {
        Reservasi r = new Reservasi();
        r.setReservationId(rs.getLong("reservation_id"));
        r.setUserId(rs.getLong("user_id"));
        r.setBuildingId(rs.getLong("building_id"));

        long verifiedBy = rs.getLong("verified_by");
        r.setVerifiedBy(rs.wasNull() ? null : verifiedBy);

        r.setPurpose(rs.getString("purpose"));
        r.setParticipantCount(rs.getInt("participant_count"));
        r.setStartTime(toLocalDateTime(rs.getTimestamp("start_time")));
        r.setEndTime(toLocalDateTime(rs.getTimestamp("end_time")));
        r.setStatus(Status.valueOf(rs.getString("status")));
        r.setCancellationReason(rs.getString("cancellation_reason"));
        r.setRejectionReason(rs.getString("rejection_reason"));
        r.setVerifiedAt(toLocalDateTime(rs.getTimestamp("verified_at")));
        r.setCreatedAt(toLocalDateTime(rs.getTimestamp("created_at")));
        r.setUpdatedAt(toLocalDateTime(rs.getTimestamp("updated_at")));
        return r;
    }

    private static LocalDateTime toLocalDateTime(Timestamp t) {
        return t == null ? null : t.toLocalDateTime();
    }
}
