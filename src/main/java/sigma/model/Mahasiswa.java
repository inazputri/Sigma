package sigma.model;

public final class Mahasiswa extends User {
    public Mahasiswa(long userId, String fullName, String username, String email, String passwordHash, String nimNip, String phone, boolean active){
        super(userId, fullName, username, email, passwordHash, nimNip, phone, active);
    }

    @Override
    public String getRole() {
        return "MAHASISWA";
    }
}
