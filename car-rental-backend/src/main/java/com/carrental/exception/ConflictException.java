package com.carrental.exception;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Thrown on state conflicts, duplicate unique fields, or overlapping reservations (HTTP 409).
 */
public class ConflictException extends AppException {

    public ConflictException(String message) {
        super(HttpServletResponse.SC_CONFLICT, "CONFLICT", message);
    }
}
