package com.carrental.dto.request;

import com.carrental.model.FuelType;
import com.carrental.model.Transmission;
import com.carrental.model.VehicleStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Dynamic filter criteria for GET /api/vehicles.
 */
public record VehicleFilter(
        String query,
        Long categoryId,
        Transmission transmission,
        FuelType fuelType,
        Integer minSeats,
        BigDecimal minRate,
        BigDecimal maxRate,
        VehicleStatus status,
        boolean includeAllStatuses,
        LocalDate pickupDate,
        LocalDate returnDate
) {
}
