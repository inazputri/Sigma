
package sigma.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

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
        Path path = Path.of("database.properties");

        if (!Files.isRegularFile(path)) {
            throw new IllegalStateException(
                "File database.properties tidak ditemukan."
            );
        }

        Properties properties = new Properties();

        try (InputStream input = Files.newInputStream(path)) {
            properties.load(input);
        } catch (IOException e) {
            throw new IllegalStateException(
                "Gagal membaca database.properties.", e
            );
        }

        String url = properties.getProperty("db.url");
        String username = properties.getProperty("db.username");
        String password = properties.getProperty("db.password");

        if (url == null || !url.startsWith("jdbc:mysql://")) {
            throw new IllegalStateException(
                "db.url harus menggunakan format jdbc:mysql://"
            );
        }

        if (username == null || username.isBlank()) {
            throw new IllegalStateException(
                "db.username belum diisi."
            );
        }

        if (password == null) {
            throw new IllegalStateException(
                "db.password belum diisi."
            );
        }

        return new DatabaseConfig(url, username, password);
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
