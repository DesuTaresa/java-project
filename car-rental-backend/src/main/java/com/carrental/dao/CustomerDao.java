package com.carrental.dao;

import com.carrental.model.Customer;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Data Access Object contract for customer profiles.
 */
public interface CustomerDao {

    Optional<Customer> findByUserId(long userId);

    /**
     * Inserts a customer profile within a caller-managed transaction and returns the generated ID.
     */
    long create(Connection conn, Customer customer) throws SQLException;
}
