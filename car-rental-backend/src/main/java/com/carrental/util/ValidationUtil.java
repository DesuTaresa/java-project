package com.carrental.util;

import com.carrental.dto.response.FieldErrorDetail;
import com.carrental.exception.ValidationException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Programmatic DTO & input validator collecting per-field errors without Hibernate.
 */
public final class ValidationUtil {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private ValidationUtil() {
    }

    public static Validator validator() {
        return new Validator();
    }

    public static final class Validator {
        private final List<FieldErrorDetail> errors = new ArrayList<>();

        public Validator notBlank(String field, String value, String message) {
            if (value == null || value.isBlank()) {
                errors.add(new FieldErrorDetail(field, message));
            }
            return this;
        }

        public Validator notNull(String field, Object value, String message) {
            if (value == null) {
                errors.add(new FieldErrorDetail(field, message));
            }
            return this;
        }

        public Validator email(String field, String value) {
            if (value == null || value.isBlank() || !EMAIL_PATTERN.matcher(value.trim()).matches()) {
                errors.add(new FieldErrorDetail(field, "Must be a valid email address"));
            }
            return this;
        }

        public Validator minLength(String field, String value, int min) {
            if (value == null || value.length() < min) {
                errors.add(new FieldErrorDetail(field, "Must be at least " + min + " characters"));
            }
            return this;
        }

        public Validator maxLength(String field, String value, int max) {
            if (value != null && value.length() > max) {
                errors.add(new FieldErrorDetail(field, "Must not exceed " + max + " characters"));
            }
            return this;
        }

        public Validator positive(String field, BigDecimal value, String message) {
            if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) {
                errors.add(new FieldErrorDetail(field, message));
            }
            return this;
        }

        public Validator nonNegative(String field, BigDecimal value, String message) {
            if (value == null || value.compareTo(BigDecimal.ZERO) < 0) {
                errors.add(new FieldErrorDetail(field, message));
            }
            return this;
        }

        public Validator range(String field, int value, int min, int max, String message) {
            if (value < min || value > max) {
                errors.add(new FieldErrorDetail(field, message));
            }
            return this;
        }

        public Validator dateRange(String startField, LocalDate start, String endField, LocalDate end) {
            if (start == null) {
                errors.add(new FieldErrorDetail(startField, "Start date is required"));
            }
            if (end == null) {
                errors.add(new FieldErrorDetail(endField, "End date is required"));
            }
            if (start != null && end != null && !end.isAfter(start)) {
                errors.add(new FieldErrorDetail(endField, "Return date must be after pickup date"));
            }
            return this;
        }

        public Validator check(boolean condition, String field, String message) {
            if (!condition) {
                errors.add(new FieldErrorDetail(field, message));
            }
            return this;
        }

        public void validate() {
            if (!errors.isEmpty()) {
                throw new ValidationException("Validation failed", errors);
            }
        }
    }
}
