package com.carrental.dto.response;

import java.math.BigDecimal;
import java.util.List;

public record DashboardStatsResponse(
        long totalCustomers,
        long totalVehicles,
        long availableVehicles,
        long maintenanceVehicles,
        long retiredVehicles,
        long pendingReservations,
        long approvedReservations,
        long activeRentals,
        long completedRentals,
        BigDecimal totalCompletedRevenue,
        List<ReservationResponse> recentReservations
) {
}
