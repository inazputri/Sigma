package sigma.model;

public class Fasilitas {

    private long facilityId;
    private String facilityName;
    private String description;

    public Fasilitas() {
    }

    public Fasilitas(long facilityId, String facilityName, String description) {
        this.facilityId = facilityId;
        this.facilityName = facilityName;
        this.description = description;
    }

    public long getFacilityId() {
        return facilityId;
    }

    public String getFacilityName() {
        return facilityName;
    }

    public String getDescription() {
        return description;
    }

    public void setFacilityId(long facilityId) {
        this.facilityId = facilityId;
    }

    public void setFacilityName(String facilityName) {
        this.facilityName = facilityName;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}