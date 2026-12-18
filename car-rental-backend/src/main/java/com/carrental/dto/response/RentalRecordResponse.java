package com.carrental.dto.response;

import com.carrental.model.RentalStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record RentalRecordResponse(
        long id,
        long reservationId,
        long customerId,
        String customerName,
        long vehicleId,
        String vehicleName,
        String licensePlate,
        LocalDate scheduledPickupDate,
        LocalDate scheduledReturnDate,
        long pickupStaffId,
        Long returnStaffId,
        LocalDateTime actualPickupTime,
        LocalDateTime actualReturnTime,
        int pickupMileage,
        Integer returnMileage,
        String pickupConditionNotes,
        String returnConditionNotes,
        BigDecimal baseEstimatedCost,
        BigDecimal lateFee,
        BigDecimal damageFee,
        BigDecimal finalTotalCost,
        RentalStatus status
) {
}
