package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.VehicleImageDao;
import com.carrental.exception.DataAccessException;
import com.carrental.model.VehicleImage;
import com.carrental.util.JdbcUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class JdbcVehicleImageDao implements VehicleImageDao {

    private static final String SELECT_BY_VEHICLE_SQL = """
            SELECT id, vehicle_id, image_url, is_primary, created_at
            FROM vehicle_images
            WHERE vehicle_id = ?
            ORDER BY is_primary DESC, id ASC
            """;

    private static final String CLEAR_PRIMARY_SQL = """
            UPDATE vehicle_images
            SET is_primary = FALSE
            WHERE vehicle_id = ?
            """;

    private static final String INSERT_SQL = """
            INSERT INTO vehicle_images (vehicle_id, image_url, is_primary)
            VALUES (?, ?, ?)
            """;

    private static final String DELETE_SQL = """
            DELETE FROM vehicle_images
            WHERE id = ? AND vehicle_id = ?
            """;

    @Override
    public List<VehicleImage> findByVehicleId(long vehicleId) {
        List<VehicleImage> images = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_VEHICLE_SQL)) {

            stmt.setLong(1, vehicleId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    VehicleImage img = new VehicleImage();
                    img.setId(rs.getLong("id"));
                    img.setVehicleId(rs.getLong("vehicle_id"));
                    img.setImageUrl(rs.getString("image_url"));
                    img.setPrimary(rs.getBoolean("is_primary"));
                    img.setCreatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at")));
                    images.add(img);
                }
            }
            return images;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch vehicle images", e);
        }
    }

    @Override
    public void clearPrimaryFlags(Connection conn, long vehicleId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(CLEAR_PRIMARY_SQL)) {
            stmt.setLong(1, vehicleId);
            stmt.executeUpdate();
        }
    }

    @Override
    public long create(Connection conn, VehicleImage image) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, image.getVehicleId());
            stmt.setString(2, image.getImageUrl());
            stmt.setBoolean(3, image.isPrimary());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating vehicle image failed: no generated ID returned");
                }
                long id = keys.getLong(1);
                image.setId(id);
                return id;
            }
        }
    }

    @Override
    public boolean delete(long vehicleId, long imageId) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(DELETE_SQL)) {

            stmt.setLong(1, imageId);
            stmt.setLong(2, vehicleId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to delete vehicle image", e);
        }
    }
}
