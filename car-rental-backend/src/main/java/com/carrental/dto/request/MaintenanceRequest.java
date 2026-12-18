package com.carrental.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

public record MaintenanceRequest(
        Long vehicleId,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal cost
) {
}
