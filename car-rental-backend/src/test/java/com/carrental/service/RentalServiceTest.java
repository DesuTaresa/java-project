package com.carrental.service;

import com.carrental.dao.*;
import com.carrental.dto.request.MaintenanceRequest;
import com.carrental.dto.request.PickupRequest;
import com.carrental.dto.request.ReturnRequest;
import com.carrental.dto.response.MaintenanceResponse;
import com.carrental.dto.response.RentalRecordResponse;
import com.carrental.exception.ConflictException;
import com.carrental.exception.ForbiddenException;
import com.carrental.exception.ValidationException;
import com.carrental.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RentalServiceTest {

    @Mock private RentalRecordDao rentalRecordDao;
    @Mock private ReservationDao reservationDao;
    @Mock private VehicleDao vehicleDao;
    @Mock private CustomerDao customerDao;
    @Mock private VehicleMaintenanceDao maintenanceDao;
    @Mock private Connection connection;

    private RentalService service;

    @BeforeEach
    void setUp() {
        service = new RentalService(rentalRecordDao, reservationDao, vehicleDao,
                customerDao, maintenanceDao, () -> connection);
    }

    private Vehicle vehicle(int mileage, VehicleStatus status) {
        Vehicle v = new Vehicle();
        v.setId(2L);
        v.setMake("Honda");
        v.setModel("Accord");
        v.setYear(2024);
        v.setLicensePlate("ABC-102");
        v.setCurrentMileage(mileage);
        v.setDailyRate(new BigDecimal("100.00"));
        v.setStatus(status);
        return v;
    }

    private Reservation reservation(ReservationStatus status) {
        Reservation r = new Reservation();
        r.setId(10L);
        r.setCustomerId(20L);
        r.setVehicleId(2L);
        r.setReviewedByStaffId(5L);
        r.setPickupDate(LocalDate.of(2026, 12, 20));
        r.setReturnDate(LocalDate.of(2026, 12, 23));
        r.setDailyRateSnapshot(new BigDecimal("100.00"));
        r.setTotalEstimatedCost(new BigDecimal("300.00"));
        r.setStatus(status);
        return r;
    }

    private RentalRecord activeRental() {
        RentalRecord rr = new RentalRecord();
        rr.setId(50L);
        rr.setReservationId(10L);
        rr.setCustomerId(20L);
        rr.setCustomerName("Jane Doe");
        rr.setVehicleId(2L);
        rr.setVehicleMake("Honda");
        rr.setVehicleModel("Accord");
        rr.setVehicleYear(2024);
        rr.setLicensePlate("ABC-102");
        rr.setScheduledPickupDate(LocalDate.of(2026, 12, 20));
        rr.setScheduledReturnDate(LocalDate.of(2026, 12, 23));
        rr.setPickupStaffId(5L);
        rr.setPickupMileage(8200);
        rr.setPickupConditionNotes("Clean interior, no scratches");
        rr.setTotalEstimatedCost(new BigDecimal("300.00"));
        rr.setStatus(RentalStatus.ACTIVE);
        return rr;
    }

    @Test
    void recordPickupShouldRequireStaffProfileAndApprovedStatus() throws Exception {
        assertThrows(ForbiddenException.class,
                () -> service.recordPickup(null, new PickupRequest(10L, 8200, "Good")));

        when(reservationDao.findById(10L)).thenReturn(Optional.of(reservation(ReservationStatus.PENDING)));
        when(connection.getAutoCommit()).thenReturn(true);
        when(vehicleDao.findByIdForUpdate(connection, 2L)).thenReturn(Optional.of(vehicle(8200, VehicleStatus.AVAILABLE)));
        when(reservationDao.findByIdForUpdate(connection, 10L)).thenReturn(Optional.of(reservation(ReservationStatus.PENDING)));

        assertThrows(ConflictException.class,
                () -> service.recordPickup(5L, new PickupRequest(10L, 8200, "Clean")));
        verify(connection).rollback();
    }

    @Test
    void recordPickupShouldCreateActiveRentalAndRejectLowerMileage() throws Exception {
        when(reservationDao.findById(10L)).thenReturn(Optional.of(reservation(ReservationStatus.APPROVED)));
        when(connection.getAutoCommit()).thenReturn(true);
        when(vehicleDao.findByIdForUpdate(connection, 2L)).thenReturn(Optional.of(vehicle(8200, VehicleStatus.AVAILABLE)));
        when(reservationDao.findByIdForUpdate(connection, 10L)).thenReturn(Optional.of(reservation(ReservationStatus.APPROVED)));

        assertThrows(ValidationException.class,
                () -> service.recordPickup(5L, new PickupRequest(10L, 8100, "Clean")));

        when(rentalRecordDao.findByReservationId(connection, 10L)).thenReturn(Optional.empty());
        when(rentalRecordDao.create(eq(connection), any(RentalRecord.class))).thenReturn(50L);
        when(rentalRecordDao.findById(50L)).thenReturn(Optional.of(activeRental()));

        RentalRecordResponse res = service.recordPickup(5L, new PickupRequest(10L, 8250, "Clean exterior"));
        assertEquals(50L, res.id());
        assertEquals(RentalStatus.ACTIVE, res.status());
        verify(reservationDao).updateStatus(connection, 10L, ReservationStatus.ACTIVE, 5L, null);
        verify(vehicleDao).updateMileageAndStatus(connection, 2L, 8250, VehicleStatus.AVAILABLE);
    }

    @Test
    void recordReturnShouldCalculateLateFeeDamageFeeAndMarkMaintenance() throws Exception {
        RentalRecord active = activeRental();
        RentalRecord completed = activeRental();
        completed.setStatus(RentalStatus.COMPLETED);
        completed.setLateFee(new BigDecimal("300.00"));
        completed.setDamageFee(new BigDecimal("75.00"));
        completed.setFinalTotalCost(new BigDecimal("675.00"));

        when(rentalRecordDao.findById(50L)).thenReturn(Optional.of(active), Optional.of(completed));
        when(connection.getAutoCommit()).thenReturn(true);
        when(vehicleDao.findByIdForUpdate(connection, 2L)).thenReturn(Optional.of(vehicle(8200, VehicleStatus.AVAILABLE)));
        when(reservationDao.findByIdForUpdate(connection, 10L)).thenReturn(Optional.of(reservation(ReservationStatus.ACTIVE)));
        when(rentalRecordDao.findByIdForUpdate(connection, 50L)).thenReturn(Optional.of(active));

        // Returned 2 days late (Dec 25 vs Dec 23): 100.00 * 1.50 * 2 = 300.00 late fee
        ReturnRequest req = new ReturnRequest(
                8550,
                "Minor bumper dent",
                new BigDecimal("75.00"),
                LocalDateTime.of(2026, 12, 25, 14, 0),
                true
        );

        RentalRecordResponse res = service.recordReturn(50L, 5L, req);
        assertEquals(new BigDecimal("300.00"), res.lateFee());
        assertEquals(new BigDecimal("675.00"), res.finalTotalCost());

        InOrder order = inOrder(vehicleDao, reservationDao, rentalRecordDao);
        order.verify(vehicleDao).findByIdForUpdate(connection, 2L);
        order.verify(reservationDao).findByIdForUpdate(connection, 10L);
        order.verify(rentalRecordDao).findByIdForUpdate(connection, 50L);

        verify(vehicleDao).updateMileageAndStatus(connection, 2L, 8550, VehicleStatus.MAINTENANCE);
        verify(reservationDao).updateStatus(connection, 10L, ReservationStatus.COMPLETED, 5L, null);
    }

    @Test
    void recordReturnShouldRejectReturnMileageBelowPickupMileage() throws Exception {
        RentalRecord active = activeRental();
        when(rentalRecordDao.findById(50L)).thenReturn(Optional.of(active));
        when(connection.getAutoCommit()).thenReturn(true);
        when(vehicleDao.findByIdForUpdate(connection, 2L)).thenReturn(Optional.of(vehicle(8200, VehicleStatus.AVAILABLE)));
        when(reservationDao.findByIdForUpdate(connection, 10L)).thenReturn(Optional.of(reservation(ReservationStatus.ACTIVE)));
        when(rentalRecordDao.findByIdForUpdate(connection, 50L)).thenReturn(Optional.of(active));

        assertThrows(ValidationException.class, () -> service.recordReturn(
                50L, 5L, new ReturnRequest(8100, "Looks fine", BigDecimal.ZERO, null, false)));
    }

    @Test
    void reportMaintenanceShouldSetVehicleToMaintenanceAndRejectRetired() throws Exception {
        when(connection.getAutoCommit()).thenReturn(true);
        when(vehicleDao.findByIdForUpdate(connection, 2L)).thenReturn(Optional.of(vehicle(8200, VehicleStatus.RETIRED)));

        assertThrows(ConflictException.class, () -> service.reportMaintenance(
                5L, new MaintenanceRequest(2L, "Brake pad replacement", LocalDate.now(), null, new BigDecimal("180.00"))));

        when(vehicleDao.findByIdForUpdate(connection, 2L)).thenReturn(Optional.of(vehicle(8200, VehicleStatus.AVAILABLE)));
        when(maintenanceDao.create(eq(connection), any(VehicleMaintenance.class))).thenReturn(9L);

        MaintenanceResponse res = service.reportMaintenance(
                5L, new MaintenanceRequest(2L, "Oil change", LocalDate.now(), null, new BigDecimal("60.00")));
        assertEquals(9L, res.id());
        assertEquals(MaintenanceStatus.REPORTED, res.status());
        verify(vehicleDao).updateMileageAndStatus(connection, 2L, 8200, VehicleStatus.MAINTENANCE);
    }

    @Test
    void calculateLateFeeShouldReturnZeroWhenOnTimeOrEarly() {
        assertEquals(new BigDecimal("0.00"),
                service.calculateLateFee(LocalDate.of(2026, 12, 23), LocalDate.of(2026, 12, 23), new BigDecimal("65.00")));
        assertEquals(new BigDecimal("0.00"),
                service.calculateLateFee(LocalDate.of(2026, 12, 23), LocalDate.of(2026, 12, 22), new BigDecimal("65.00")));
        assertEquals(new BigDecimal("195.00"),
                service.calculateLateFee(LocalDate.of(2026, 12, 23), LocalDate.of(2026, 12, 25), new BigDecimal("65.00")));
    }
}
