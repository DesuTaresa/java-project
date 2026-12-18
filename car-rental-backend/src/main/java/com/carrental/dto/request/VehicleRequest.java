package com.carrental.dto.request;

import com.carrental.model.FuelType;
import com.carrental.model.Transmission;

import java.math.BigDecimal;

public record VehicleRequest(
        Long categoryId,
        String make,
        String model,
        Integer year,
        String licensePlate,
        String vin,
        Transmission transmission,
        FuelType fuelType,
        Integer seatingCapacity,
        BigDecimal dailyRate,
        Integer currentMileage
) {
}
