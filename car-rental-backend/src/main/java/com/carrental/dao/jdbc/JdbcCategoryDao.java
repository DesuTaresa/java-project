package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.CategoryDao;
import com.carrental.exception.ConflictException;
import com.carrental.exception.DataAccessException;
import com.carrental.model.VehicleCategory;
import com.carrental.util.JdbcUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcCategoryDao implements CategoryDao {

    private static final String SELECT_ALL_SQL = """
            SELECT id, name, description, created_at, updated_at
            FROM vehicle_categories
            ORDER BY name ASC
            """;

    private static final String SELECT_BY_ID_SQL = """
            SELECT id, name, description, created_at, updated_at
            FROM vehicle_categories
            WHERE id = ?
            """;

    private static final String INSERT_SQL = """
            INSERT INTO vehicle_categories (name, description)
            VALUES (?, ?)
            """;

    private static final String UPDATE_SQL = """
            UPDATE vehicle_categories
            SET name = ?, description = ?
            WHERE id = ?
            """;

    private static final String DELETE_SQL = """
            DELETE FROM vehicle_categories
            WHERE id = ?
            """;

    @Override
    public List<VehicleCategory> findAll() {
        List<VehicleCategory> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_ALL_SQL);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list vehicle categories", e);
        }
    }

    @Override
    public Optional<VehicleCategory> findById(long id) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_ID_SQL)) {

            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch vehicle category", e);
        }
    }

    @Override
    public long create(VehicleCategory category) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, category.getName());
            stmt.setString(2, category.getDescription());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating category failed: no generated ID returned");
                }
                long id = keys.getLong(1);
                category.setId(id);
                return id;
            }
        } catch (SQLException e) {
            if (JdbcUtil.isDuplicateKey(e)) {
                throw new ConflictException("A vehicle category with that name already exists");
            }
            throw new DataAccessException("Failed to create vehicle category", e);
        }
    }

    @Override
    public boolean update(VehicleCategory category) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(UPDATE_SQL)) {

            stmt.setString(1, category.getName());
            stmt.setString(2, category.getDescription());
            stmt.setLong(3, category.getId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            if (JdbcUtil.isDuplicateKey(e)) {
                throw new ConflictException("A vehicle category with that name already exists");
            }
            throw new DataAccessException("Failed to update vehicle category", e);
        }
    }

    @Override
    public boolean delete(long id) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(DELETE_SQL)) {

            stmt.setLong(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            if (JdbcUtil.isForeignKeyViolation(e)) {
                throw new ConflictException("Cannot delete category while vehicles are assigned to it");
            }
            throw new DataAccessException("Failed to delete vehicle category", e);
        }
    }

    private VehicleCategory mapRow(ResultSet rs) throws SQLException {
        VehicleCategory cat = new VehicleCategory();
        cat.setId(rs.getLong("id"));
        cat.setName(rs.getString("name"));
        cat.setDescription(rs.getString("description"));
        cat.setCreatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at")));
        cat.setUpdatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("updated_at")));
        return cat;
    }
}
