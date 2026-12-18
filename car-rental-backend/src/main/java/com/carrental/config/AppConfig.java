package com.carrental.config;

/**
 * Reads externalized application configuration from OS environment variables
 * (with optional JVM system property fallback) so secrets never live in source code.
 */
public final class AppConfig {

    private static final String DEFAULT_DB_URL =
            "jdbc:mysql://localhost:3306/car_rental_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_FRONTEND_ORIGIN = "http://localhost:5173";

    private AppConfig() {
    }

    public static String getDbUrl() {
        return getEnvOrDefault("DB_URL", DEFAULT_DB_URL);
    }

    public static String getDbUser() {
        return getEnvOrDefault("DB_USER", "car_rental_user");
    }

    public static String getDbPassword() {
        return getEnvOrDefault("DB_PASSWORD", "");
    }

    public static String getFrontendOrigin() {
        return getEnvOrDefault("FRONTEND_ORIGIN", DEFAULT_FRONTEND_ORIGIN);
    }

    private static String getEnvOrDefault(String key, String fallback) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            value = System.getProperty(key);
        }
        return (value == null || value.isBlank()) ? fallback : value.trim();
    }
}
