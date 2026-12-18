package com.carrental.service;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.RoleDao;
import com.carrental.dao.StaffDao;
import com.carrental.dao.UserDao;
import com.carrental.dto.request.CreateStaffRequest;
import com.carrental.dto.response.StaffSummaryResponse;
import com.carrental.exception.ConflictException;
import com.carrental.exception.DataAccessException;
import com.carrental.exception.ValidationException;
import com.carrental.model.Role;
import com.carrental.model.RoleName;
import com.carrental.model.Staff;
import com.carrental.model.User;
import com.carrental.util.JdbcUtil;
import com.carrental.util.PasswordUtil;
import com.carrental.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public class StaffService {

    private final UserDao userDao;
    private final StaffDao staffDao;
    private final RoleDao roleDao;
    private final Supplier<Connection> connectionSupplier;

    public StaffService(UserDao userDao, StaffDao staffDao, RoleDao roleDao) {
        this(userDao, staffDao, roleDao, DatabaseConfig::getConnection);
    }

    public StaffService(
            UserDao userDao,
            StaffDao staffDao,
            RoleDao roleDao,
            Supplier<Connection> connectionSupplier
    ) {
        this.userDao = userDao;
        this.staffDao = staffDao;
        this.roleDao = roleDao;
        this.connectionSupplier = connectionSupplier;
    }

    public List<StaffSummaryResponse> listStaff() {
        return staffDao.findAllWithUser();
    }

    public StaffSummaryResponse createStaff(CreateStaffRequest req) {
        if (req == null) {
            throw new ValidationException("Request body is required");
        }
        LocalDate hireDate = req.hireDate() == null ? LocalDate.now() : req.hireDate();

        ValidationUtil.validator()
                .notBlank("fullName", req.fullName(), "Full name is required")
                .maxLength("fullName", req.fullName(), 120)
                .email("email", req.email())
                .maxLength("email", req.email(), 150)
                .minLength("password", req.password(), 8)
                .maxLength("password", req.password(), 72)
                .notBlank("phone", req.phone(), "Phone number is required")
                .maxLength("phone", req.phone(), 25)
                .notBlank("employeeCode", req.employeeCode(), "Employee code is required")
                .maxLength("employeeCode", req.employeeCode(), 30)
                .notBlank("branchLocation", req.branchLocation(), "Branch location is required")
                .maxLength("branchLocation", req.branchLocation(), 100)
                .validate();

        Role staffRole = roleDao.findByName(RoleName.STAFF)
                .orElseThrow(() -> new DataAccessException("STAFF role is not seeded in database", null));

        String normalizedEmail = req.email().trim().toLowerCase(Locale.ROOT);
        String employeeCode = req.employeeCode().trim().toUpperCase(Locale.ROOT);
        String passwordHash = PasswordUtil.hash(req.password());

        return JdbcUtil.inTransaction(connectionSupplier, conn -> {
            try {
                User user = new User();
                user.setRoleId(staffRole.getId());
                user.setRoleName(RoleName.STAFF);
                user.setEmail(normalizedEmail);
                user.setPasswordHash(passwordHash);
                user.setFullName(req.fullName().trim());
                user.setPhone(req.phone().trim());
                user.setActive(true);

                long userId = userDao.create(conn, user);

                Staff staff = new Staff();
                staff.setUserId(userId);
                staff.setEmployeeCode(employeeCode);
                staff.setBranchLocation(req.branchLocation().trim());
                staff.setHireDate(hireDate);

                long staffId = staffDao.create(conn, staff);

                return new StaffSummaryResponse(
                        staffId,
                        userId,
                        user.getFullName(),
                        user.getEmail(),
                        user.getPhone(),
                        true,
                        staff.getEmployeeCode(),
                        staff.getBranchLocation(),
                        staff.getHireDate(),
                        null
                );
            } catch (SQLException e) {
                if (JdbcUtil.isDuplicateKey(e)) {
                    String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase(Locale.ROOT);
                    if (msg.contains("employee_code")) {
                        throw new ConflictException("Employee code is already assigned");
                    }
                    throw new ConflictException("Email address is already registered");
                }
                throw e;
            }
        });
    }
}
