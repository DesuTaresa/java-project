package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.VehicleDao;
import com.carrental.dto.request.VehicleFilter;
import com.carrental.exception.ConflictException;
import com.carrental.exception.DataAccessException;
import com.carrental.model.FuelType;
import com.carrental.model.Transmission;
import com.carrental.model.Vehicle;
import com.carrental.model.VehicleStatus;
import com.carrental.util.JdbcUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public class JdbcVehicleDao implements VehicleDao {

    private static final String BASE_SELECT = """
            SELECT v.id, v.category_id, c.name AS category_name, v.make, v.model, v.year,
                   v.license_plate, v.vin, v.transmission, v.fuel_type, v.seating_capacity,
                   v.daily_rate, v.current_mileage, v.status, v.created_at, v.updated_at,
                   (SELECT vi.image_url FROM vehicle_images vi
                    WHERE vi.vehicle_id = v.id
                    ORDER BY vi.is_primary DESC, vi.id ASC
                    LIMIT 1) AS primary_image_url
            FROM vehicles v
            INNER JOIN vehicle_categories c ON c.id = v.category_id
            """;

    private static final String SELECT_BY_ID_SQL = BASE_SELECT + " WHERE v.id = ?";

    private static final String SELECT_BY_ID_FOR_UPDATE_SQL = """
            SELECT v.id, v.category_id, v.make, v.model, v.year, v.license_plate, v.vin,
                   v.transmission, v.fuel_type, v.seating_capacity, v.daily_rate,
                   v.current_mileage, v.status, v.created_at, v.updated_at
            FROM vehicles v
            WHERE v.id = ?
            FOR UPDATE
            """;

    private static final String INSERT_SQL = """
            INSERT INTO vehicles (
                category_id, make, model, year, license_plate, vin,
                transmission, fuel_type, seating_capacity, daily_rate, current_mileage, status
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_SQL = """
            UPDATE vehicles
            SET category_id = ?, make = ?, model = ?, year = ?, license_plate = ?, vin = ?,
                transmission = ?, fuel_type = ?, seating_capacity = ?, daily_rate = ?, current_mileage = ?
            WHERE id = ?
            """;

    private static final String UPDATE_STATUS_SQL = """
            UPDATE vehicles
            SET status = ?
            WHERE id = ?
            """;

    private static final String UPDATE_MILEAGE_AND_STATUS_SQL = """
            UPDATE vehicles
            SET current_mileage = ?, status = ?
            WHERE id = ?
            """;

    private static final String DELETE_SQL = "DELETE FROM vehicles WHERE id = ?";

    @Override
    public List<Vehicle> findAll(VehicleFilter filter) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (filter != null) {
            if (!filter.includeAllStatuses()) {
                VehicleStatus target = filter.status() == null ? VehicleStatus.AVAILABLE : filter.status();
                sql.append(" AND v.status = ?");
                params.add(target.name());
            }
            if (filter.categoryId() != null) {
                sql.append(" AND v.category_id = ?");
                params.add(filter.categoryId());
            }
            if (filter.transmission() != null) {
                sql.append(" AND v.transmission = ?");
                params.add(filter.transmission().name());
            }
            if (filter.fuelType() != null) {
                sql.append(" AND v.fuel_type = ?");
                params.add(filter.fuelType().name());
            }
            if (filter.minSeats() != null) {
                sql.append(" AND v.seating_capacity >= ?");
                params.add(filter.minSeats());
            }
            if (filter.minRate() != null) {
                sql.append(" AND v.daily_rate >= ?");
                params.add(filter.minRate());
            }
            if (filter.maxRate() != null) {
                sql.append(" AND v.daily_rate <= ?");
                params.add(filter.maxRate());
            }
            if (filter.query() != null && !filter.query().isBlank()) {
                String pattern = "%" + filter.query().trim().toLowerCase(Locale.ROOT) + "%";
                sql.append(" AND (LOWER(v.make) LIKE ? OR LOWER(v.model) LIKE ? OR LOWER(v.license_plate) LIKE ?)");
                params.add(pattern);
                params.add(pattern);
                params.add(pattern);
            }
            if (filter.pickupDate() != null && filter.returnDate() != null) {
                // Exclude vehicles with overlapping blocking reservations
                sql.append("""
                         AND NOT EXISTS (
                             SELECT 1 FROM reservations r
                             WHERE r.vehicle_id = v.id
                               AND r.status IN ('PENDING', 'APPROVED', 'ACTIVE')
                               AND r.pickup_date < ?
                               AND r.return_date > ?
                         )
                        """);
                params.add(Date.valueOf(filter.returnDate()));
                params.add(Date.valueOf(filter.pickupDate()));
            }
        }

        sql.append(" ORDER BY v.daily_rate ASC, v.make ASC, v.model ASC");

        List<Vehicle> vehicles = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    vehicles.add(mapRow(rs));
                }
            }
            return vehicles;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to search vehicles", e);
        }
    }

    @Override
    public Optional<Vehicle> findById(long id) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_ID_SQL)) {

            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch vehicle", e);
        }
    }

    @Override
    public Optional<Vehicle> findByIdForUpdate(Connection conn, long id) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(SELECT_BY_ID_FOR_UPDATE_SQL)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Vehicle v = new Vehicle();
                v.setId(rs.getLong("id"));
                v.setCategoryId(rs.getLong("category_id"));
                v.setMake(rs.getString("make"));
                v.setModel(rs.getString("model"));
                v.setYear(rs.getInt("year"));
                v.setLicensePlate(rs.getString("license_plate"));
                v.setVin(rs.getString("vin"));
                v.setTransmission(Transmission.valueOf(rs.getString("transmission")));
                v.setFuelType(FuelType.valueOf(rs.getString("fuel_type")));
                v.setSeatingCapacity(rs.getInt("seating_capacity"));
                v.setDailyRate(rs.getBigDecimal("daily_rate"));
                v.setCurrentMileage(rs.getInt("current_mileage"));
                v.setStatus(VehicleStatus.valueOf(rs.getString("status")));
                v.setCreatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at")));
                v.setUpdatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("updated_at")));
                return Optional.of(v);
            }
        }
    }

    @Override
    public long create(Vehicle vehicle) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setLong(1, vehicle.getCategoryId());
            stmt.setString(2, vehicle.getMake());
            stmt.setString(3, vehicle.getModel());
            stmt.setInt(4, vehicle.getYear());
            stmt.setString(5, vehicle.getLicensePlate());
            stmt.setString(6, vehicle.getVin());
            stmt.setString(7, vehicle.getTransmission().name());
            stmt.setString(8, vehicle.getFuelType().name());
            stmt.setInt(9, vehicle.getSeatingCapacity());
            stmt.setBigDecimal(10, vehicle.getDailyRate());
            stmt.setInt(11, vehicle.getCurrentMileage());
            stmt.setString(12, vehicle.getStatus().name());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating vehicle failed: no generated ID returned");
                }
                long id = keys.getLong(1);
                vehicle.setId(id);
                return id;
            }
        } catch (SQLException e) {
            if (JdbcUtil.isDuplicateKey(e)) {
                throw new ConflictException(resolveDuplicateMessage(e));
            }
            throw new DataAccessException("Failed to create vehicle", e);
        }
    }

    @Override
    public boolean update(Vehicle vehicle) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(UPDATE_SQL)) {

            stmt.setLong(1, vehicle.getCategoryId());
            stmt.setString(2, vehicle.getMake());
            stmt.setString(3, vehicle.getModel());
            stmt.setInt(4, vehicle.getYear());
            stmt.setString(5, vehicle.getLicensePlate());
            stmt.setString(6, vehicle.getVin());
            stmt.setString(7, vehicle.getTransmission().name());
            stmt.setString(8, vehicle.getFuelType().name());
            stmt.setInt(9, vehicle.getSeatingCapacity());
            stmt.setBigDecimal(10, vehicle.getDailyRate());
            stmt.setInt(11, vehicle.getCurrentMileage());
            stmt.setLong(12, vehicle.getId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            if (JdbcUtil.isDuplicateKey(e)) {
                throw new ConflictException(resolveDuplicateMessage(e));
            }
            throw new DataAccessException("Failed to update vehicle", e);
        }
    }

    @Override
    public boolean updateStatus(long id, VehicleStatus status) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(UPDATE_STATUS_SQL)) {

            stmt.setString(1, status.name());
            stmt.setLong(2, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to update vehicle status", e);
        }
    }

    @Override
    public void updateMileageAndStatus(Connection conn, long id, int mileage, VehicleStatus status) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(UPDATE_MILEAGE_AND_STATUS_SQL)) {
            stmt.setInt(1, mileage);
            stmt.setString(2, status.name());
            stmt.setLong(3, id);
            stmt.executeUpdate();
        }
    }

    @Override
    public boolean deleteHard(long id) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(DELETE_SQL)) {

            stmt.setLong(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            if (JdbcUtil.isForeignKeyViolation(e)) {
                throw new ConflictException("Vehicle has existing reservation or maintenance history");
            }
            throw new DataAccessException("Failed to delete vehicle", e);
        }
    }

    private Vehicle mapRow(ResultSet rs) throws SQLException {
        Vehicle v = new Vehicle();
        v.setId(rs.getLong("id"));
        v.setCategoryId(rs.getLong("category_id"));
        v.setCategoryName(rs.getString("category_name"));
        v.setMake(rs.getString("make"));
        v.setModel(rs.getString("model"));
        v.setYear(rs.getInt("year"));
        v.setLicensePlate(rs.getString("license_plate"));
        v.setVin(rs.getString("vin"));
        v.setTransmission(Transmission.valueOf(rs.getString("transmission")));
        v.setFuelType(FuelType.valueOf(rs.getString("fuel_type")));
        v.setSeatingCapacity(rs.getInt("seating_capacity"));
        v.setDailyRate(rs.getBigDecimal("daily_rate"));
        v.setCurrentMileage(rs.getInt("current_mileage"));
        v.setStatus(VehicleStatus.valueOf(rs.getString("status")));
        v.setPrimaryImageUrl(rs.getString("primary_image_url"));
        v.setCreatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at")));
        v.setUpdatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("updated_at")));
        return v;
    }

    private String resolveDuplicateMessage(SQLException e) {
        String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase(Locale.ROOT);
        if (msg.contains("license_plate")) {
            return "A vehicle with that license plate already exists";
        }
        if (msg.contains("vin")) {
            return "A vehicle with that VIN already exists";
        }
        return "A vehicle with those unique details already exists";
    }
}
