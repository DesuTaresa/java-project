package com.carrental.service;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.CustomerDao;
import com.carrental.dao.RoleDao;
import com.carrental.dao.StaffDao;
import com.carrental.dao.UserDao;
import com.carrental.dto.request.LoginRequest;
import com.carrental.dto.request.RegisterRequest;
import com.carrental.dto.response.AuthUserResponse;
import com.carrental.exception.*;
import com.carrental.model.*;
import com.carrental.util.JdbcUtil;
import com.carrental.util.PasswordUtil;
import com.carrental.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.function.Supplier;

/**
 * Handles customer self-registration, BCrypt login verification, and active user lookup.
 */
public class AuthService {

    private final UserDao userDao;
    private final CustomerDao customerDao;
    private final StaffDao staffDao;
    private final RoleDao roleDao;
    private final Supplier<Connection> connectionSupplier;

    public AuthService(UserDao userDao, CustomerDao customerDao, StaffDao staffDao, RoleDao roleDao) {
        this(userDao, customerDao, staffDao, roleDao, DatabaseConfig::getConnection);
    }

    public AuthService(
            UserDao userDao,
            CustomerDao customerDao,
            StaffDao staffDao,
            RoleDao roleDao,
            Supplier<Connection> connectionSupplier
    ) {
        this.userDao = userDao;
        this.customerDao = customerDao;
        this.staffDao = staffDao;
        this.roleDao = roleDao;
        this.connectionSupplier = connectionSupplier;
    }

    public AuthUserResponse registerCustomer(RegisterRequest req) {
        if (req == null) {
            throw new ValidationException("Request body is required");
        }

        ValidationUtil.validator()
                .notBlank("fullName", req.fullName(), "Full name is required")
                .maxLength("fullName", req.fullName(), 120)
                .email("email", req.email())
                .maxLength("email", req.email(), 150)
                .minLength("password", req.password(), 8)
                .maxLength("password", req.password(), 72)
                .notBlank("phone", req.phone(), "Phone number is required")
                .maxLength("phone", req.phone(), 25)
                .notBlank("driverLicenseNumber", req.driverLicenseNumber(), "Driver license number is required")
                .maxLength("driverLicenseNumber", req.driverLicenseNumber(), 50)
                .notNull("licenseExpiryDate", req.licenseExpiryDate(), "License expiry date is required")
                .check(
                        req.licenseExpiryDate() == null || !req.licenseExpiryDate().isBefore(LocalDate.now()),
                        "licenseExpiryDate",
                        "Driver license must not be expired"
                )
                .notBlank("address", req.address(), "Address is required")
                .maxLength("address", req.address(), 255)
                .validate();

        String normalizedEmail = req.email().trim().toLowerCase(Locale.ROOT);
        String passwordHash = PasswordUtil.hash(req.password());

        Role customerRole = roleDao.findByName(RoleName.CUSTOMER)
                .orElseThrow(() -> new DataAccessException("CUSTOMER role is not seeded in database", null));

        return JdbcUtil.inTransaction(connectionSupplier, conn -> {
            try {
                User user = new User();
                user.setRoleId(customerRole.getId());
                user.setRoleName(RoleName.CUSTOMER);
                user.setEmail(normalizedEmail);
                user.setPasswordHash(passwordHash);
                user.setFullName(req.fullName().trim());
                user.setPhone(req.phone().trim());
                user.setActive(true);

                long userId = userDao.create(conn, user);

                Customer customer = new Customer();
                customer.setUserId(userId);
                customer.setDriverLicenseNumber(req.driverLicenseNumber().trim());
                customer.setLicenseExpiryDate(req.licenseExpiryDate());
                customer.setAddress(req.address().trim());

                long customerId = customerDao.create(conn, customer);

                return new AuthUserResponse(
                        userId,
                        user.getEmail(),
                        user.getFullName(),
                        user.getPhone(),
                        RoleName.CUSTOMER,
                        true,
                        customerId,
                        customer.getDriverLicenseNumber(),
                        customer.getLicenseExpiryDate(),
                        customer.getAddress(),
                        null,
                        null,
                        null
                );
            } catch (SQLException e) {
                if (JdbcUtil.isDuplicateKey(e)) {
                    throw new ConflictException(resolveDuplicateMessage(e));
                }
                throw e;
            }
        });
    }

    public AuthUserResponse login(LoginRequest req) {
        if (req == null) {
            throw new ValidationException("Request body is required");
        }

        ValidationUtil.validator()
                .email("email", req.email())
                .notBlank("password", req.password(), "Password is required")
                .validate();

        String normalizedEmail = req.email().trim().toLowerCase(Locale.ROOT);

        User user = userDao.findByEmail(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!PasswordUtil.verify(req.password(), user.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }

        if (!user.isActive()) {
            throw new ForbiddenException("Account is deactivated. Please contact an administrator.");
        }

        return buildAuthUserResponse(user);
    }

    public AuthUserResponse getCurrentUser(long userId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new UnauthorizedException("Session user no longer exists"));

        if (!user.isActive()) {
            throw new ForbiddenException("Account is deactivated. Please contact an administrator.");
        }

        return buildAuthUserResponse(user);
    }

    private AuthUserResponse buildAuthUserResponse(User user) {
        Long customerId = null;
        String driverLicenseNumber = null;
        LocalDate licenseExpiryDate = null;
        String address = null;

        Long staffId = null;
        String employeeCode = null;
        String branchLocation = null;

        if (user.getRoleName() == RoleName.CUSTOMER) {
            Customer customer = customerDao.findByUserId(user.getId()).orElse(null);
            if (customer != null) {
                customerId = customer.getId();
                driverLicenseNumber = customer.getDriverLicenseNumber();
                licenseExpiryDate = customer.getLicenseExpiryDate();
                address = customer.getAddress();
            }
        } else if (user.getRoleName() == RoleName.STAFF) {
            Staff staff = staffDao.findByUserId(user.getId()).orElse(null);
            if (staff != null) {
                staffId = staff.getId();
                employeeCode = staff.getEmployeeCode();
                branchLocation = staff.getBranchLocation();
            }
        }

        return new AuthUserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getRoleName(),
                user.isActive(),
                customerId,
                driverLicenseNumber,
                licenseExpiryDate,
                address,
                staffId,
                employeeCode,
                branchLocation
        );
    }

    private String resolveDuplicateMessage(SQLException e) {
        String msg = e.getMessage() == null ? "" : e.getMessage().toLowerCase(Locale.ROOT);
        if (msg.contains("driver_license_number")) {
            return "Driver license number is already registered";
        }
        if (msg.contains("email")) {
            return "Email address is already registered";
        }
        return "An account with these unique details already exists";
    }
}
