
package sigma.model;

public class Gedung {

    private final long idGedung;
    private final String buildingCode;
    private final String namaGedung;
    private final String description;
    private final String location;
    private final boolean active;

    public Gedung(
            long idGedung,
            String buildingCode,
            String namaGedung,
            String description,
            String location,
            boolean active) {

        this.idGedung = idGedung;
        this.buildingCode = buildingCode;
        this.namaGedung = namaGedung;
        this.description = description;
        this.location = location;
        this.active = active;
    }

    public long getIdGedung() {
        return idGedung;
    }

    public String getBuildingCode() {
        return buildingCode;
    }

    public String getNamaGedung() {
        return namaGedung;
    }

    public String getDescription() {
        return description;
    }

    public String getLocation() {
        return location;
    }

    public boolean isActive() {
        return active;
    }
}