package com.carrental.config;

import com.carrental.exception.DataAccessException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Manages the application-wide HikariCP JDBC connection pool lifecycle.
 * Tomcat invokes contextInitialized() on deployment and contextDestroyed() on shutdown.
 */
@WebListener
public class DatabaseConfig implements ServletContextListener {

    private static final Logger log = LoggerFactory.getLogger(DatabaseConfig.class);
    private static volatile HikariDataSource dataSource;

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        initializePool();
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        shutdown();
    }

    public static synchronized void initializePool() {
        if (dataSource != null && !dataSource.isClosed()) {
            return;
        }

        HikariConfig config = new HikariConfig();
        config.setPoolName("CarRentalHikariPool");
        config.setDriverClassName("com.mysql.cj.jdbc.Driver");
        config.setJdbcUrl(AppConfig.getDbUrl());
        config.setUsername(AppConfig.getDbUser());
        config.setPassword(AppConfig.getDbPassword());

        // Pool sizing & timeout defaults suitable for a local/small-medium Tomcat service
        config.setMaximumPoolSize(10);
        config.setMinimumIdle(2);
        config.setConnectionTimeout(5_000);
        config.setIdleTimeout(300_000);
        config.setMaxLifetime(1_200_000);
        config.setConnectionTestQuery("SELECT 1");

        // Do not crash WAR deployment if MySQL is temporarily offline; /api/health reports DB status
        config.setInitializationFailTimeout(-1);

        // Recommended MySQL Connector/J prepared statement cache settings
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");

        dataSource = new HikariDataSource(config);
        log.info("Initialized HikariCP pool '{}' for URL {}", config.getPoolName(), config.getJdbcUrl());
    }

    public static HikariDataSource getDataSource() {
        if (dataSource == null || dataSource.isClosed()) {
            initializePool();
        }
        return dataSource;
    }

    public static Connection getConnection() {
        try {
            return getDataSource().getConnection();
        } catch (SQLException e) {
            log.error("Failed to acquire JDBC connection from pool", e);
            throw new DataAccessException("Unable to connect to the database", e);
        }
    }

    public static boolean isHealthy() {
        try (Connection conn = getDataSource().getConnection();
             PreparedStatement stmt = conn.prepareStatement("SELECT 1")) {
            stmt.setQueryTimeout(2);
            stmt.execute();
            return true;
        } catch (SQLException e) {
            log.warn("Database health check failed: {}", e.getMessage());
            return false;
        }
    }

    public static synchronized void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            log.info("Closing HikariCP pool '{}'", dataSource.getPoolName());
            dataSource.close();
        }
        dataSource = null;
    }
}
