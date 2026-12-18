package com.carrental.util;

import com.carrental.exception.ConflictException;
import com.carrental.exception.DataAccessException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Connection;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JdbcUtilTest {

    @Mock
    private Connection connection;

    @Test
    void inTransactionShouldCommitAndRestoreAutoCommitOnSuccess() throws Exception {
        when(connection.getAutoCommit()).thenReturn(true);

        String result = JdbcUtil.inTransaction(() -> connection, conn -> "OK");

        assertEquals("OK", result);
        verify(connection).setAutoCommit(false);
        verify(connection).commit();
        verify(connection, never()).rollback();
        verify(connection).setAutoCommit(true);
        verify(connection).close();
    }

    @Test
    void inTransactionShouldRollbackAndRethrowAppException() throws Exception {
        when(connection.getAutoCommit()).thenReturn(true);

        assertThrows(ConflictException.class, () ->
                JdbcUtil.inTransaction(() -> connection, conn -> {
                    throw new ConflictException("Duplicate booking");
                })
        );

        verify(connection).setAutoCommit(false);
        verify(connection, never()).commit();
        verify(connection).rollback();
        verify(connection).setAutoCommit(true);
        verify(connection).close();
    }

    @Test
    void inTransactionShouldRollbackAndWrapSqlException() throws Exception {
        when(connection.getAutoCommit()).thenReturn(true);

        assertThrows(DataAccessException.class, () ->
                JdbcUtil.inTransaction(() -> connection, conn -> {
                    throw new SQLException("Simulated failure");
                })
        );

        verify(connection).rollback();
        verify(connection).close();
    }

    @Test
    void mysqlErrorHelpersShouldDistinguishDuplicateKeyFromForeignKey() {
        SQLException dup = new SQLException("Duplicate entry", "23000", 1062);
        SQLException fkChild = new SQLException("Cannot delete parent", "23000", 1451);
        SQLException fkParent = new SQLException("Cannot add child", "23000", 1452);

        assertTrue(JdbcUtil.isDuplicateKey(dup));
        assertFalse(JdbcUtil.isForeignKeyViolation(dup));

        assertFalse(JdbcUtil.isDuplicateKey(fkChild));
        assertTrue(JdbcUtil.isForeignKeyViolation(fkChild));
        assertTrue(JdbcUtil.isForeignKeyViolation(fkParent));
    }
}
