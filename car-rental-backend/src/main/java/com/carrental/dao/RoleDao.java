package com.carrental.dao;

import com.carrental.model.Role;
import com.carrental.model.RoleName;

import java.util.List;
import java.util.Optional;

/**
 * Data Access Object contract for the roles lookup table.
 */
public interface RoleDao {

    List<Role> findAll();

    Optional<Role> findByName(RoleName name);
}
