package com.carrental.dao;

import com.carrental.model.User;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Optional;

/**
 * Data Access Object contract for user accounts.
 */
public interface UserDao {

    Optional<User> findByEmail(String email);

    Optional<User> findById(long id);

    /**
     * Inserts a new user within a caller-managed transaction and returns the generated ID.
     */
    long create(Connection conn, User user) throws SQLException;

    void updateProfile(Connection conn, long userId, String fullName, String phone) throws SQLException;

    boolean updateActiveStatus(long userId, boolean active);
}
