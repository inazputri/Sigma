
package sigma.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import sigma.config.DatabaseConnection;
import sigma.model.Gedung;

public class GedungDAO {

    private static final String SELECT_COLUMNS = """
        SELECT
            building_id,
            building_code,
            building_name,
            description,
            location,
            is_active
        FROM buildings
        """;

    // Mengambil seluruh gedung, termasuk yang nonaktif.
    public List<Gedung> findAll() throws SQLException {

        String sql = SELECT_COLUMNS +
                     " ORDER BY building_name ASC";

        List<Gedung> gedungs = new ArrayList<>();

        try (Connection connection =
                    DatabaseConnection.getConnection();
             PreparedStatement statement =
                    connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                gedungs.add(mapResult(result));
            }
        }

        return gedungs;
    }

    // Mengambil hanya gedung yang aktif.
    public List<Gedung> findActive() throws SQLException {

        String sql = SELECT_COLUMNS +
                     " WHERE is_active = TRUE" +
                     " ORDER BY building_name ASC";

        List<Gedung> gedungs = new ArrayList<>();

        try (Connection connection =
                    DatabaseConnection.getConnection();
             PreparedStatement statement =
                    connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                gedungs.add(mapResult(result));
            }
        }

        return gedungs;
    }

    // Mengambil gedung berdasarkan ID.
    public Optional<Gedung> findById(long id)
            throws SQLException {

        String sql = SELECT_COLUMNS +
                     " WHERE building_id = ?";

        try (Connection connection =
                    DatabaseConnection.getConnection();
             PreparedStatement statement =
                    connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return Optional.of(mapResult(result));
                }
            }
        }

        return Optional.empty();
    }

    // Menambahkan gedung baru.
    public long insert(
            String code,
            String name,
            String description,
            String location) throws SQLException {

        String sql = """
            INSERT INTO buildings (
                building_code,
                building_name,
                description,
                location,
                is_active
            )
            VALUES (?, ?, ?, ?, TRUE)
            """;

        try (Connection connection =
                    DatabaseConnection.getConnection();
             PreparedStatement statement =
                    connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                    )) {

            statement.setString(1, code);
            statement.setString(2, name);
            statement.setString(3, description);
            statement.setString(4, location);

            statement.executeUpdate();

            try (ResultSet keys =
                    statement.getGeneratedKeys()) {

                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }

        throw new SQLException(
            "Gagal mendapatkan ID gedung yang dibuat."
        );
    }

    // Mengubah informasi gedung.
    public void update(
            long id,
            String code,
            String name,
            String description,
            String location) throws SQLException {

        String sql = """
            UPDATE buildings
            SET building_code = ?,
                building_name = ?,
                description = ?,
                location = ?
            WHERE building_id = ?
            """;

        try (Connection connection =
                    DatabaseConnection.getConnection();
             PreparedStatement statement =
                    connection.prepareStatement(sql)) {

            statement.setString(1, code);
            statement.setString(2, name);
            statement.setString(3, description);
            statement.setString(4, location);
            statement.setLong(5, id);

            statement.executeUpdate();
        }
    }

    // Mengaktifkan atau menonaktifkan gedung.
    public void setActive(long id, boolean active)
            throws SQLException {

        String sql = """
            UPDATE buildings
            SET is_active = ?
            WHERE building_id = ?
            """;

        try (Connection connection =
                    DatabaseConnection.getConnection();
             PreparedStatement statement =
                    connection.prepareStatement(sql)) {

            statement.setBoolean(1, active);
            statement.setLong(2, id);

            statement.executeUpdate();
        }
    }

    // Mengubah ResultSet menjadi objek Gedung.
    private Gedung mapResult(ResultSet result)
            throws SQLException {

        return new Gedung(
            result.getLong("building_id"),
            result.getString("building_code"),
            result.getString("building_name"),
            result.getString("description"),
            result.getString("location"),
            result.getBoolean("is_active")
        );
    }
}