package com.carrental.filter;

import com.carrental.model.RoleName;

import java.util.EnumSet;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Centralized route-level authentication and role authorization rules.
 * Failing closed on unrecognized protected routes prevents accidental exposure.
 */
public final class SecurityPolicy {

    private static final Pattern VEHICLE_ID_PATH = Pattern.compile("^/api/vehicles/\\d+$");
    private static final Pattern VEHICLE_STATUS_PATH = Pattern.compile("^/api/vehicles/\\d+/status$");
    private static final Pattern VEHICLE_IMAGES_PATH = Pattern.compile("^/api/vehicles/\\d+/images$");
    private static final Pattern VEHICLE_IMAGE_ID_PATH = Pattern.compile("^/api/vehicles/\\d+/images/\\d+$");
    private static final Pattern CATEGORY_ID_PATH = Pattern.compile("^/api/categories/\\d+$");
    private static final Pattern RESERVATION_ID_PATH = Pattern.compile("^/api/reservations/\\d+$");
    private static final Pattern RESERVATION_APPROVE_REJECT_PATH =
            Pattern.compile("^/api/reservations/\\d+/(approve|reject)$");
    private static final Pattern RESERVATION_CANCEL_PATH =
            Pattern.compile("^/api/reservations/\\d+/cancel$");
    private static final Pattern RENTAL_RETURN_PATH = Pattern.compile("^/api/rentals/\\d+/return$");

    private static final Set<RoleName> ALL_ROLES = EnumSet.allOf(RoleName.class);
    private static final Set<RoleName> ADMIN_ONLY = EnumSet.of(RoleName.ADMIN);
    private static final Set<RoleName> CUSTOMER_ONLY = EnumSet.of(RoleName.CUSTOMER);
    private static final Set<RoleName> STAFF_AND_ADMIN = EnumSet.of(RoleName.STAFF, RoleName.ADMIN);

    private SecurityPolicy() {
    }

    public static String normalizePath(String contextPath, String requestUri) {
        String path = requestUri == null ? "" : requestUri;
        if (contextPath != null && !contextPath.isEmpty() && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        // Collapse repeated slashes
        path = path.replaceAll("/+", "/");
        if (path.length() > 1 && path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }
        return path;
    }

    public static boolean isPublic(String method, String path) {
        if ("OPTIONS".equalsIgnoreCase(method)) {
            return true;
        }
        if ("GET".equalsIgnoreCase(method)) {
            return "/api/health".equals(path)
                    || "/api/categories".equals(path)
                    || "/api/vehicles".equals(path)
                    || VEHICLE_ID_PATH.matcher(path).matches()
                    || "/api/reservations/check-availability".equals(path);
        }
        if ("POST".equalsIgnoreCase(method)) {
            return "/api/auth/register".equals(path)
                    || "/api/auth/login".equals(path);
        }
        return false;
    }

    /**
     * Returns the roles permitted to access a protected (method, path),
     * or an empty set if no role is authorized (fail closed).
     */
    public static Set<RoleName> allowedRoles(String method, String path) {
        String m = method.toUpperCase();

        // Auth session endpoints
        if ("/api/auth/logout".equals(path) && "POST".equals(m)) {
            return ALL_ROLES;
        }
        if ("/api/auth/me".equals(path) && "GET".equals(m)) {
            return ALL_ROLES;
        }

        // Own profile
        if ("/api/users/profile".equals(path) && ("GET".equals(m) || "PUT".equals(m))) {
            return ALL_ROLES;
        }

        // Admin-only routes
        if (path.equals("/api/admin") || path.startsWith("/api/admin/")) {
            return ADMIN_ONLY;
        }

        // Categories management
        if ("/api/categories".equals(path) && "POST".equals(m)) {
            return ADMIN_ONLY;
        }
        if (CATEGORY_ID_PATH.matcher(path).matches() && ("PUT".equals(m) || "DELETE".equals(m))) {
            return ADMIN_ONLY;
        }

        // Vehicles management
        if ("/api/vehicles".equals(path) && "POST".equals(m)) {
            return ADMIN_ONLY;
        }
        if (VEHICLE_ID_PATH.matcher(path).matches() && ("PUT".equals(m) || "DELETE".equals(m))) {
            return ADMIN_ONLY;
        }
        if (VEHICLE_STATUS_PATH.matcher(path).matches() && "PATCH".equals(m)) {
            return STAFF_AND_ADMIN;
        }
        if (VEHICLE_IMAGES_PATH.matcher(path).matches() && "POST".equals(m)) {
            return ADMIN_ONLY;
        }
        if (VEHICLE_IMAGE_ID_PATH.matcher(path).matches() && "DELETE".equals(m)) {
            return ADMIN_ONLY;
        }

        // Reservations
        if ("/api/reservations".equals(path) && "POST".equals(m)) {
            return CUSTOMER_ONLY;
        }
        if ("/api/reservations".equals(path) && "GET".equals(m)) {
            return STAFF_AND_ADMIN;
        }
        if ("/api/reservations/my".equals(path) && "GET".equals(m)) {
            return CUSTOMER_ONLY;
        }
        if (RESERVATION_ID_PATH.matcher(path).matches() && "GET".equals(m)) {
            return ALL_ROLES; // ownership enforced inside ReservationService
        }
        if (RESERVATION_APPROVE_REJECT_PATH.matcher(path).matches() && "PATCH".equals(m)) {
            return STAFF_AND_ADMIN;
        }
        if (RESERVATION_CANCEL_PATH.matcher(path).matches() && "PATCH".equals(m)) {
            return CUSTOMER_ONLY; // ownership enforced inside ReservationService
        }

        // Rentals & maintenance
        if ("/api/rentals/pickup".equals(path) && "POST".equals(m)) {
            return STAFF_AND_ADMIN;
        }
        if (RENTAL_RETURN_PATH.matcher(path).matches() && "POST".equals(m)) {
            return STAFF_AND_ADMIN;
        }
        if ("/api/rentals/maintenance".equals(path) && ("POST".equals(m) || "GET".equals(m))) {
            return STAFF_AND_ADMIN;
        }
        if ("/api/rentals".equals(path) && "GET".equals(m)) {
            return STAFF_AND_ADMIN;
        }
        if ("/api/rentals/my".equals(path) && "GET".equals(m)) {
            return CUSTOMER_ONLY;
        }

        // Payments (optional module; record ownership enforced inside PaymentService)
        if (path.equals("/api/payments") || path.startsWith("/api/payments/")) {
            return ALL_ROLES;
        }

        return EnumSet.noneOf(RoleName.class);
    }
}
