package com.carrental.dao;

import com.carrental.model.MaintenanceStatus;
import com.carrental.model.VehicleMaintenance;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public interface VehicleMaintenanceDao {

    long create(Connection conn, VehicleMaintenance maintenance) throws SQLException;

    List<VehicleMaintenance> findAll(Long vehicleId, MaintenanceStatus status);
}
