package com.carrental.dao.jdbc;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.CustomerDao;
import com.carrental.exception.DataAccessException;
import com.carrental.model.Customer;
import com.carrental.util.JdbcUtil;

import java.sql.*;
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
