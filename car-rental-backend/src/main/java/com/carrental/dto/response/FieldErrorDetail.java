package com.carrental.dto.response;

/**
 * Describes a single field-level validation error inside ApiError.details.
 */
public record FieldErrorDetail(
        String field,
        String message
) {
}
