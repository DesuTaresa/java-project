package com.carrental.exception;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Wraps low-level JDBC/SQL failures so DAOs do not leak raw SQLException details
 * into API responses or force checked exceptions through every Service method.
 */
public class DataAccessException extends AppException {

    public DataAccessException(String message, Throwable cause) {
        super(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "DATABASE_ERROR", message, cause);
    }
}
