package com.carrental.filter;

import com.carrental.model.RoleName;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SecurityPolicyTest {

    @Test
    void normalizePathShouldStripContextPathAndCollapseSlashes() {
        assertEquals("/api/vehicles/5", SecurityPolicy.normalizePath("/car-rental", "/car-rental/api/vehicles/5/"));
        assertEquals("/api/admin/users", SecurityPolicy.normalizePath("/car-rental", "/car-rental/api//admin/users"));
    }

    @Test
    void publicRoutesShouldMatchExactMethodsOnly() {
        assertTrue(SecurityPolicy.isPublic("GET", "/api/health"));
        assertTrue(SecurityPolicy.isPublic("POST", "/api/auth/register"));
        assertTrue(SecurityPolicy.isPublic("POST", "/api/auth/login"));
        assertTrue(SecurityPolicy.isPublic("GET", "/api/vehicles"));
        assertTrue(SecurityPolicy.isPublic("GET", "/api/vehicles/12"));
        assertTrue(SecurityPolicy.isPublic("GET", "/api/categories"));
        assertTrue(SecurityPolicy.isPublic("GET", "/api/reservations/check-availability"));
        assertTrue(SecurityPolicy.isPublic("OPTIONS", "/api/admin/dashboard/stats"));

        assertFalse(SecurityPolicy.isPublic("POST", "/api/vehicles"));
        assertFalse(SecurityPolicy.isPublic("DELETE", "/api/vehicles/12"));
        assertFalse(SecurityPolicy.isPublic("GET", "/api/auth/me"));
        assertFalse(SecurityPolicy.isPublic("POST", "/api/reservations"));
    }

    @Test
    void allowedRolesShouldEnforceLeastPrivilegeAndFailClosed() {
        assertEquals(Set.of(RoleName.ADMIN), SecurityPolicy.allowedRoles("GET", "/api/admin/dashboard/stats"));
        assertEquals(Set.of(RoleName.ADMIN), SecurityPolicy.allowedRoles("POST", "/api/vehicles"));
        assertEquals(Set.of(RoleName.ADMIN), SecurityPolicy.allowedRoles("POST", "/api/vehicles/5/images"));
        assertEquals(Set.of(RoleName.ADMIN), SecurityPolicy.allowedRoles("DELETE", "/api/vehicles/5/images/9"));
        assertEquals(Set.of(RoleName.STAFF, RoleName.ADMIN), SecurityPolicy.allowedRoles("PATCH", "/api/vehicles/5/status"));
        assertEquals(Set.of(RoleName.CUSTOMER), SecurityPolicy.allowedRoles("POST", "/api/reservations"));
        assertEquals(Set.of(RoleName.STAFF, RoleName.ADMIN), SecurityPolicy.allowedRoles("PATCH", "/api/reservations/9/approve"));
        assertEquals(Set.of(RoleName.CUSTOMER), SecurityPolicy.allowedRoles("PATCH", "/api/reservations/9/cancel"));
        assertEquals(Set.of(RoleName.STAFF, RoleName.ADMIN), SecurityPolicy.allowedRoles("POST", "/api/rentals/pickup"));
        assertEquals(Set.of(RoleName.STAFF, RoleName.ADMIN), SecurityPolicy.allowedRoles("POST", "/api/rentals/maintenance"));
        assertEquals(Set.of(RoleName.CUSTOMER), SecurityPolicy.allowedRoles("GET", "/api/rentals/my"));
        assertEquals(Set.of(RoleName.ADMIN), SecurityPolicy.allowedRoles("GET", "/api/admin/customers"));
        assertEquals(Set.of(RoleName.ADMIN), SecurityPolicy.allowedRoles("PATCH", "/api/admin/users/3/status"));
        assertEquals(Set.of(RoleName.ADMIN), SecurityPolicy.allowedRoles("POST", "/api/admin/staff"));
        assertEquals(Set.of(RoleName.ADMIN, RoleName.STAFF, RoleName.CUSTOMER), SecurityPolicy.allowedRoles("PUT", "/api/users/profile"));
        assertTrue(SecurityPolicy.allowedRoles("GET", "/api/unknown/route").isEmpty());
    }
}
