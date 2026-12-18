package com.carrental.dto.response;

import com.carrental.model.RoleName;

import java.time.LocalDate;

/**
 * Safe user representation returned by auth endpoints (never exposes passwordHash).
 */
public record AuthUserResponse(
        long id,
        String email,
        String fullName,
        String phone,
        RoleName role,
        boolean active,
        Long customerId,
        String driverLicenseNumber,
        LocalDate licenseExpiryDate,
        String address,
        Long staffId,
        String employeeCode,
        String branchLocation
) {
}
