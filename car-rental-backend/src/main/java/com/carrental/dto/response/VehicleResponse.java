package com.carrental.dto.response;

import com.carrental.model.FuelType;
import com.carrental.model.Transmission;
import com.carrental.model.VehicleStatus;

import java.math.BigDecimal;
import java.util.List;

public record VehicleResponse(
        long id,
        long categoryId,
        String categoryName,
        String make,
        String model,
        int year,
        String licensePlate,
        String vin,
        Transmission transmission,
        FuelType fuelType,
        int seatingCapacity,
        BigDecimal dailyRate,
        int currentMileage,
        VehicleStatus status,
        String primaryImageUrl,
        List<VehicleImageResponse> images
) {
}
