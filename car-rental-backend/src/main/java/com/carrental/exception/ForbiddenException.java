package com.carrental.exception;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Thrown when an authenticated user lacks permission for an action (HTTP 403).
 */
public class ForbiddenException extends AppException {

    public ForbiddenException(String message) {
        super(HttpServletResponse.SC_FORBIDDEN, "FORBIDDEN", message);
    }
}
