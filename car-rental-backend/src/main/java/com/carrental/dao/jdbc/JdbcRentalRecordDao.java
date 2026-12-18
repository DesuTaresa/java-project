package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.RentalRecordDao;
import com.carrental.exception.DataAccessException;
import com.carrental.model.RentalRecord;
import com.carrental.model.RentalStatus;
import com.carrental.util.JdbcUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcRentalRecordDao implements RentalRecordDao {

    private static final String BASE_SELECT = """
            SELECT rr.id, rr.reservation_id, r.customer_id, u.full_name AS customer_name,
                   r.vehicle_id, v.make AS vehicle_make, v.model AS vehicle_model,
                   v.year AS vehicle_year, v.license_plate,
                   r.pickup_date AS scheduled_pickup_date, r.return_date AS scheduled_return_date,
                   r.daily_rate_snapshot, r.total_estimated_cost,
                   rr.pickup_staff_id, rr.return_staff_id,
                   rr.actual_pickup_time, rr.actual_return_time,
                   rr.pickup_mileage, rr.return_mileage,
                   rr.pickup_condition_notes, rr.return_condition_notes,
                   rr.late_fee, rr.damage_fee, rr.final_total_cost,
                   rr.status, rr.created_at, rr.updated_at
            FROM rental_records rr
            INNER JOIN reservations r ON r.id = rr.reservation_id
            INNER JOIN customers c ON c.id = r.customer_id
            INNER JOIN users u ON u.id = c.user_id
            INNER JOIN vehicles v ON v.id = r.vehicle_id
            """;

    private static final String SELECT_BY_ID_SQL = BASE_SELECT + " WHERE rr.id = ?";

    private static final String SELECT_BY_ID_FOR_UPDATE_SQL = """
            SELECT id, reservation_id, pickup_staff_id, return_staff_id,
                   actual_pickup_time, actual_return_time,
                   pickup_mileage, return_mileage,
                   pickup_condition_notes, return_condition_notes,
                   late_fee, damage_fee, final_total_cost, status
            FROM rental_records
            WHERE id = ?
            FOR UPDATE
            """;

    private static final String SELECT_BY_RESERVATION_SQL = """
            SELECT id, reservation_id, pickup_staff_id, return_staff_id,
                   actual_pickup_time, actual_return_time,
                   pickup_mileage, return_mileage,
                   pickup_condition_notes, return_condition_notes,
                   late_fee, damage_fee, final_total_cost, status
            FROM rental_records
            WHERE reservation_id = ?
            """;

    private static final String INSERT_SQL = """
            INSERT INTO rental_records (
                reservation_id, pickup_staff_id, actual_pickup_time,
                pickup_mileage, pickup_condition_notes, late_fee, damage_fee, status
            ) VALUES (?, ?, ?, ?, ?, 0.00, 0.00, ?)
            """;

    private static final String COMPLETE_RETURN_SQL = """
            UPDATE rental_records
            SET return_staff_id = ?,
                actual_return_time = ?,
                return_mileage = ?,
                return_condition_notes = ?,
                late_fee = ?,
                damage_fee = ?,
                final_total_cost = ?,
                status = ?
            WHERE id = ?
            """;

    @Override
    public long create(Connection conn, RentalRecord rr) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, rr.getReservationId());
            stmt.setLong(2, rr.getPickupStaffId());
            stmt.setTimestamp(3, Timestamp.valueOf(rr.getActualPickupTime()));
            stmt.setInt(4, rr.getPickupMileage());
            stmt.setString(5, rr.getPickupConditionNotes());
            stmt.setString(6, rr.getStatus().name());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating rental record failed: no generated ID returned");
                }
                long id = keys.getLong(1);
                rr.setId(id);
                return id;
            }
        }
    }

    @Override
    public Optional<RentalRecord> findById(long id) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_ID_SQL)) {

            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapJoinedRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch rental record", e);
        }
    }

    @Override
    public Optional<RentalRecord> findByIdForUpdate(Connection conn, long id) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(SELECT_BY_ID_FOR_UPDATE_SQL)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapCoreRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public Optional<RentalRecord> findByReservationId(Connection conn, long reservationId) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(SELECT_BY_RESERVATION_SQL)) {
            stmt.setLong(1, reservationId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapCoreRow(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public void completeReturn(Connection conn, RentalRecord rr) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(COMPLETE_RETURN_SQL)) {
            if (rr.getReturnStaffId() == null) {
                stmt.setNull(1, Types.BIGINT);
            } else {
                stmt.setLong(1, rr.getReturnStaffId());
            }
            stmt.setTimestamp(2, Timestamp.valueOf(rr.getActualReturnTime()));
            stmt.setInt(3, rr.getReturnMileage());
            stmt.setString(4, rr.getReturnConditionNotes());
            stmt.setBigDecimal(5, rr.getLateFee());
            stmt.setBigDecimal(6, rr.getDamageFee());
            stmt.setBigDecimal(7, rr.getFinalTotalCost());
            stmt.setString(8, rr.getStatus().name());
            stmt.setLong(9, rr.getId());
            stmt.executeUpdate();
        }
    }

    @Override
    public List<RentalRecord> findAll(RentalStatus status) {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        if (status != null) {
            sql.append(" WHERE rr.status = ?");
        }
        sql.append(" ORDER BY rr.actual_pickup_time DESC, rr.id DESC");

        List<RentalRecord> results = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            if (status != null) {
                stmt.setString(1, status.name());
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    results.add(mapJoinedRow(rs));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list rental records", e);
        }
    }

    @Override
    public List<RentalRecord> findByCustomerId(long customerId) {
        String sql = BASE_SELECT + " WHERE r.customer_id = ? ORDER BY rr.actual_pickup_time DESC, rr.id DESC";
        List<RentalRecord> results = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, customerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    results.add(mapJoinedRow(rs));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch customer rental history", e);
        }
    }

    private RentalRecord mapCoreRow(ResultSet rs) throws SQLException {
        RentalRecord rr = new RentalRecord();
        rr.setId(rs.getLong("id"));
        rr.setReservationId(rs.getLong("reservation_id"));
        rr.setPickupStaffId(rs.getLong("pickup_staff_id"));
        long returnStaff = rs.getLong("return_staff_id");
        rr.setReturnStaffId(rs.wasNull() ? null : returnStaff);
        rr.setActualPickupTime(JdbcUtil.toLocalDateTime(rs.getTimestamp("actual_pickup_time")));
        rr.setActualReturnTime(JdbcUtil.toLocalDateTime(rs.getTimestamp("actual_return_time")));
        rr.setPickupMileage(rs.getInt("pickup_mileage"));
        int retMiles = rs.getInt("return_mileage");
        rr.setReturnMileage(rs.wasNull() ? null : retMiles);
        rr.setPickupConditionNotes(rs.getString("pickup_condition_notes"));
        rr.setReturnConditionNotes(rs.getString("return_condition_notes"));
        rr.setLateFee(rs.getBigDecimal("late_fee"));
        rr.setDamageFee(rs.getBigDecimal("damage_fee"));
        rr.setFinalTotalCost(rs.getBigDecimal("final_total_cost"));
        rr.setStatus(RentalStatus.valueOf(rs.getString("status")));
        return rr;
    }

    private RentalRecord mapJoinedRow(ResultSet rs) throws SQLException {
        RentalRecord rr = mapCoreRow(rs);
        rr.setCustomerId(rs.getLong("customer_id"));
        rr.setCustomerName(rs.getString("customer_name"));
        rr.setVehicleId(rs.getLong("vehicle_id"));
        rr.setVehicleMake(rs.getString("vehicle_make"));
        rr.setVehicleModel(rs.getString("vehicle_model"));
        rr.setVehicleYear(rs.getInt("vehicle_year"));
        rr.setLicensePlate(rs.getString("license_plate"));
        rr.setScheduledPickupDate(JdbcUtil.toLocalDate(rs.getDate("scheduled_pickup_date")));
        rr.setScheduledReturnDate(JdbcUtil.toLocalDate(rs.getDate("scheduled_return_date")));
        rr.setDailyRateSnapshot(rs.getBigDecimal("daily_rate_snapshot"));
        rr.setTotalEstimatedCost(rs.getBigDecimal("total_estimated_cost"));
        rr.setCreatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at")));
        rr.setUpdatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("updated_at")));
        return rr;
    }
}
