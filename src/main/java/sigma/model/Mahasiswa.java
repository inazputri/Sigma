package sigma.model;

public final class Mahasiswa extends User {
    public Mahasiswa(long userId, String fullName, String email, String passwordHash, String nimNip, String phone, boolean active){
        super(userId, fullName, email, passwordHash, nimNip, phone, active);
    }

    @Override
    public String getHakAkses() {
        return "MAHASISWA";
    }

    @Override
    public String openDashboard() {
        return "MAHASISWA";
    }
    
}
