package com.carrental.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record CustomerSummaryResponse(
        long customerId,
        long userId,
        String fullName,
        String email,
        String phone,
        boolean active,
        String driverLicenseNumber,
        LocalDate licenseExpiryDate,
        String address,
        LocalDateTime createdAt
) {
}
