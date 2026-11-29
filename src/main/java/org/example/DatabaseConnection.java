package org.example;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/lost_found_portal?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true";
    private static final String DEFAULT_USERNAME = "root";
    private static final String DEFAULT_PASSWORD = "2007@Visveshwar";

    public static String getUrl() {
        String env = System.getenv("DB_URL");
        if (env != null && !env.trim().isEmpty()) return env.trim();
        String springEnv = System.getenv("SPRING_DATASOURCE_URL");
        if (springEnv != null && !springEnv.trim().isEmpty()) return springEnv.trim();
        return DEFAULT_URL;
    }

    public static String getUsername() {
        String env = System.getenv("DB_USERNAME");
        if (env != null && !env.trim().isEmpty()) return env.trim();
        String springEnv = System.getenv("SPRING_DATASOURCE_USERNAME");
        if (springEnv != null && !springEnv.trim().isEmpty()) return springEnv.trim();
        return DEFAULT_USERNAME;
    }

    public static String getPassword() {
        String env = System.getenv("DB_PASSWORD");
        if (env != null && !env.trim().isEmpty()) return env.trim();
        String springEnv = System.getenv("SPRING_DATASOURCE_PASSWORD");
        if (springEnv != null && !springEnv.trim().isEmpty()) return springEnv.trim();
        return DEFAULT_PASSWORD;
    }

    public static Connection getConnection() {
        try {
            return DriverManager.getConnection(getUrl(), getUsername(), getPassword());
        } catch (SQLException e) {
            System.err.println("Database connection failed for URL [" + getUrl() + "]: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
}
