package sigma.model;

public final class Admin extends User {
    public Admin(long userId, String fullName, String email, String passwordHash, String nimNip, String phone, boolean active){
        super(userId, fullName, email, passwordHash, nimNip, phone, active);
    }

    @Override
    public String getHakAkses() {
        return "ADMIN";
    }

    @Override
    public String openDashboard() {
        return "ADMIN";
    }
    
}
