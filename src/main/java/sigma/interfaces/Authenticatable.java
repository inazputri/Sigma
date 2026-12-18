package sigma.interfaces;
import java.sql.SQLException;
import java.util.Optional;

import sigma.model.User;

public interface Authenticatable {
    Optional<User> login(String username, String password) throws SQLException;
    void logout();
}
