package com.carrental.dto.request;

import java.time.LocalDate;

public record CreateStaffRequest(
        String fullName,
        String email,
        String password,
        String phone,
        String employeeCode,
        String branchLocation,
        LocalDate hireDate
) {
}
