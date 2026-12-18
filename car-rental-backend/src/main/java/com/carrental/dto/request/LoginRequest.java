package com.carrental.dto.request;

/**
 * Request payload for POST /api/auth/login.
 */
public record LoginRequest(
        String email,
        String password
) {
}
