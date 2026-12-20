package sigma.util;

import java.sql.Connection;
import java.sql.SQLException;
import sigma.config.DatabaseConnection;

public final class TransactionRunner {
    @FunctionalInterface 
    public interface Work <T> {
        T execute (Connection connection) throws SQLException;
    }

    private TransactionRunner () {
    }
    public static <T> T run(Work<T> work) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            boolean autoCommitAwal = conn.getAutoCommit();
            conn.setAutoCommit(false);
            try {
                T hasil = work.execute(conn);
                conn.commit();
                return hasil;
            } catch (RuntimeException | SQLException e) {
                rollbackDiam(conn);
                throw e;
            } finally {
                try {
                    conn.setAutoCommit(autoCommitAwal);
                } catch (SQLException ignored) {
                }
            }
        } catch (SQLException e) {
            throw new ReservationException("Terjadi kesalahan database: " + e.getMessage(), e);
        }
    }

        private static void rollbackDiam(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
            // rollback gagal biasanya karena koneksi sudah putus
        }
    }
}

