package com.carrental.dto.response;

public record VehicleImageResponse(
        long id,
        long vehicleId,
        String imageUrl,
        boolean isPrimary
) {
}
