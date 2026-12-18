package com.carrental.service;

import com.carrental.dao.RoleDao;
import com.carrental.dao.StaffDao;
import com.carrental.dao.UserDao;
import com.carrental.dto.request.CreateStaffRequest;
import com.carrental.dto.response.StaffSummaryResponse;
import com.carrental.exception.ConflictException;
import com.carrental.model.Role;
import com.carrental.model.RoleName;
import com.carrental.model.Staff;
import com.carrental.model.User;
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
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StaffServiceTest {

    @Mock private UserDao userDao;
    @Mock private StaffDao staffDao;
    @Mock private RoleDao roleDao;
    @Mock private Connection connection;

    private StaffService service;

    @BeforeEach
    void setUp() {
        service = new StaffService(userDao, staffDao, roleDao, () -> connection);
    }

    @Test
    void createStaffShouldHashPasswordUppercaseCodeAndCommit() throws Exception {
        when(roleDao.findByName(RoleName.STAFF))
                .thenReturn(Optional.of(new Role(2L, RoleName.STAFF, "Staff")));
        when(connection.getAutoCommit()).thenReturn(true);
        when(userDao.create(eq(connection), any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(1);
            assertEquals("taylor@carrental.local", u.getEmail());
            assertTrue(PasswordUtil.verify("StaffPass123!", u.getPasswordHash()));
            return 30L;
        });
        when(staffDao.create(eq(connection), any(Staff.class))).thenAnswer(inv -> {
            Staff s = inv.getArgument(1);
            assertEquals("EMP-009", s.getEmployeeCode());
            return 40L;
        });

        CreateStaffRequest req = new CreateStaffRequest(
                "Taylor Brooks", "TAYLOR@carrental.local", "StaffPass123!",
                "+1-555-0300", " emp-009 ", "Airport Branch", LocalDate.of(2026, 1, 10)
        );
        StaffSummaryResponse res = service.createStaff(req);

        assertEquals(40L, res.staffId());
        assertEquals(30L, res.userId());
        assertEquals("EMP-009", res.employeeCode());
        verify(connection).commit();
    }

    @Test
    void createStaffShouldRollbackAndMapDuplicateEmployeeCodeToConflict() throws Exception {
        when(roleDao.findByName(RoleName.STAFF))
                .thenReturn(Optional.of(new Role(2L, RoleName.STAFF, "Staff")));
        when(connection.getAutoCommit()).thenReturn(true);
        when(userDao.create(eq(connection), any(User.class))).thenReturn(30L);
        when(staffDao.create(eq(connection), any(Staff.class)))
                .thenThrow(new SQLException("Duplicate entry 'EMP-001' for key 'staff.employee_code'", "23000", 1062));

        CreateStaffRequest req = new CreateStaffRequest(
                "Taylor Brooks", "taylor@carrental.local", "StaffPass123!",
                "+1-555-0300", "EMP-001", "Airport Branch", LocalDate.now()
        );
        ConflictException ex = assertThrows(ConflictException.class, () -> service.createStaff(req));
        assertTrue(ex.getMessage().toLowerCase().contains("employee code"));
        verify(connection).rollback();
    }
}
