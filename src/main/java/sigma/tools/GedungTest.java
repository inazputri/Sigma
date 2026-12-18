
package sigma.tools;

import java.util.List;
import sigma.model.Gedung;
import sigma.service.GedungService;

public class GedungTest {

    public static void main(String[] args) {

        GedungService service = new GedungService();

        try {
            List<Gedung> gedungs = service.getAllGedung();

            System.out.println("=== DAFTAR GEDUNG SIGMA ===");

            for (Gedung gedung : gedungs) {

                System.out.println("--------------------------");
                System.out.println(
                    "ID       : " + gedung.getBuildingId()
                );
                System.out.println(
                    "Kode     : " + gedung.getBuildingCode()
                );
                System.out.println(
                    "Nama     : " + gedung.getBuildingName()
                );
                System.out.println(
                    "Lokasi   : " + gedung.getLocation()
                );
                System.out.println(
                    "Status   : " +
                    (gedung.isActive() ? "Aktif" : "Nonaktif")
                );
            }

            System.out.println("--------------------------");
            System.out.println(
                "Total gedung: " + gedungs.size()
            );

        } catch (Exception e) {
            System.err.println(
                "Gagal mengambil data gedung."
            );
            e.printStackTrace();
        }
    }
}