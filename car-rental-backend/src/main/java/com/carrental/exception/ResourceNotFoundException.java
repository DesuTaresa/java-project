package com.carrental.exception;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Thrown when a requested entity does not exist (HTTP 404).
 */
public class ResourceNotFoundException extends AppException {

    public ResourceNotFoundException(String message) {
        super(HttpServletResponse.SC_NOT_FOUND, "NOT_FOUND", message);
    }
}
