package com.carrental.dao;

import com.carrental.dto.request.VehicleFilter;
import com.carrental.model.Vehicle;
import com.carrental.model.VehicleStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface VehicleDao {

    List<Vehicle> findAll(VehicleFilter filter);

    Optional<Vehicle> findById(long id);

    /**
     * Locks the vehicle row (SELECT ... FOR UPDATE) inside a caller-managed transaction
     * to prevent concurrent double-booking race conditions.
     */
    Optional<Vehicle> findByIdForUpdate(Connection conn, long id) throws SQLException;

    long create(Vehicle vehicle);

    boolean update(Vehicle vehicle);

    boolean updateStatus(long id, VehicleStatus status);

    void updateMileageAndStatus(Connection conn, long id, int mileage, VehicleStatus status) throws SQLException;

    /**
     * Attempts hard delete. Returns true if deleted, false if row did not exist.
     * Throws ConflictException when reservation/maintenance history prevents deletion.
     */
    boolean deleteHard(long id);
}
