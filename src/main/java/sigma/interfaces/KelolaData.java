package sigma.interfaces;

import java.sql.SQLException;
import java.util.List;

public interface KelolaData <T> {
    boolean tambah (T data) throws SQLException;
    boolean ubah (T data) throws SQLException;
    boolean hapus (long id) throws SQLException;
    List<T> getAll () throws SQLException;
    T getById (long id) throws SQLException;   
}
