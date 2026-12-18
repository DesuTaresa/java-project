package com.carrental.dto.response;

import java.util.Collections;
import java.util.List;

/**
 * Standard error JSON envelope returned on 4xx/5xx responses.
 */
public record ApiError(
        boolean success,
        String error,
        String message,
        List<FieldErrorDetail> details
) {
    public static ApiError of(String errorCode, String message) {
        return new ApiError(false, errorCode, message, Collections.emptyList());
    }

    public static ApiError of(String errorCode, String message, List<FieldErrorDetail> details) {
        return new ApiError(false, errorCode, message, details == null ? Collections.emptyList() : details);
    }
}
