package com.carrental.exception;

import com.carrental.dto.response.FieldErrorDetail;
import jakarta.servlet.http.HttpServletResponse;

import java.util.Collections;
import java.util.List;

/**
 * Thrown when request input fails validation rules (HTTP 400).
 */
public class ValidationException extends AppException {

    private final List<FieldErrorDetail> details;

    public ValidationException(String message) {
        this(message, Collections.emptyList());
    }

    public ValidationException(String message, List<FieldErrorDetail> details) {
        super(HttpServletResponse.SC_BAD_REQUEST, "VALIDATION_ERROR", message);
        this.details = details == null ? Collections.emptyList() : List.copyOf(details);
    }

    public List<FieldErrorDetail> getDetails() {
        return details;
    }
}
