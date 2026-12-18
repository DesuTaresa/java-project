package com.carrental.util;

import com.carrental.dto.response.ApiResponse;
import com.carrental.exception.ValidationException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class CoreUtilitiesTest {

    @Test
    void passwordHashAndVerifyShouldSucceedForMatchingPassword() {
        String hash = PasswordUtil.hash("SecretPass123!");
        assertNotEquals("SecretPass123!", hash);
        assertTrue(PasswordUtil.verify("SecretPass123!", hash));
        assertFalse(PasswordUtil.verify("WrongPass", hash));
        assertFalse(PasswordUtil.verify("SecretPass123!", null));
    }

    @Test
    void validationUtilShouldCollectMultipleFieldErrors() {
        ValidationException ex = assertThrows(ValidationException.class, () ->
                ValidationUtil.validator()
                        .email("email", "not-an-email")
                        .positive("dailyRate", new BigDecimal("-10.00"), "Rate must be positive")
                        .dateRange("pickupDate", LocalDate.of(2026, 12, 25),
                                "returnDate", LocalDate.of(2026, 12, 20))
                        .validate()
        );

        assertEquals(400, ex.getHttpStatus());
        assertEquals("VALIDATION_ERROR", ex.getErrorCode());
        assertEquals(3, ex.getDetails().size());
    }

    @Test
    void jsonUtilShouldSerializeJavaDatesAsIsoStrings() throws Exception {
        ApiResponse<LocalDate> payload = ApiResponse.ok("OK", LocalDate.of(2026, 12, 20));
        String json = JsonUtil.toJson(payload);

        assertTrue(json.contains("\"success\":true"));
        assertTrue(json.contains("\"2026-12-20\""));
    }
}
