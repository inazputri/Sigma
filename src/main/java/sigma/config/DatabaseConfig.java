package sigma.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Memuat konfigurasi database dari file database.properties di root proyek. */
public final class DatabaseConfig {
    private final String url;
    private final String username;
    private final String password;

    private DatabaseConfig(String url, String username, String password) {
        this.url = url;
        this.username = username;
        this.password = password;
    }

    public static DatabaseConfig load() {
        Path configPath = Path.of("database.properties");
        if (!Files.isRegularFile(configPath)) {
            throw new IllegalStateException(
                "File database.properties tidak ditemukan di root proyek. " +
                "Salin database.properties.example menjadi database.properties."
            );
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(configPath)) {
            properties.load(input);
        } catch (IOException exception) {
            throw new IllegalStateException(
                "Gagal membaca database.properties: " + exception.getMessage(), exception
            );
        }

        String url = requireProperty(properties, "db.url");
        String username = requireProperty(properties, "db.username");
        String password = properties.getProperty("db.password", "");

        if (!url.startsWith("jdbc:mariadb://")) {
            throw new IllegalStateException(
                "db.url harus menggunakan format jdbc:mariadb://"
            );
        }

        return new DatabaseConfig(url, username, password);
    }

    private static String requireProperty(Properties properties, String key) {
        String value = properties.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Properti " + key + " belum diisi.");
        }
        return value.trim();
    }

    public String getUrl() {
        return url;
    }

    public String getUsername() {
        return username;
    }

    public String getPassword() {
        return password;
    }
}
