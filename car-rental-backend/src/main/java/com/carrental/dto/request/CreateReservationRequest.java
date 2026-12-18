package com.carrental.dto.request;

import java.time.LocalDate;

public record CreateReservationRequest(
        Long vehicleId,
        LocalDate pickupDate,
        LocalDate returnDate,
        String notes
) {
}
