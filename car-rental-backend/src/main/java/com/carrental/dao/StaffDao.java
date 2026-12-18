package com.carrental.dao;

import com.carrental.dto.response.StaffSummaryResponse;
import com.carrental.model.Staff;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object contract for staff profiles.
 */
public interface StaffDao {

    Optional<Staff> findByUserId(long userId);

    long create(Connection conn, Staff staff) throws SQLException;

    List<StaffSummaryResponse> findAllWithUser();
}
