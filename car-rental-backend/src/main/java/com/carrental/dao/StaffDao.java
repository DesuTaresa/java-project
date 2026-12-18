package com.carrental.dao;

import com.carrental.model.Staff;

import java.util.Optional;

/**
 * Data Access Object contract for staff profiles.
 */
public interface StaffDao {

    Optional<Staff> findByUserId(long userId);
}
