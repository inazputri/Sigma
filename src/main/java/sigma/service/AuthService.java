package sigma.service;

import java.sql.SQLException;
import java.util.Optional;

import sigma.dao.UserDAO;
import sigma.interfaces.Authenticatable;
import sigma.model.User;
import sigma.util.PasswordUtil;
import sigma.util.SessionManager;

public class AuthService implements Authenticatable {

    private final UserDAO userDAO;

    public AuthService() {
        this.userDAO = new UserDAO();
    }

    public AuthService(UserDAO userDAO) {
        if (userDAO == null) {
            throw new IllegalArgumentException(
                "UserDAO tidak boleh null."
            );
        }

        this.userDAO = userDAO;
    }

    @Override
    public Optional<User> login(
            String username,
            String password
    ) throws SQLException {

        if (username == null || username.isBlank()
                || password == null || password.isEmpty()) {
            return Optional.empty();
        }

        Optional<User> result =
                userDAO.findByUsername(username.trim());

        if (result.isEmpty()) {
            return Optional.empty();
        }

        User user = result.get();

        if (!user.isActive()) {
            return Optional.empty();
        }

        boolean validPassword =
                PasswordUtil.verifyPassword(
                    password,
                    user.getPasswordHash()
                );

        if (!validPassword) {
            return Optional.empty();
        }

        SessionManager.setCurrentUser(user);
        return Optional.of(user);
    }

    @Override
    public void logout() {
        SessionManager.logout();
    }
}