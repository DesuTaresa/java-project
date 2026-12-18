package com.carrental.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record AvailabilityResponse(
        long vehicleId,
        String vehicleName,
        boolean available,
        String reason,
        LocalDate pickupDate,
        LocalDate returnDate,
        long rentalDays,
        BigDecimal dailyRate,
        BigDecimal estimatedCost
) {
}
