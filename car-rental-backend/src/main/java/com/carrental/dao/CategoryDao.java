package com.carrental.dao;

import com.carrental.model.VehicleCategory;

import java.util.List;
import java.util.Optional;

public interface CategoryDao {

    List<VehicleCategory> findAll();

    Optional<VehicleCategory> findById(long id);

    long create(VehicleCategory category);

    boolean update(VehicleCategory category);

    boolean delete(long id);
}
