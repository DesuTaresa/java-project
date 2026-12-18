package com.carrental.dto.request;

import java.time.LocalDate;

public record UpdateProfileRequest(
        String fullName,
        String phone,
        String driverLicenseNumber,
        LocalDate licenseExpiryDate,
        String address
) {
}
