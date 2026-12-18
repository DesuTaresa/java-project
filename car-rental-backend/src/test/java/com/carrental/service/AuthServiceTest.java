package com.carrental.service;

import com.carrental.dao.CustomerDao;
import com.carrental.dao.RoleDao;
import com.carrental.dao.StaffDao;
import com.carrental.dao.UserDao;
import com.carrental.dto.request.LoginRequest;
import com.carrental.dto.request.RegisterRequest;
import com.carrental.dto.response.AuthUserResponse;
import com.carrental.exception.ConflictException;
import com.carrental.exception.ForbiddenException;
import com.carrental.exception.UnauthorizedException;
import com.carrental.exception.ValidationException;
import com.carrental.model.*;
import com.carrental.util.PasswordUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserDao userDao;
    @Mock private CustomerDao customerDao;
    @Mock private StaffDao staffDao;
    @Mock private RoleDao roleDao;
    @Mock private Connection connection;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userDao, customerDao, staffDao, roleDao, () -> connection);
    }

    private RegisterRequest validRegisterRequest() {
        return new RegisterRequest(
                "Jane Doe",
                "  Jane.Doe@Example.COM ",
                "StrongPass123!",
                "+1-555-0199",
                "DL-998877",
                LocalDate.now().plusYears(2),
                "42 Oak Avenue"
        );
    }

    @Test
    void registerCustomerShouldHashPasswordNormalizeEmailAndCommit() throws Exception {
        when(roleDao.findByName(RoleName.CUSTOMER))
                .thenReturn(Optional.of(new Role(3L, RoleName.CUSTOMER, "Customer")));
        when(connection.getAutoCommit()).thenReturn(true);
        when(userDao.create(eq(connection), any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(1);
            assertEquals("jane.doe@example.com", u.getEmail());
            assertTrue(PasswordUtil.verify("StrongPass123!", u.getPasswordHash()));
            return 10L;
        });
        when(customerDao.create(eq(connection), any(Customer.class))).thenReturn(20L);

        AuthUserResponse res = authService.registerCustomer(validRegisterRequest());

        assertEquals(10L, res.id());
        assertEquals(20L, res.customerId());
        assertEquals(RoleName.CUSTOMER, res.role());
        assertEquals("jane.doe@example.com", res.email());
        verify(connection).commit();
        verify(connection, never()).rollback();
    }

    @Test
    void registerCustomerShouldThrowConflictAndRollbackOnDuplicateEmail() throws Exception {
        when(roleDao.findByName(RoleName.CUSTOMER))
                .thenReturn(Optional.of(new Role(3L, RoleName.CUSTOMER, "Customer")));
        when(connection.getAutoCommit()).thenReturn(true);
        when(userDao.create(eq(connection), any(User.class)))
                .thenThrow(new SQLException("Duplicate entry 'jane@example.com' for key 'users.email'", "23000", 1062));

        ConflictException ex = assertThrows(ConflictException.class,
                () -> authService.registerCustomer(validRegisterRequest()));

        assertTrue(ex.getMessage().toLowerCase().contains("email"));
        verify(connection).rollback();
        verify(connection, never()).commit();
    }

    @Test
    void registerCustomerShouldRejectExpiredLicense() {
        RegisterRequest expired = new RegisterRequest(
                "Jane Doe",
                "jane@example.com",
                "StrongPass123!",
                "+1-555-0199",
                "DL-998877",
                LocalDate.now().minusDays(1),
                "42 Oak Avenue"
        );

        assertThrows(ValidationException.class, () -> authService.registerCustomer(expired));
        verifyNoInteractions(userDao, customerDao);
    }

    @Test
    void loginShouldReturnSafeUserResponseForValidCustomer() {
        User user = new User();
        user.setId(10L);
        user.setRoleName(RoleName.CUSTOMER);
        user.setEmail("jane@example.com");
        user.setPasswordHash(PasswordUtil.hash("StrongPass123!"));
        user.setFullName("Jane Doe");
        user.setPhone("+1-555-0199");
        user.setActive(true);

        Customer profile = new Customer();
        profile.setId(20L);
        profile.setUserId(10L);
        profile.setDriverLicenseNumber("DL-998877");
        profile.setLicenseExpiryDate(LocalDate.now().plusYears(1));
        profile.setAddress("42 Oak Avenue");

        when(userDao.findByEmail("jane@example.com")).thenReturn(Optional.of(user));
        when(customerDao.findByUserId(10L)).thenReturn(Optional.of(profile));

        AuthUserResponse res = authService.login(new LoginRequest("JANE@EXAMPLE.COM", "StrongPass123!"));

        assertEquals(10L, res.id());
        assertEquals(20L, res.customerId());
        assertEquals(RoleName.CUSTOMER, res.role());
    }

    @Test
    void loginShouldThrowUnauthorizedForWrongPasswordOrMissingUser() {
        when(userDao.findByEmail("missing@example.com")).thenReturn(Optional.empty());
        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("missing@example.com", "StrongPass123!")));

        User user = new User();
        user.setEmail("jane@example.com");
        user.setPasswordHash(PasswordUtil.hash("CorrectPass123!"));
        user.setActive(true);
        when(userDao.findByEmail("jane@example.com")).thenReturn(Optional.of(user));

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("jane@example.com", "WrongPass123!")));
    }

    @Test
    void loginShouldThrowForbiddenForDeactivatedAccount() {
        User user = new User();
        user.setEmail("inactive@example.com");
        user.setPasswordHash(PasswordUtil.hash("StrongPass123!"));
        user.setActive(false);
        when(userDao.findByEmail("inactive@example.com")).thenReturn(Optional.of(user));

        assertThrows(ForbiddenException.class,
                () -> authService.login(new LoginRequest("inactive@example.com", "StrongPass123!")));
    }
}
