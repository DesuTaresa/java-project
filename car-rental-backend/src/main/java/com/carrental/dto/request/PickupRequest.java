package com.carrental.dto.request;

public record PickupRequest(
        Long reservationId,
        Integer pickupMileage,
        String pickupConditionNotes
) {
}
