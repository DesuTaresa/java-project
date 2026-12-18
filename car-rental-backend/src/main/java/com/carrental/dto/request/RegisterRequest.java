package com.carrental.dto.request;

import java.time.LocalDate;

/**
 * Request payload for POST /api/auth/register (customer self-registration).
 */
public record RegisterRequest(
        String fullName,
        String email,
        String password,
        String phone,
        String driverLicenseNumber,
        LocalDate licenseExpiryDate,
        String address
) {
}
