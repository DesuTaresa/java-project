package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.StaffDao;
import com.carrental.exception.DataAccessException;
import com.carrental.model.Staff;
import com.carrental.util.JdbcUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

/**
 * JDBC implementation of StaffDao.
 */
public class JdbcStaffDao implements StaffDao {

    private static final String SELECT_BY_USER_ID_SQL = """
            SELECT id, user_id, employee_code, branch_location, hire_date, created_at, updated_at
            FROM staff
            WHERE user_id = ?
            """;

    @Override
    public Optional<Staff> findByUserId(long userId) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_USER_ID_SQL)) {

            stmt.setLong(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch staff profile", e);
        }
    }

    private Staff mapRow(ResultSet rs) throws SQLException {
        Staff staff = new Staff();
        staff.setId(rs.getLong("id"));
        staff.setUserId(rs.getLong("user_id"));
        staff.setEmployeeCode(rs.getString("employee_code"));
        staff.setBranchLocation(rs.getString("branch_location"));
        staff.setHireDate(JdbcUtil.toLocalDate(rs.getDate("hire_date")));
        staff.setCreatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at")));
        staff.setUpdatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("updated_at")));
        return staff;
    }
}
