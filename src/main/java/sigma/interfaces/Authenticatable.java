package sigma.interfaces;
import sigma.model.User;

public interface Authenticatable {
    User login(String username, String password);
    void logout();
}
