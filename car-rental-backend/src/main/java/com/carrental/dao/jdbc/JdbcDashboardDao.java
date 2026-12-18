package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.DashboardDao;
import com.carrental.dto.response.DashboardStatsResponse;
import com.carrental.dto.response.ReservationResponse;
import com.carrental.exception.DataAccessException;
import com.carrental.model.ReservationStatus;
import com.carrental.util.JdbcUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

/**
 * Computes admin dashboard KPIs via aggregate SQL (revenue derived from completed rental_records).
 */
public class JdbcDashboardDao implements DashboardDao {

    private static final String KPI_SQL = """
            SELECT
                (SELECT COUNT(*) FROM customers) AS total_customers,
                (SELECT COUNT(*) FROM vehicles) AS total_vehicles,
                (SELECT COUNT(*) FROM vehicles WHERE status = 'AVAILABLE') AS available_vehicles,
                (SELECT COUNT(*) FROM vehicles WHERE status = 'MAINTENANCE') AS maintenance_vehicles,
                (SELECT COUNT(*) FROM vehicles WHERE status = 'RETIRED') AS retired_vehicles,
                (SELECT COUNT(*) FROM reservations WHERE status = 'PENDING') AS pending_reservations,
                (SELECT COUNT(*) FROM reservations WHERE status = 'APPROVED') AS approved_reservations,
                (SELECT COUNT(*) FROM rental_records WHERE status IN ('ACTIVE', 'OVERDUE')) AS active_rentals,
                (SELECT COUNT(*) FROM rental_records WHERE status = 'COMPLETED') AS completed_rentals,
                (SELECT COALESCE(SUM(final_total_cost), 0.00) FROM rental_records WHERE status = 'COMPLETED') AS completed_revenue
            """;

    private static final String RECENT_RESERVATIONS_SQL = """
            SELECT r.id, r.customer_id, u.full_name AS customer_name, u.email AS customer_email,
                   r.vehicle_id, CONCAT(v.year, ' ', v.make, ' ', v.model) AS vehicle_name,
                   v.license_plate, r.reviewed_by_staff_id, r.pickup_date, r.return_date,
                   r.daily_rate_snapshot, r.total_estimated_cost,
                   r.status, r.rejection_reason, r.notes, r.created_at
            FROM reservations r
            INNER JOIN customers c ON c.id = r.customer_id
            INNER JOIN users u ON u.id = c.user_id
            INNER JOIN vehicles v ON v.id = r.vehicle_id
            ORDER BY r.created_at DESC, r.id DESC
            LIMIT 5
            """;

    @Override
    public DashboardStatsResponse fetchStats() {
        try (Connection conn = DatabaseConfig.getConnection()) {
            long totalCustomers = 0;
            long totalVehicles = 0;
            long availableVehicles = 0;
            long maintenanceVehicles = 0;
            long retiredVehicles = 0;
            long pendingReservations = 0;
            long approvedReservations = 0;
            long activeRentals = 0;
            long completedRentals = 0;
            BigDecimal revenue = BigDecimal.ZERO;

            try (PreparedStatement stmt = conn.prepareStatement(KPI_SQL);
                 ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    totalCustomers = rs.getLong("total_customers");
                    totalVehicles = rs.getLong("total_vehicles");
                    availableVehicles = rs.getLong("available_vehicles");
                    maintenanceVehicles = rs.getLong("maintenance_vehicles");
                    retiredVehicles = rs.getLong("retired_vehicles");
                    pendingReservations = rs.getLong("pending_reservations");
                    approvedReservations = rs.getLong("approved_reservations");
                    activeRentals = rs.getLong("active_rentals");
                    completedRentals = rs.getLong("completed_rentals");
                    revenue = rs.getBigDecimal("completed_revenue");
                }
            }

            List<ReservationResponse> recent = new ArrayList<>();
            try (PreparedStatement stmt = conn.prepareStatement(RECENT_RESERVATIONS_SQL);
                 ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    LocalDate pickup = JdbcUtil.toLocalDate(rs.getDate("pickup_date"));
                    LocalDate ret = JdbcUtil.toLocalDate(rs.getDate("return_date"));
                    long staffId = rs.getLong("reviewed_by_staff_id");
                    Long reviewer = rs.wasNull() ? null : staffId;
                    recent.add(new ReservationResponse(
                            rs.getLong("id"),
                            rs.getLong("customer_id"),
                            rs.getString("customer_name"),
                            rs.getString("customer_email"),
                            rs.getLong("vehicle_id"),
                            rs.getString("vehicle_name"),
                            rs.getString("license_plate"),
                            reviewer,
                            pickup,
                            ret,
                            ChronoUnit.DAYS.between(pickup, ret),
                            rs.getBigDecimal("daily_rate_snapshot"),
                            rs.getBigDecimal("total_estimated_cost"),
                            ReservationStatus.valueOf(rs.getString("status")),
                            rs.getString("rejection_reason"),
                            rs.getString("notes"),
                            JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at"))
                    ));
                }
            }

            return new DashboardStatsResponse(
                    totalCustomers,
                    totalVehicles,
                    availableVehicles,
                    maintenanceVehicles,
                    retiredVehicles,
                    pendingReservations,
                    approvedReservations,
                    activeRentals,
                    completedRentals,
                    revenue,
                    recent
            );
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch dashboard statistics", e);
        }
    }
}
