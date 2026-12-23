package com.xhemaledinbeluli.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import com.zaxxer.hikari.pool.HikariPool.PoolInitializationException;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Gives connections to CarServiceDB with the settings from db.properties.
 * Opening a connection takes about half a second, so a pool keeps a few of them open and uses them again.
 */
public final class DbConnection {

    private static final int MAX_CONNECTIONS = 3; // one user at a time, so a few are enough
    private static final int MAX_WAIT_MS = 5_000;

    private static HikariDataSource pool; // created at the first use

    private DbConnection() {
    }

    /** Borrows a connection. The caller closes it with try-with-resources, which gives it back to the pool. */
    public static Connection getConnection() throws SQLException {
        return getPool().getConnection();
    }

    /** Really closes the connections, when the app stops. */
    public static synchronized void closePool() {
        if (pool != null) {
            pool.close();
            pool = null;
        }
    }

    private static synchronized HikariDataSource getPool() throws SQLException {
        if (pool == null) {
            Properties settings = loadSettings();
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(settings.getProperty("db.url"));
            config.setUsername(settings.getProperty("db.user"));
            config.setPassword(settings.getProperty("db.password"));
            config.setMaximumPoolSize(MAX_CONNECTIONS);
            config.setMinimumIdle(1);
            config.setConnectionTimeout(MAX_WAIT_MS);
            try {
                pool = new HikariDataSource(config); // opens the first connection
            } catch (PoolInitializationException e) {
                throw new SQLException("The first connection failed.", e);
            }
        }
        return pool;
    }

    private static Properties loadSettings() {
        try (InputStream file = DbConnection.class.getResourceAsStream("/db.properties")) {
            if (file == null) {
                throw new IllegalStateException(
                        "The file db.properties is missing. Create it in src/main/resources.");
            }
            Properties settings = new Properties();
            settings.load(file);
            return settings;
        } catch (IOException e) {
            throw new IllegalStateException("The file db.properties cannot be read.", e);
        }
    }
}
