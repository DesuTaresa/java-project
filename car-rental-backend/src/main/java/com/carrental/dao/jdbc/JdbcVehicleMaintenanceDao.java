package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.VehicleMaintenanceDao;
import com.carrental.exception.DataAccessException;
import com.carrental.model.MaintenanceStatus;
import com.carrental.model.VehicleMaintenance;
import com.carrental.util.JdbcUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class JdbcVehicleMaintenanceDao implements VehicleMaintenanceDao {

    private static final String INSERT_SQL = """
            INSERT INTO vehicle_maintenance (
                vehicle_id, reported_by_staff_id, description, start_date, end_date, cost, status
            ) VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String SELECT_BASE = """
            SELECT m.id, m.vehicle_id, CONCAT(v.year, ' ', v.make, ' ', v.model) AS vehicle_name,
                   v.license_plate, m.reported_by_staff_id, m.description,
                   m.start_date, m.end_date, m.cost, m.status, m.created_at, m.updated_at
            FROM vehicle_maintenance m
            INNER JOIN vehicles v ON v.id = m.vehicle_id
            WHERE 1=1
            """;

    @Override
    public long create(Connection conn, VehicleMaintenance m) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, m.getVehicleId());
            stmt.setLong(2, m.getReportedByStaffId());
            stmt.setString(3, m.getDescription());
            stmt.setDate(4, Date.valueOf(m.getStartDate()));
            if (m.getEndDate() == null) {
                stmt.setNull(5, Types.DATE);
            } else {
                stmt.setDate(5, Date.valueOf(m.getEndDate()));
            }
            stmt.setBigDecimal(6, m.getCost());
            stmt.setString(7, m.getStatus().name());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating maintenance log failed: no generated ID returned");
                }
                long id = keys.getLong(1);
                m.setId(id);
                return id;
            }
        }
    }

    @Override
    public List<VehicleMaintenance> findAll(Long vehicleId, MaintenanceStatus status) {
        StringBuilder sql = new StringBuilder(SELECT_BASE);
        List<Object> params = new ArrayList<>();

        if (vehicleId != null) {
            sql.append(" AND m.vehicle_id = ?");
            params.add(vehicleId);
        }
        if (status != null) {
            sql.append(" AND m.status = ?");
            params.add(status.name());
        }
        sql.append(" ORDER BY m.created_at DESC, m.id DESC");

        List<VehicleMaintenance> results = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    VehicleMaintenance m = new VehicleMaintenance();
                    m.setId(rs.getLong("id"));
                    m.setVehicleId(rs.getLong("vehicle_id"));
                    m.setVehicleName(rs.getString("vehicle_name"));
                    m.setLicensePlate(rs.getString("license_plate"));
                    m.setReportedByStaffId(rs.getLong("reported_by_staff_id"));
                    m.setDescription(rs.getString("description"));
                    m.setStartDate(JdbcUtil.toLocalDate(rs.getDate("start_date")));
                    m.setEndDate(JdbcUtil.toLocalDate(rs.getDate("end_date")));
                    m.setCost(rs.getBigDecimal("cost"));
                    m.setStatus(MaintenanceStatus.valueOf(rs.getString("status")));
                    m.setCreatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at")));
                    m.setUpdatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("updated_at")));
                    results.add(m);
                }
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch vehicle maintenance logs", e);
        }
    }
}
