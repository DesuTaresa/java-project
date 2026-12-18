package com.carrental.dao;

import com.carrental.model.Reservation;
import com.carrental.model.ReservationStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ReservationDao {

    boolean hasOverlappingBlocking(long vehicleId, LocalDate pickupDate, LocalDate returnDate);

    boolean hasOverlapping(
            Connection conn,
            long vehicleId,
            LocalDate pickupDate,
            LocalDate returnDate,
            boolean approvedAndActiveOnly,
            Long excludeReservationId
    ) throws SQLException;

    long create(Connection conn, Reservation reservation) throws SQLException;

    Optional<Reservation> findById(long id);

    Optional<Reservation> findByIdForUpdate(Connection conn, long id) throws SQLException;

    List<Reservation> findByCustomerId(long customerId);

    List<Reservation> findAll(ReservationStatus status, LocalDate fromDate, LocalDate toDate);

    void updateStatus(
            Connection conn,
            long id,
            ReservationStatus status,
            Long reviewedByStaffId,
            String rejectionReason
    ) throws SQLException;
}
