
package sigma.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import sigma.config.DatabaseConnection;
import sigma.model.Fasilitas;

public class FasilitasDAO {

    private static final String SELECT_COLUMNS = """
        SELECT
            facility_id,
            facility_name,
            description
        FROM facilities
        """;

    // Mengambil seluruh data fasilitas.
    public List<Fasilitas> findAll() throws SQLException {

        String sql = SELECT_COLUMNS +
                     " ORDER BY facility_name ASC";

        List<Fasilitas> fasilitasList = new ArrayList<>();

        try (Connection connection =
                    DatabaseConnection.getConnection();
             PreparedStatement statement =
                    connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            while (result.next()) {
                fasilitasList.add(mapResult(result));
            }
        }

        return fasilitasList;
    }

    // Mengambil fasilitas berdasarkan ID.
    public Optional<Fasilitas> findById(long id)
            throws SQLException {

        String sql = SELECT_COLUMNS +
                     " WHERE facility_id = ?";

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

    // Menambahkan fasilitas baru.
    public long insert(
            String name,
            String description) throws SQLException {

        String sql = """
            INSERT INTO facilities (
                facility_name,
                description
            )
            VALUES (?, ?)
            """;

        try (Connection connection =
                    DatabaseConnection.getConnection();
             PreparedStatement statement =
                    connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                    )) {

            statement.setString(1, name);
            statement.setString(2, description);

            statement.executeUpdate();

            try (ResultSet keys =
                    statement.getGeneratedKeys()) {

                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
        }

        throw new SQLException(
            "Gagal mendapatkan ID fasilitas yang dibuat."
        );
    }

    // Mengubah informasi fasilitas.
    public void update(
            long id,
            String name,
            String description) throws SQLException {

        String sql = """
            UPDATE facilities
            SET facility_name = ?,
                description = ?
            WHERE facility_id = ?
            """;

        try (Connection connection =
                    DatabaseConnection.getConnection();
             PreparedStatement statement =
                    connection.prepareStatement(sql)) {

            statement.setString(1, name);
            statement.setString(2, description);
            statement.setLong(3, id);

            statement.executeUpdate();
        }
    }

    // Menghapus fasilitas.
    public void delete(long id) throws SQLException {

        String sql = """
            DELETE FROM facilities
            WHERE facility_id = ?
            """;

        try (Connection connection =
                    DatabaseConnection.getConnection();
             PreparedStatement statement =
                    connection.prepareStatement(sql)) {

            statement.setLong(1, id);

            statement.executeUpdate();
        }
    }

    // Mengubah ResultSet menjadi objek Fasilitas.
    private Fasilitas mapResult(ResultSet result)
            throws SQLException {

        return new Fasilitas(
            result.getLong("facility_id"),
            result.getString("facility_name"),
            result.getString("description")
        );
    }
}
