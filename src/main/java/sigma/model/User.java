package sigma.model;

public abstract class User {
    protected final long userId;
    protected final String fullName;
    protected final String email;
    protected final String passwordHash;
    protected final String nimNip;
    protected final String phone;
    protected final boolean active;

    protected User(long userId, String fullName, String email, String passwordHash, String nimNip, String phone, boolean active) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.nimNip = nimNip;
        this.phone = phone;
        this.active = active;
    }

    public long getUserId() {
        return userId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getNimNip() {
        return nimNip;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isActive() {
        return active;
    }

    public abstract String getHakAkses();

    public abstract String openDashboard();

    @Override
    public String toString() {
        return "User{" +
                "userId=" + userId +
                ", fullName='" + fullName + '\'' +
                ", email='" + email + '\'' +
                ", role='" + getHakAkses() + '\'' +
                ", active=" + active +
                '}';
    }
}
