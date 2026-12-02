package co.sena.cafearoma.config;

import java.sql.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

/** La conexión MySQL usa variables de entorno; demo utiliza H2 con JDBC. */
public final class Database {
    private final String url;
    private final String user;
    private final String password;
    public Database(String url, String user, String password) {
        this.url = url; this.user = user; this.password = password;
    }
    public static Database fromEnvironment() {
        String profile = System.getenv().getOrDefault("APP_PROFILE", "mysql");
        if (profile.equals("demo")) {
            return new Database(System.getenv().getOrDefault("DB_URL",
                    "jdbc:h2:file:./data/cafe-aroma;MODE=MySQL;DATABASE_TO_LOWER=TRUE"), "sa", "");
        }
        String password = System.getenv("DB_PASSWORD");
        if (password == null) {
            throw new IllegalStateException("Defina DB_PASSWORD o use APP_PROFILE=demo.");
        }
        return new Database(System.getenv().getOrDefault("DB_URL",
                "jdbc:mysql://localhost:3306/erp_cafe_aroma?connectionTimeZone=LOCAL&characterEncoding=UTF-8"),
                System.getenv().getOrDefault("DB_USER", "cafe_app"), password);
    }
    public Connection connect() throws SQLException { return DriverManager.getConnection(url, user, password); }
    public boolean isDemo() { return url.startsWith("jdbc:h2:"); }
    public void initializeDemo() throws SQLException, IOException {
        if (!isDemo()) { return; }
        try (InputStream stream = Database.class.getResourceAsStream("/schema-demo.sql")) {
            if (stream == null) { throw new IOException("No se encontró schema-demo.sql"); }
            String script = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection connection = connect(); Statement statement = connection.createStatement()) {
                for (String sql : script.split(";")) {
                    if (!sql.isBlank()) { statement.execute(sql); }
                }
            }
        }
    }
}
