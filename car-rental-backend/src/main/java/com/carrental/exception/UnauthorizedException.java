package com.carrental.exception;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Thrown when authentication is missing or credentials are invalid (HTTP 401).
 */
public class UnauthorizedException extends AppException {

    public UnauthorizedException(String message) {
        super(HttpServletResponse.SC_UNAUTHORIZED, "UNAUTHORIZED", message);
    }
}
