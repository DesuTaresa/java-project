package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.CustomerDao;
import com.carrental.dto.response.CustomerSummaryResponse;
import com.carrental.exception.DataAccessException;
import com.carrental.model.Customer;
import com.carrental.util.JdbcUtil;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC implementation of CustomerDao.
 */
public class JdbcCustomerDao implements CustomerDao {

    private static final String SELECT_BY_USER_ID_SQL = """
            SELECT id, user_id, driver_license_number, license_expiry_date, address, created_at, updated_at
            FROM customers
            WHERE user_id = ?
            """;

    private static final String INSERT_SQL = """
            INSERT INTO customers (user_id, driver_license_number, license_expiry_date, address)
            VALUES (?, ?, ?, ?)
            """;

    private static final String UPDATE_PROFILE_SQL = """
            UPDATE customers
            SET driver_license_number = ?, license_expiry_date = ?, address = ?
            WHERE user_id = ?
            """;

    private static final String SELECT_ALL_WITH_USER_SQL = """
            SELECT c.id AS customer_id, u.id AS user_id, u.full_name, u.email, u.phone,
                   u.is_active, c.driver_license_number, c.license_expiry_date, c.address,
                   u.created_at
            FROM customers c
            INNER JOIN users u ON u.id = c.user_id
            ORDER BY u.created_at DESC, c.id DESC
            """;

    @Override
    public Optional<Customer> findByUserId(long userId) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_BY_USER_ID_SQL)) {

            stmt.setLong(1, userId);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? Optional.of(mapRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to fetch customer profile", e);
        }
    }

    @Override
    public long create(Connection conn, Customer customer) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {
            stmt.setLong(1, customer.getUserId());
            stmt.setString(2, customer.getDriverLicenseNumber());
            stmt.setDate(3, Date.valueOf(customer.getLicenseExpiryDate()));
            stmt.setString(4, customer.getAddress());

            stmt.executeUpdate();
            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("Creating customer failed: no generated ID returned");
                }
                long id = keys.getLong(1);
                customer.setId(id);
                return id;
            }
        }
    }

    @Override
    public void updateProfile(
            Connection conn,
            long userId,
            String driverLicenseNumber,
            LocalDate licenseExpiryDate,
            String address
    ) throws SQLException {
        try (PreparedStatement stmt = conn.prepareStatement(UPDATE_PROFILE_SQL)) {
            stmt.setString(1, driverLicenseNumber);
            stmt.setDate(2, Date.valueOf(licenseExpiryDate));
            stmt.setString(3, address);
            stmt.setLong(4, userId);
            stmt.executeUpdate();
        }
    }

    @Override
    public List<CustomerSummaryResponse> findAllWithUser() {
        List<CustomerSummaryResponse> list = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(SELECT_ALL_WITH_USER_SQL);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                list.add(new CustomerSummaryResponse(
                        rs.getLong("customer_id"),
                        rs.getLong("user_id"),
                        rs.getString("full_name"),
                        rs.getString("email"),
                        rs.getString("phone"),
                        rs.getBoolean("is_active"),
                        rs.getString("driver_license_number"),
                        JdbcUtil.toLocalDate(rs.getDate("license_expiry_date")),
                        rs.getString("address"),
                        JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at"))
                ));
            }
            return list;
        } catch (SQLException e) {
            throw new DataAccessException("Failed to list customers", e);
        }
    }

    private Customer mapRow(ResultSet rs) throws SQLException {
        Customer customer = new Customer();
        customer.setId(rs.getLong("id"));
        customer.setUserId(rs.getLong("user_id"));
        customer.setDriverLicenseNumber(rs.getString("driver_license_number"));
        customer.setLicenseExpiryDate(JdbcUtil.toLocalDate(rs.getDate("license_expiry_date")));
        customer.setAddress(rs.getString("address"));
        customer.setCreatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("created_at")));
        customer.setUpdatedAt(JdbcUtil.toLocalDateTime(rs.getTimestamp("updated_at")));
        return customer;
    }
}
