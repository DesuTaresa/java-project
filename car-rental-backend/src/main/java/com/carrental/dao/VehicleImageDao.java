package com.carrental.dao;

import com.carrental.model.VehicleImage;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

public interface VehicleImageDao {

    List<VehicleImage> findByVehicleId(long vehicleId);

    void clearPrimaryFlags(Connection conn, long vehicleId) throws SQLException;

    long create(Connection conn, VehicleImage image) throws SQLException;

    boolean delete(long vehicleId, long imageId);
}
