package sigma.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

import sigma.config.DatabaseConnection;
import sigma.model.Reservasi.Status;
import sigma.model.ReservationStatusHistory;

public class ReservationHistoryDAO {

    private static final String INSERT = """
            INSERT INTO reservation_status_history
                (reservation_id, changed_by, old_status, new_status, notes)
            VALUES (?, ?, ?, ?, ?)
            """;

    private static final String FIND_BY_RESERVATION = """
            SELECT history_id,
                reservation_id,
                changed_by,
                old_status,
                new_status,
                notes,
                changed_at
            FROM reservation_status_history
            WHERE reservation_id = ?
            ORDER BY changed_at ASC, history_id ASC
            """;

    public boolean tambah(ReservationStatusHistory h) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return tambah(conn, h);
        }
    }

    public boolean tambah(Connection conn, ReservationStatusHistory h) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(INSERT, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, h.getReservationId());
            ps.setLong(2, h.getChangedBy());
            if (h.getOldStatus() == null) {
                ps.setNull(3, Types.VARCHAR);
            } else {
                ps.setString(3, h.getOldStatus().name());
            }
            ps.setString(4, h.getNewStatus().name());
            ps.setString(5, h.getNotes());

            if (ps.executeUpdate() == 0) {
                return false;
            }
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    h.setHistoryId(keys.getLong(1));
                }
            }
            return true;
        }
    }

    public List<ReservationStatusHistory> getByReservationId(long id) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
            PreparedStatement ps = conn.prepareStatement(FIND_BY_RESERVATION)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                List<ReservationStatusHistory> hasil = new ArrayList<>();
                while (rs.next()) {
                    hasil.add(mapRow(rs));
                }
                return hasil;
            }
        }
    }

    private ReservationStatusHistory mapRow(ResultSet rs) throws SQLException {
        ReservationStatusHistory h = new ReservationStatusHistory();
        h.setHistoryId(rs.getLong("history_id"));
        h.setReservationId(rs.getLong("reservation_id"));
        h.setChangedBy(rs.getLong("changed_by"));

        String lama = rs.getString("old_status");
        h.setOldStatus(lama == null ? null : Status.valueOf(lama));
        h.setNewStatus(Status.valueOf(rs.getString("new_status")));

        h.setNotes(rs.getString("notes"));
        Timestamp t = rs.getTimestamp("changed_at");
        h.setChangedAt(t == null ? null : t.toLocalDateTime());
        return h;
    }
}
