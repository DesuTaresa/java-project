package com.carrental.dto.response;

import com.carrental.model.ReservationStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record ReservationResponse(
        long id,
        long customerId,
        String customerName,
        String customerEmail,
        long vehicleId,
        String vehicleName,
        String licensePlate,
        Long reviewedByStaffId,
        LocalDate pickupDate,
        LocalDate returnDate,
        long rentalDays,
        BigDecimal dailyRateSnapshot,
        BigDecimal totalEstimatedCost,
        ReservationStatus status,
        String rejectionReason,
        String notes,
        LocalDateTime createdAt
) {
}
