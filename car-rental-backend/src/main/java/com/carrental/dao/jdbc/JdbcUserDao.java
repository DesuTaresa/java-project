package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.UserDao;
import com.carrental.exception.DataAccessException;
import com.carrental.model.RoleName;
import com.carrental.model.User;
import com.carrental.util.JdbcUtil;

import java.sql.*;
import java.util.Optional;

/**
 * JDBC implementation of UserDao joining roles to populate roleName in one query.
 */
public class JdbcUserDao implements UserDao {

    private static final String SELECT_BY_EMAIL_SQL = """
            SELECT u.id, u.role_id, r.name AS role_name, u.email, u.password_hash,
                   u.full_name, u.phone, u.is_active, u.created_at, u.updated_at
            FROM users u
            INNER JOIN roles r ON r.id = u.role_id
            WHERE u.email = ?
            """;

    private static final String SELECT_BY_ID_SQL = """
            SELECT u.id, u.role_id, r.name AS role_name, u.email, u.password_hash,
                   u.full_name, u.phone, u.is_active, u.created_at, u.updated_at
            FROM users u
            INNER JOIN roles r ON r.id = u.role_id
            WHERE u.id = ?
            """;

    private static final String INSERT_SQL = """
            INSERT INTO users (role_id, email, password_hash, full_name, phone, is_active)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_PROFILE_SQL = """
            UPDATE users
            SET full_name = ?, phone = ?
            WHERE id = ?
            """;

    private static final String UPDATE_ACTIVE_SQL = """
            UPDATE users
            SET is_active = ?
            WHERE id = ?
            """;

    @Override
    public Optional<User> findByEmail(String email) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_EMAIL_SQL)) {

            stmt.setString(1, email);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch user by email", e);
        }
    }

    @Override
    public Optional<User> findById(long id) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_ID_SQL)) {

            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch user by id", e);
        }
    }

    @Override
    public long create(Connection conn, User user) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, user.getRoleId());
            stmt.setString(2, user.getEmail());
            stmt.setString(3, user.getPasswordHash());
            stmt.setString(4, user.getFullName());
            stmt.setString(5, user.getPhone());
            stmt.setBoolean(6, user.isActive());

            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating user failed: no generated ID returned");
                }
                long id = keys.getLong(1);
                user.setId(id);
                return id;
            }
        }
    }

    @Override
    public void updateProfile(Connection conn, long userId, String fullName, String phone) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(UPDATE_PROFILE_SQL)) {
            stmt.setString(1, fullName);
            stmt.setString(2, phone);
            stmt.setLong(3, userId);
            stmt.executeUpdate();
        }
    }

    @Override
    public boolean updateActiveStatus(long userId, boolean active) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(UPDATE_ACTIVE_SQL)) {

            stmt.setBoolean(1, active);
            stmt.setLong(2, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update user active status", e);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setRoleId(rs.getLong("role_id"));
        user.setRoleName(RoleName.valueOf(rs.getString("role_name")));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setFullName(rs.getString("full_name"));
        user.setPhone(rs.getString("phone"));
        user.setActive(rs.getBoolean("is_active"));
        user.setCreatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at")));
        user.setUpdatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("updated_at")));
        return user;
    }
}
