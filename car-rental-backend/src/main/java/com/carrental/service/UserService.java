package com.carrental.service;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.CustomerDao;
import com.carrental.dao.StaffDao;
import com.carrental.dao.UserDao;
import com.carrental.dto.request.UpdateProfileRequest;
import com.carrental.dto.request.UpdateUserStatusRequest;
import com.carrental.dto.response.AuthUserResponse;
import com.carrental.dto.response.CustomerSummaryResponse;
import com.carrental.exception.*;
import com.carrental.model.Customer;
import com.carrental.model.RoleName;
import com.carrental.model.Staff;
import com.carrental.model.User;
import com.carrental.util.JdbcUtil;
import com.carrental.util.ValidationUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

public class UserService {

    private final UserDao userDao;
    private final CustomerDao customerDao;
    private final StaffDao staffDao;
    private final Supplier<Connection> connectionSupplier;

    public UserService(UserDao userDao, CustomerDao customerDao, StaffDao staffDao) {
        this(userDao, customerDao, staffDao, DatabaseConfig::getConnection);
    }

    public UserService(
            UserDao userDao,
            CustomerDao customerDao,
            StaffDao staffDao,
            Supplier<Connection> connectionSupplier
    ) {
        this.userDao = userDao;
        this.customerDao = customerDao;
        this.staffDao = staffDao;
        this.connectionSupplier = connectionSupplier;
    }

    public AuthUserResponse getProfile(long userId) {
        User user = userDao.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return buildAuthUserResponse(user);
    }

    public AuthUserResponse updateProfile(long userId, UpdateProfileRequest req) {
        if (req == null) {
            throw new ValidationException("Request body is required");
        }
        User user = userDao.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        ValidationUtil.Validator v = ValidationUtil.validator()
                .notBlank("fullName", req.fullName(), "Full name is required")
                .maxLength("fullName", req.fullName(), 120)
                .notBlank("phone", req.phone(), "Phone number is required")
                .maxLength("phone", req.phone(), 25);

        if (user.getRoleName() == RoleName.CUSTOMER) {
            v.notBlank("driverLicenseNumber", req.driverLicenseNumber(), "Driver license number is required")
                    .maxLength("driverLicenseNumber", req.driverLicenseNumber(), 50)
                    .notNull("licenseExpiryDate", req.licenseExpiryDate(), "License expiry date is required")
                    .check(
                            req.licenseExpiryDate() == null || !req.licenseExpiryDate().isBefore(LocalDate.now()),
                            "licenseExpiryDate",
                            "Driver license must not be expired"
                    )
                    .notBlank("address", req.address(), "Address is required")
                    .maxLength("address", req.address(), 255);
        }
        v.validate();

        JdbcUtil.inTransaction(connectionSupplier, conn -> {
            try {
                userDao.updateProfile(conn, userId, req.fullName().trim(), req.phone().trim());
                if (user.getRoleName() == RoleName.CUSTOMER) {
                    customerDao.updateProfile(
                            conn,
                            userId,
                            req.driverLicenseNumber().trim(),
                            req.licenseExpiryDate(),
                            req.address().trim()
                    );
                }
                return null;
            } catch (SQLException e) {
                if (JdbcUtil.isDuplicateKey(e)) {
                    throw new ConflictException("Driver license number is already registered by another account");
                }
                throw e;
            }
        });

        return getProfile(userId);
    }

    public List<CustomerSummaryResponse> listCustomers() {
        return customerDao.findAllWithUser();
    }

    public AuthUserResponse updateUserStatus(long targetUserId, long actingAdminId, UpdateUserStatusRequest req) {
        if (req == null || req.active() == null) {
            throw new ValidationException("active status flag is required");
        }
        if (targetUserId == actingAdminId && !req.active()) {
            throw new ConflictException("You cannot deactivate your own administrator account");
        }
        if (!userDao.updateActiveStatus(targetUserId, req.active())) {
            throw new ResourceNotFoundException("User not found with id: " + targetUserId);
        }
        return getProfile(targetUserId);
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
            Customer c = customerDao.findByUserId(user.getId()).orElse(null);
            if (c != null) {
                customerId = c.getId();
                driverLicenseNumber = c.getDriverLicenseNumber();
                licenseExpiryDate = c.getLicenseExpiryDate();
                address = c.getAddress();
            }
        } else if (user.getRoleName() == RoleName.STAFF) {
            Staff s = staffDao.findByUserId(user.getId()).orElse(null);
            if (s != null) {
                staffId = s.getId();
                employeeCode = s.getEmployeeCode();
                branchLocation = s.getBranchLocation();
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
}
