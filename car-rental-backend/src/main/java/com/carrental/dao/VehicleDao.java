package com.carrental.dao;

import com.carrental.dto.request.VehicleFilter;
import com.carrental.model.Vehicle;
import com.carrental.model.VehicleStatus;

import java.util.List;
import java.util.Optional;

public interface VehicleDao {

    List<Vehicle> findAll(VehicleFilter filter);

    Optional<Vehicle> findById(long id);

    long create(Vehicle vehicle);

    boolean update(Vehicle vehicle);

    boolean updateStatus(long id, VehicleStatus status);

    /**
     * Attempts hard delete. Returns true if deleted, false if row did not exist.
     * Throws ConflictException when reservation/maintenance history prevents deletion.
     */
    boolean deleteHard(long id);
}
