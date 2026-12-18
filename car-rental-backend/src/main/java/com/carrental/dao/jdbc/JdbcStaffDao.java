package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.StaffDao;
import com.carrental.dto.response.StaffSummaryResponse;
import com.carrental.exception.DataAccessException;
import com.carrental.model.Staff;
import com.carrental.util.JdbcUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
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

    private static final String INSERT_SQL = """
            INSERT INTO staff (user_id, employee_code, branch_location, hire_date)
            VALUES (?, ?, ?, ?)
            """;

    private static final String SELECT_ALL_WITH_USER_SQL = """
            SELECT s.id AS staff_id, u.id AS user_id, u.full_name, u.email, u.phone,
                   u.is_active, s.employee_code, s.branch_location, s.hire_date, u.created_at
            FROM staff s
            INNER JOIN users u ON u.id = s.user_id
            ORDER BY u.created_at DESC, s.id DESC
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

    @Override
    public long create(Connection conn, Staff staff) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, staff.getUserId());
            stmt.setString(2, staff.getEmployeeCode());
            stmt.setString(3, staff.getBranchLocation());
            stmt.setDate(4, Date.valueOf(staff.getHireDate()));
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating staff profile failed: no generated ID returned");
                }
                long id = keys.getLong(1);
                staff.setId(id);
                return id;
            }
        }
    }

    @Override
    public List<StaffSummaryResponse> findAllWithUser() {
        List<StaffSummaryResponse> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_ALL_WITH_USER_SQL);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                list.add(new StaffSummaryResponse(
                        rs.getLong("staff_id"),
                        rs.getLong("user_id"),
                        rs.getString("full_name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getBoolean("is_active"),
                        rs.getString("employee_code"),
                        rs.getString("branch_location"),
                        JdbcUtil.toLocalDate(rs.getDate("hire_date")),
                        JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at"))
                ));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list staff accounts", e);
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
