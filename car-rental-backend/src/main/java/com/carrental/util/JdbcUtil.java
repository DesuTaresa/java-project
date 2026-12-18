package com.carrental.util;

import com.carrental.config.DatabaseConfig;
import com.carrental.exception.AppException;
import com.carrental.exception.DataAccessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.function.Supplier;

/**
 * Shared JDBC transaction boundary, resource cleanup, error inspection,
 * and java.time conversion helpers.
 */
public final class JdbcUtil {

    private static final Logger log = LoggerFactory.getLogger(JdbcUtil.class);

    // MySQL vendor error codes
    private static final int MYSQL_DUPLICATE_KEY = 1062;
    private static final int MYSQL_FK_CHILD_EXISTS = 1451;
    private static final int MYSQL_FK_PARENT_MISSING = 1452;

    private JdbcUtil() {
    }

    @FunctionalInterface
    public interface TransactionWork<T> {
        T execute(Connection conn) throws SQLException;
    }

    /**
     * Runs multiple DAO operations inside a single ACID transaction using a pooled connection.
     */
    public static <T> T inTransaction(TransactionWork<T> work) {
        return inTransaction(DatabaseConfig::getConnection, work);
    }

    /**
     * Overload accepting a Connection supplier to keep transaction handling easily unit-testable.
     */
    public static <T> T inTransaction(Supplier<Connection> connectionSupplier, TransactionWork<T> work) {
        Connection conn = null;
        boolean originalAutoCommit = true;
        try {
            conn = connectionSupplier.get();
            originalAutoCommit = conn.getAutoCommit();
            conn.setAutoCommit(false);

            T result = work.execute(conn);
            conn.commit();
            return result;
        } catch (AppException e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            log.error("SQL error during transaction", e);
            throw new DataAccessException("Database transaction failed", e);
        } catch (RuntimeException e) {
            rollbackQuietly(conn);
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(originalAutoCommit);
                } catch (SQLException e) {
                    log.warn("Failed to restore autoCommit state: {}", e.getMessage());
                }
                closeQuietly(conn);
            }
        }
    }

    public static void rollbackQuietly(Connection conn) {
        if (conn == null) {
            return;
        }
        try {
            conn.rollback();
        } catch (SQLException e) {
            log.warn("Rollback failed: {}", e.getMessage());
        }
    }

    public static void closeQuietly(AutoCloseable resource) {
        if (resource == null) {
            return;
        }
        try {
            resource.close();
        } catch (Exception e) {
            log.warn("Failed to close JDBC resource: {}", e.getMessage());
        }
    }

    public static boolean isDuplicateKey(SQLException e) {
        return e != null && e.getErrorCode() == MYSQL_DUPLICATE_KEY;
    }

    public static boolean isForeignKeyViolation(SQLException e) {
        if (e == null) {
            return false;
        }
        int code = e.getErrorCode();
        return code == MYSQL_FK_CHILD_EXISTS || code == MYSQL_FK_PARENT_MISSING;
    }

    public static LocalDate toLocalDate(Date sqlDate) {
        return sqlDate == null ? null : sqlDate.toLocalDate();
    }

    public static LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toLocalDateTime();
    }
}
