package com.mycompany.proyectofeoe;


import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Utility class that provides JDBC connections to the PostgreSQL database.
 * <p>
 * Configuration is read from environment variables; sensible defaults are provided
 * to ease local development. This class only opens connections and does not
 * execute any SQL by itself.
 */
public final class DBConnector {

    private DBConnector() {
        // utility class
    }

    /** DB host (can be overridden with DB_HOST env var). */
    private static final String HOST = getenvOrDefault("DB_HOST", "postgresqlprueba.gerencialz.canariasalud");

    /** DB port (can be overridden with DB_PORT env var). */
    private static final String PORT = getenvOrDefault("DB_PORT", "5432");

    /** Database name (can be overridden with DB_NAME env var). */
    private static final String DB   = getenvOrDefault("DB_NAME", "apliweb");

    /** Database username (can be overridden with DB_USER env var). */
    private static final String USER = getenvOrDefault("DB_USER", "ismael");

    /** Database password (can be overridden with DB_PASS env var). */
    private static final String PASS = getenvOrDefault("DB_PASS", "Ismael");

    /**
     * Read an environment variable and return a default when it's missing or empty.
     *
     * @param name environment variable name
     * @param def  default value to use when env var is absent or empty
     * @return value of the environment variable or the default
     */
    private static String getenvOrDefault(String name, String def) {
        String v = System.getenv(name);
        return (v == null || v.isEmpty()) ? def : v;
    }

    /**
     * Build a JDBC connection to PostgreSQL using the configured environment or defaults.
     *
     * @return an open {@link Connection} which the caller must close
     * @throws SQLException when a connection cannot be established
     */
    public static Connection getConnection() throws SQLException {
        String url = String.format("jdbc:postgresql://%s:%s/%s", HOST, PORT, DB);
        return DriverManager.getConnection(url, USER, PASS);
    }

    /**
     * Quick connectivity check: tries to open and immediately close a connection.
     * <p>
     * This method does not execute any SQL and has no side effects on the database.
     * It returns {@code true} when a connection could be opened and is not closed.
     * When a connection cannot be opened this method returns {@code false}.
     *
     * @return {@code true} if a connection to the configured DB can be established
     */
    public static boolean checkConnection() {
        try (Connection c = getConnection()) {
            return c != null && !c.isClosed();
        } catch (SQLException e) {
            // Intentionally do not print stacktrace here; callers can inspect or log the exception.
            return false;
        }
    }
}
