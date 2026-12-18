
package sigma.util;

import sigma.model.User;

public final class SessionManager {

    private static User currentUser;

    private SessionManager() {
    }

    public static void setCurrentUser(User user) {
        if (user == null || !user.isActive()) {
            throw new IllegalArgumentException(
                "Pengguna tidak valid."
            );
        }

        currentUser = user;
    }

    public static User getCurrentUser() {
        return currentUser;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }

    public static void logout() {
        currentUser = null;
    }

    public static boolean hasRole(String role) {
        return currentUser != null
                && currentUser.getRole().equals(role);
    }
}