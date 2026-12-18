
package sigma.model;

public class Gedung {

    private final long buildingId;
    private final String buildingCode;
    private final String buildingName;
    private final String description;
    private final String location;
    private final boolean active;

    public Gedung(
            long buildingId,
            String buildingCode,
            String buildingName,
            String description,
            String location,
            boolean active) {

        this.buildingId = buildingId;
        this.buildingCode = buildingCode;
        this.buildingName = buildingName;
        this.description = description;
        this.location = location;
        this.active = active;
    }

    public long getBuildingId() {
        return buildingId;
    }

    public String getBuildingCode() {
        return buildingCode;
    }

    public String getBuildingName() {
        return buildingName;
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