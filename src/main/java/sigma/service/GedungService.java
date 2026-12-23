
package sigma.service;

import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import sigma.dao.GedungDAO;
import sigma.dao.GedungFasilitasDAO;
import sigma.model.Fasilitas;
import sigma.model.Gedung;

public class GedungService {

    private final GedungDAO gedungDAO;
    private final GedungFasilitasDAO gedungFasilitasDAO;

    public GedungService() {
        this.gedungDAO = new GedungDAO();
        this.gedungFasilitasDAO = new GedungFasilitasDAO();
    }

    public GedungService(GedungDAO gedungDAO) {

        if (gedungDAO == null) {
            throw new IllegalArgumentException(
                "GedungDAO tidak boleh null."
            );
        }

        this.gedungDAO = gedungDAO;
        this.gedungFasilitasDAO = new GedungFasilitasDAO();
    }

    public List<Gedung> getAllGedung() throws SQLException {
        return gedungDAO.findAll();
    }

    public List<Gedung> getGedungAktif() throws SQLException {
        return gedungDAO.findActive();
    }

    public List<Fasilitas> getFasilitasByGedung(long buildingId)
            throws SQLException {
        if (buildingId <= 0) {
            throw new IllegalArgumentException(
                "ID gedung tidak valid."
            );
        }
        return gedungFasilitasDAO.tampilByGedung(buildingId);
    }

    public Optional<Gedung> getGedungById(long id)
            throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException(
                "ID gedung tidak valid."
            );
        }

        return gedungDAO.findById(id);
    }

    public long tambahGedung(
            String code,
            String name,
            String description,
            String location) throws SQLException {

        code = validateRequired(code, "Kode gedung", 30)
                .toUpperCase(Locale.ROOT);

        name = validateRequired(name, "Nama gedung", 120);

        description = normalizeOptional(description);
        location = normalizeOptional(location);

        if (location != null && location.length() > 255) {
            throw new IllegalArgumentException(
                "Lokasi maksimal 255 karakter."
            );
        }

        return gedungDAO.insert(
            code, name, description, location
        );
    }

    public void ubahGedung(
            long id,
            String code,
            String name,
            String description,
            String location) throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException(
                "ID gedung tidak valid."
            );
        }

        if (gedungDAO.findById(id).isEmpty()) {
            throw new IllegalArgumentException(
                "Gedung tidak ditemukan."
            );
        }

        code = validateRequired(code, "Kode gedung", 30)
                .toUpperCase(Locale.ROOT);

        name = validateRequired(name, "Nama gedung", 120);

        description = normalizeOptional(description);
        location = normalizeOptional(location);

        if (location != null && location.length() > 255) {
            throw new IllegalArgumentException(
                "Lokasi maksimal 255 karakter."
            );
        }

        gedungDAO.update(
            id, code, name, description, location
        );
    }

    public void nonaktifkanGedung(long id)
            throws SQLException {

        ubahStatus(id, false);
    }

    public void aktifkanGedung(long id)
            throws SQLException {

        ubahStatus(id, true);
    }

    private void ubahStatus(long id, boolean active)
            throws SQLException {

        if (id <= 0 || gedungDAO.findById(id).isEmpty()) {
            throw new IllegalArgumentException(
                "Gedung tidak ditemukan."
            );
        }

        gedungDAO.setActive(id, active);
    }

    private String validateRequired(
            String value,
            String field,
            int maxLength) {

        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                field + " wajib diisi."
            );
        }

        String cleaned = value.trim();

        if (cleaned.length() > maxLength) {
            throw new IllegalArgumentException(
                field + " maksimal " + maxLength + " karakter."
            );
        }

        return cleaned;
    }

    private String normalizeOptional(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}