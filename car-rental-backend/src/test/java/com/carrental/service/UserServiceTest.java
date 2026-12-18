package com.carrental.service;

import com.carrental.dao.CustomerDao;
import com.carrental.dao.StaffDao;
import com.carrental.dao.UserDao;
import com.carrental.dto.request.UpdateProfileRequest;
import com.carrental.dto.request.UpdateUserStatusRequest;
import com.carrental.dto.response.AuthUserResponse;
import com.carrental.exception.ConflictException;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.exception.ValidationException;
import com.carrental.model.Customer;
import com.carrental.model.RoleName;
import com.carrental.model.User;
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
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock private UserDao userDao;
    @Mock private CustomerDao customerDao;
    @Mock private StaffDao staffDao;
    @Mock private Connection connection;

    private UserService service;

    @BeforeEach
    void setUp() {
        service = new UserService(userDao, customerDao, staffDao, () -> connection);
    }

    private User customerUser(long id) {
        User u = new User();
        u.setId(id);
        u.setRoleName(RoleName.CUSTOMER);
        u.setEmail("jane@example.com");
        u.setFullName("Jane Doe");
        u.setPhone("+1-555-0100");
        u.setActive(true);
        return u;
    }

    @Test
    void updateProfileShouldUpdateUserAndCustomerInTransaction() throws Exception {
        User u = customerUser(10L);
        Customer c = new Customer();
        c.setId(20L);
        c.setUserId(10L);
        c.setDriverLicenseNumber("DL-NEW");
        c.setLicenseExpiryDate(LocalDate.now().plusYears(2));
        c.setAddress("99 Pine Rd");

        when(userDao.findById(10L)).thenReturn(Optional.of(u));
        when(customerDao.findByUserId(10L)).thenReturn(Optional.of(c));
        when(connection.getAutoCommit()).thenReturn(true);

        UpdateProfileRequest req = new UpdateProfileRequest(
                "Jane Updated", "+1-555-9999", "DL-NEW", LocalDate.now().plusYears(2), "99 Pine Rd"
        );
        AuthUserResponse res = service.updateProfile(10L, req);

        assertEquals(10L, res.id());
        verify(userDao).updateProfile(connection, 10L, "Jane Updated", "+1-555-9999");
        verify(customerDao).updateProfile(connection, 10L, "DL-NEW", req.licenseExpiryDate(), "99 Pine Rd");
        verify(connection).commit();
    }

    @Test
    void updateProfileShouldTranslateDuplicateLicenseToConflict() throws Exception {
        when(userDao.findById(10L)).thenReturn(Optional.of(customerUser(10L)));
        when(connection.getAutoCommit()).thenReturn(true);
        doThrow(new SQLException("Duplicate entry", "23000", 1062))
                .when(customerDao).updateProfile(eq(connection), eq(10L), anyString(), any(), anyString());

        UpdateProfileRequest req = new UpdateProfileRequest(
                "Jane", "+1-555-0100", "DL-TAKEN", LocalDate.now().plusYears(2), "1 Main St"
        );
        assertThrows(ConflictException.class, () -> service.updateProfile(10L, req));
        verify(connection).rollback();
    }

    @Test
    void updateUserStatusShouldPreventAdminSelfDeactivation() {
        assertThrows(ConflictException.class,
                () -> service.updateUserStatus(1L, 1L, new UpdateUserStatusRequest(false)));
        verifyNoInteractions(userDao);

        assertThrows(ValidationException.class,
                () -> service.updateUserStatus(2L, 1L, new UpdateUserStatusRequest(null)));

        when(userDao.updateActiveStatus(99L, false)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class,
                () -> service.updateUserStatus(99L, 1L, new UpdateUserStatusRequest(false)));
    }
}
