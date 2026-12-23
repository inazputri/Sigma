
package sigma.dao;

import sigma.config.DatabaseConnection;
import sigma.model.Fasilitas;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class GedungFasilitasDAO {

    // Menghubungkan fasilitas dengan gedung
    public boolean hubungkan(
            long buildingId,
            long facilityId) throws SQLException {

        String sql = """
            INSERT INTO building_facilities
            (building_id, facility_id)
            VALUES (?, ?)
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, buildingId);
            ps.setLong(2, facilityId);

            return ps.executeUpdate() > 0;
        }
    }

    // Menampilkan fasilitas berdasarkan gedung
    public List<Fasilitas> tampilByGedung(long buildingId)
            throws SQLException {

        List<Fasilitas> daftar = new ArrayList<>();

        String sql = """
            SELECT f.facility_id, f.facility_name, f.description, bf.quantity
            FROM facilities f
            JOIN building_facilities bf
                ON f.facility_id = bf.facility_id
            WHERE bf.building_id = ?
            ORDER BY f.facility_id
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, buildingId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {
                    daftar.add(new Fasilitas(
                        rs.getLong("facility_id"),
                        rs.getString("facility_name"),
                        rs.getString("description"),
                        rs.getInt("quantity")
                    ));
                }
            }
        }

        return daftar;
    }

    // Menghapus hubungan fasilitas dengan gedung
    public boolean hapusHubungan(
            long buildingId,
            long facilityId) throws SQLException {

        String sql = """
            DELETE FROM building_facilities
            WHERE building_id = ?
            AND facility_id = ?
            """;

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, buildingId);
            ps.setLong(2, facilityId);

            return ps.executeUpdate() > 0;
        }
    }
}
