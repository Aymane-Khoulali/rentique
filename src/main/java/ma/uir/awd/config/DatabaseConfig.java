package ma.uir.awd.config;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public final class DatabaseConfig {

    private DatabaseConfig() {
    }

    public static Map<String, String> load() {
        Map<String, String> config = new HashMap<>();

        Path envFile = Path.of(".env");

        // Tomcat may run outside the project directory.
        // Use a private user-level config file as a fallback.
        if (!Files.isRegularFile(envFile)) {
            envFile = Path.of(
                    System.getProperty("user.home"),
                    ".config",
                    "rentique",
                    ".env"
            );
        }

        if (Files.isRegularFile(envFile)) {
            try {
                for (String line : Files.readAllLines(envFile)) {
                    String trimmed = line.trim();

                    if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                        continue;
                    }

                    int separator = trimmed.indexOf('=');

                    if (separator > 0) {
                        String key = trimmed.substring(0, separator).trim();
                        String value = trimmed.substring(separator + 1).trim();

                        config.put(key, value);
                    }
                }
            } catch (IOException e) {
                throw new IllegalStateException(
                    "Unable to read local database configuration", e
                );
            }
        }

        for (String key : new String[]{
                "DB_HOST", "DB_PORT", "DB_NAME",
                "DB_USER", "DB_PASSWORD"
        }) {
            String environmentValue = System.getenv(key);

            if (environmentValue != null) {
                config.put(key, environmentValue);
            }

            if (!config.containsKey(key) || config.get(key).isBlank()) {
                throw new IllegalStateException(
                    "Missing required database setting: " + key
                );
            }
        }

        return Map.copyOf(config);
    }

    public static String jdbcUrl() {
        Map<String, String> config = load();

        return "jdbc:mysql://"
                + config.get("DB_HOST")
                + ":"
                + config.get("DB_PORT")
                + "/"
                + config.get("DB_NAME");
    }
}
