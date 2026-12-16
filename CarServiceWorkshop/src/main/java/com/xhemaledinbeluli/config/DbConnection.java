package com.xhemaledinbeluli.config;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Opens connections to CarServiceDB with the settings from db.properties. */
public final class DbConnection {

    private DbConnection() {
    }

    /** Returns a new connection. The caller closes it with try-with-resources. */
    public static Connection getConnection() throws SQLException {
        Properties settings = loadSettings();
        return DriverManager.getConnection(
                settings.getProperty("db.url"),
                settings.getProperty("db.user"),
                settings.getProperty("db.password"));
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
