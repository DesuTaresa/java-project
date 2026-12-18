package com.carrental.dto.response;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record StaffSummaryResponse(
        long staffId,
        long userId,
        String fullName,
        String email,
        String phone,
        boolean active,
        String employeeCode,
        String branchLocation,
        LocalDate hireDate,
        LocalDateTime createdAt
) {
}
