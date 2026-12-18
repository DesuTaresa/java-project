package com.carrental.dto.request;

public record VehicleImageRequest(
        String imageUrl,
        boolean isPrimary
) {
}
