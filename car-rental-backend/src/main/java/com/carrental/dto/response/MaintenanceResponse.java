package com.carrental.dto.response;

import com.carrental.model.MaintenanceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MaintenanceResponse(
        long id,
        long vehicleId,
        String vehicleName,
        String licensePlate,
        long reportedByStaffId,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal cost,
        MaintenanceStatus status
) {
}
