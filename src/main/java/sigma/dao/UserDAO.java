
package sigma.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;
import sigma.config.DatabaseConnection;
import sigma.model.Admin;
import sigma.model.Mahasiswa;
import sigma.model.User;

public class UserDAO {

    private static final String FIND_BY_USERNAME =
        """
        SELECT
            user_id,
            full_name,
            username,
            email,
            password_hash,
            role,
            nim_nip,
            phone,
            is_active
        FROM users
        WHERE username = ?
        LIMIT 1
        """;

    public Optional<User> findByUsername(String username) throws SQLException {

        if (username == null || username.isBlank()) {
            return Optional.empty();
        }

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(FIND_BY_USERNAME)) {

            statement.setString(1, username.trim());

            try (ResultSet result = statement.executeQuery()) {

                if (!result.next()) {
                    return Optional.empty();
                }

                long userId = result.getLong("user_id");
                String fullName = result.getString("full_name");
                String dbUsername = result.getString("username");
                String email = result.getString("email");
                String passwordHash =
                        result.getString("password_hash");
                String role = result.getString("role");
                String nimNip = result.getString("nim_nip");
                String phone = result.getString("phone");
                boolean active = result.getBoolean("is_active");

                User user;

                switch (role) {
                    case "ADMIN":
                        user = new Admin(
                            userId, fullName, dbUsername,
                            email, passwordHash, nimNip,
                            phone, active
                        );
                        break;

                    case "MAHASISWA":
                        user = new Mahasiswa(
                            userId, fullName, dbUsername,
                            email, passwordHash, nimNip,
                            phone, active
                        );
                        break;

                    default:
                        throw new SQLException(
                            "Role pengguna tidak dikenali: " + role
                        );
                }

                return Optional.of(user);
            }
        }
    }
}