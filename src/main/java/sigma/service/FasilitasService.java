
package sigma.service;

import sigma.dao.FasilitasDAO;
import sigma.model.Fasilitas;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class FasilitasService {

    private final FasilitasDAO fasilitasDAO;

    public FasilitasService() {
        this.fasilitasDAO = new FasilitasDAO();
    }

    public FasilitasService(FasilitasDAO fasilitasDAO) {
        if (fasilitasDAO == null) {
            throw new IllegalArgumentException(
                "FasilitasDAO tidak boleh null."
            );
        }

        this.fasilitasDAO = fasilitasDAO;
    }

    // Menampilkan semua fasilitas
    public List<Fasilitas> getAllFasilitas() throws SQLException {
        return fasilitasDAO.findAll();
    }

    // Mencari fasilitas berdasarkan ID
    public Optional<Fasilitas> getFasilitasById(long facilityId)
            throws SQLException {

        if (facilityId <= 0) {
            throw new IllegalArgumentException(
                "ID fasilitas tidak valid."
            );
        }

        return fasilitasDAO.findById(facilityId);
    }

    // Menambahkan fasilitas
    public long tambahFasilitas(
            String facilityName,
            String description) throws SQLException {

        validasiFasilitas(facilityName);

        return fasilitasDAO.insert(
            facilityName.trim(),
            description == null ? null : description.trim()
        );
    }

    // Mengubah fasilitas
    public void ubahFasilitas(
            long facilityId,
            String facilityName,
            String description) throws SQLException {

        if (facilityId <= 0) {
            throw new IllegalArgumentException(
                "ID fasilitas tidak valid."
            );
        }

        if (fasilitasDAO.findById(facilityId).isEmpty()) {
            throw new IllegalArgumentException(
                "Fasilitas tidak ditemukan."
            );
        }

        validasiFasilitas(facilityName);

        fasilitasDAO.update(
            facilityId,
            facilityName.trim(),
            description == null ? null : description.trim()
        );
    }

    // Menghapus fasilitas
    public void hapusFasilitas(long facilityId) throws SQLException {

        if (facilityId <= 0) {
            throw new IllegalArgumentException(
                "ID fasilitas tidak valid."
            );
        }

        if (fasilitasDAO.findById(facilityId).isEmpty()) {
            throw new IllegalArgumentException(
                "Fasilitas tidak ditemukan."
            );
        }

        fasilitasDAO.delete(facilityId);
    }

    // Validasi nama fasilitas
    private void validasiFasilitas(String facilityName) {

        if (facilityName == null || facilityName.trim().isEmpty()) {
            throw new IllegalArgumentException(
                "Nama fasilitas wajib diisi."
            );
        }

        if (facilityName.trim().length() > 100) {
            throw new IllegalArgumentException(
                "Nama fasilitas maksimal 100 karakter."
            );
        }
    }
}
