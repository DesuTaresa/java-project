package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.RoleDao;
import com.carrental.exception.DataAccessException;
import com.carrental.model.Role;
import com.carrental.model.RoleName;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of RoleDao using PreparedStatement and try-with-resources.
 * Serves as the reference DAO pattern for all subsequent modules.
 */
public class JdbcRoleDao implements RoleDao {

    private static final String SELECT_ALL_SQL = """
            SELECT id, name, description
            FROM roles
            ORDER BY id
            """;

    private static final String SELECT_BY_NAME_SQL = """
            SELECT id, name, description
            FROM roles
            WHERE name = ?
            """;

    @Override
    public List<Role> findAll() {
        List<Role> roles = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_ALL_SQL);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                roles.add(mapRow(rs));
            }
            return roles;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch roles", e);
        }
    }

    @Override
    public Optional<Role> findByName(RoleName name) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_NAME_SQL)) {

            stmt.setString(1, name.name());
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch role by name: " + name, e);
        }
    }

    private Role mapRow(ResultSet rs) throws SQLException {
        return new Role(
                rs.getLong("id"),
                RoleName.valueOf(rs.getString("name")),
                rs.getString("description")
        );
    }
}
