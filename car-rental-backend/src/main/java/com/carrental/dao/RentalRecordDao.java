package com.carrental.dao;

import com.carrental.model.RentalRecord;
import com.carrental.model.RentalStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface RentalRecordDao {

    long create(Connection conn, RentalRecord record) throws SQLException;

    Optional<RentalRecord> findById(long id);

    Optional<RentalRecord> findByIdForUpdate(Connection conn, long id) throws SQLException;

    Optional<RentalRecord> findByReservationId(Connection conn, long reservationId) throws SQLException;

    void completeReturn(Connection conn, RentalRecord record) throws SQLException;

    List<RentalRecord> findAll(RentalStatus status);

    List<RentalRecord> findByCustomerId(long customerId);
}
