package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.ReservationDao;
import com.carrental.exception.DataAccessException;
import com.carrental.model.Reservation;
import com.carrental.model.ReservationStatus;
import com.carrental.util.JdbcUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcReservationDao implements ReservationDao {

    private static final String BASE_SELECT = """
            SELECT r.id, r.customer_id, u.full_name AS customer_name, u.email AS customer_email,
                   r.vehicle_id, v.make AS vehicle_make, v.model AS vehicle_model,
                   v.year AS vehicle_year, v.license_plate,
                   r.reviewed_by_staff_id, r.pickup_date, r.return_date,
                   r.daily_rate_snapshot, r.total_estimated_cost,
                   r.status, r.rejection_reason, r.notes, r.created_at, r.updated_at
            FROM reservations r
            INNER JOIN customers c ON c.id = r.customer_id
            INNER JOIN users u ON u.id = c.user_id
            INNER JOIN vehicles v ON v.id = r.vehicle_id
            """;

    private static final String SELECT_BY_ID_SQL = BASE_SELECT + " WHERE r.id = ?";

    private static final String SELECT_BY_ID_FOR_UPDATE_SQL = """
            SELECT id, customer_id, vehicle_id, reviewed_by_staff_id,
                   pickup_date, return_date, daily_rate_snapshot, total_estimated_cost,
                   status, rejection_reason, notes, created_at, updated_at
            FROM reservations
            WHERE id = ?
            FOR UPDATE
            """;

    private static final String SELECT_BY_CUSTOMER_SQL =
            BASE_SELECT + " WHERE r.customer_id = ? ORDER BY r.created_at DESC, r.id DESC";

    private static final String INSERT_SQL = """
            INSERT INTO reservations (
                customer_id, vehicle_id, pickup_date, return_date,
                daily_rate_snapshot, total_estimated_cost, status, notes
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String UPDATE_STATUS_SQL = """
            UPDATE reservations
            SET status = ?,
                reviewed_by_staff_id = ?,
                rejection_reason = ?
            WHERE id = ?
            """;

    @Override
    public boolean hasOverlappingBlocking(long vehicleId, LocalDate pickupDate, LocalDate returnDate) {
        try (Connection conn = DatabaseConfig.getConnection()) {
            return hasOverlapping(conn, vehicleId, pickupDate, returnDate, false, null);
        } catch (SQLException e) {
            throw new DataAccessException("Failed to check reservation availability", e);
        }
    }

    @Override
    public boolean hasOverlapping(
            Connection conn,
            long vehicleId,
            LocalDate pickupDate,
            LocalDate returnDate,
            boolean approvedAndActiveOnly,
            Long excludeReservationId
    ) throws SQLException {
        String statuses = approvedAndActiveOnly
                ? "('APPROVED', 'ACTIVE')"
                : "('PENDING', 'APPROVED', 'ACTIVE')";

        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*)
                FROM reservations
                WHERE vehicle_id = ?
                  AND status IN """).append(" ").append(statuses).append("""
                  AND pickup_date < ?
                  AND return_date > ?
                """);

        if (excludeReservationId != null) {
            sql.append(" AND id <> ?");
        }

        try (PreparedStatement stmt = conn.prepareStatement(sql.toString())) {
            stmt.setLong(1, vehicleId);
            stmt.setDate(2, Date.valueOf(returnDate));
            stmt.setDate(3, Date.valueOf(pickupDate));
            if (excludeReservationId != null) {
                stmt.setLong(4, excludeReservationId);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() && rs.getLong(1) > 0;
            }
        }
    }

    @Override
    public long create(Connection conn, Reservation r) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, r.getCustomerId());
            stmt.setLong(2, r.getVehicleId());
            stmt.setDate(3, Date.valueOf(r.getPickupDate()));
            stmt.setDate(4, Date.valueOf(r.getReturnDate()));
            stmt.setBigDecimal(5, r.getDailyRateSnapshot());
            stmt.setBigDecimal(6, r.getTotalEstimatedCost());
            stmt.setString(7, r.getStatus().name());
            stmt.setString(8, r.getNotes());
            stmt.executeUpdate();

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating reservation failed: no generated ID returned");
                }
                long id = keys.getLong(1);
                r.setId(id);
                return id;
            }
        }
    }

    @Override
    public Optional<Reservation> findById(long id) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_ID_SQL)) {

            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapJoinedRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch reservation", e);
        }
    }

    @Override
    public Optional<Reservation> findByIdForUpdate(Connection conn, long id) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(SELECT_BY_ID_FOR_UPDATE_SQL)) {
            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    return Optional.empty();
                }
                Reservation r = new Reservation();
                r.setId(rs.getLong("id"));
                r.setCustomerId(rs.getLong("customer_id"));
                r.setVehicleId(rs.getLong("vehicle_id"));
                long staffId = rs.getLong("reviewed_by_staff_id");
                r.setReviewedByStaffId(rs.wasNull() ? null : staffId);
                r.setPickupDate(JdbcUtil.toLocalDate(rs.getDate("pickup_date")));
                r.setReturnDate(JdbcUtil.toLocalDate(rs.getDate("return_date")));
                r.setDailyRateSnapshot(rs.getBigDecimal("daily_rate_snapshot"));
                r.setTotalEstimatedCost(rs.getBigDecimal("total_estimated_cost"));
                r.setStatus(ReservationStatus.valueOf(rs.getString("status")));
                r.setRejectionReason(rs.getString("rejection_reason"));
                r.setNotes(rs.getString("notes"));
                r.setCreatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at")));
                r.setUpdatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("updated_at")));
                return Optional.of(r);
            }
        }
    }

    @Override
    public List<Reservation> findByCustomerId(long customerId) {
        List<Reservation> results = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_CUSTOMER_SQL)) {

            stmt.setLong(1, customerId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    results.add(mapJoinedRow(rs));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch customer reservations", e);
        }
    }

    @Override
    public List<Reservation> findAll(ReservationStatus status, LocalDate fromDate, LocalDate toDate) {
        StringBuilder sql = new StringBuilder(BASE_SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (status != null) {
            sql.append(" AND r.status = ?");
            params.add(status.name());
        }
        if (fromDate != null) {
            sql.append(" AND r.return_date >= ?");
            params.add(Date.valueOf(fromDate));
        }
        if (toDate != null) {
            sql.append(" AND r.pickup_date <= ?");
            params.add(Date.valueOf(toDate));
        }

        sql.append(" ORDER BY r.created_at DESC, r.id DESC");

        List<Reservation> results = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                stmt.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    results.add(mapJoinedRow(rs));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list reservations", e);
        }
    }

    @Override
    public void updateStatus(
            Connection conn,
            long id,
            ReservationStatus status,
            Long reviewedByStaffId,
            String rejectionReason
    ) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(UPDATE_STATUS_SQL)) {
            stmt.setString(1, status.name());
            if (reviewedByStaffId == null) {
                stmt.setNull(2, Types.BIGINT);
            } else {
                stmt.setLong(2, reviewedByStaffId);
            }
            if (rejectionReason == null) {
                stmt.setNull(3, Types.VARCHAR);
            } else {
                stmt.setString(3, rejectionReason);
            }
            stmt.setLong(4, id);
            stmt.executeUpdate();
        }
    }

    private Reservation mapJoinedRow(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setId(rs.getLong("id"));
        r.setCustomerId(rs.getLong("customer_id"));
        r.setCustomerName(rs.getString("customer_name"));
        r.setCustomerEmail(rs.getString("customer_email"));
        r.setVehicleId(rs.getLong("vehicle_id"));
        r.setVehicleMake(rs.getString("vehicle_make"));
        r.setVehicleModel(rs.getString("vehicle_model"));
        r.setVehicleYear(rs.getInt("vehicle_year"));
        r.setLicensePlate(rs.getString("license_plate"));
        long staffId = rs.getLong("reviewed_by_staff_id");
        r.setReviewedByStaffId(rs.wasNull() ? null : staffId);
        r.setPickupDate(JdbcUtil.toLocalDate(rs.getDate("pickup_date")));
        r.setReturnDate(JdbcUtil.toLocalDate(rs.getDate("return_date")));
        r.setDailyRateSnapshot(rs.getBigDecimal("daily_rate_snapshot"));
        r.setTotalEstimatedCost(rs.getBigDecimal("total_estimated_cost"));
        r.setStatus(ReservationStatus.valueOf(rs.getString("status")));
        r.setRejectionReason(rs.getString("rejection_reason"));
        r.setNotes(rs.getString("notes"));
        r.setCreatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at")));
        r.setUpdatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("updated_at")));
        return r;
    }
}
