package com.carrental.service;

import com.carrental.dao.CustomerDao;
import com.carrental.dao.ReservationDao;
import com.carrental.dao.VehicleDao;
import com.carrental.dto.request.CreateReservationRequest;
import com.carrental.dto.request.RejectReservationRequest;
import com.carrental.dto.response.AvailabilityResponse;
import com.carrental.dto.response.ReservationResponse;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReservationServiceTest {

    @Mock private ReservationDao reservationDao;
    @Mock private VehicleDao vehicleDao;
    @Mock private CustomerDao customerDao;
    @Mock private Connection connection;

    private ReservationService service;

    private final LocalDate pickup = LocalDate.now().plusDays(3);
    private final LocalDate ret = LocalDate.now().plusDays(6);

    @BeforeEach
    void setUp() {
        service = new ReservationService(reservationDao, vehicleDao, customerDao, () -> connection);
    }

    private Vehicle sampleVehicle(VehicleStatus status) {
        Vehicle v = new Vehicle();
        v.setId(2L);
        v.setMake("Honda");
        v.setModel("Accord");
        v.setYear(2024);
        v.setLicensePlate("ABC-102");
        v.setDailyRate(new BigDecimal("65.00"));
        v.setStatus(status);
        return v;
    }

    private Customer sampleCustomer(long id, LocalDate licenseExpiry) {
        Customer c = new Customer();
        c.setId(id);
        c.setUserId(10L);
        c.setLicenseExpiryDate(licenseExpiry);
        return c;
    }

    private Reservation sampleReservation(long id, long customerId, ReservationStatus status) {
        Reservation r = new Reservation();
        r.setId(id);
        r.setCustomerId(customerId);
        r.setCustomerName("Jane Doe");
        r.setCustomerEmail("jane@example.com");
        r.setVehicleId(2L);
        r.setVehicleMake("Honda");
        r.setVehicleModel("Accord");
        r.setVehicleYear(2024);
        r.setLicensePlate("ABC-102");
        r.setPickupDate(pickup);
        r.setReturnDate(ret);
        r.setDailyRateSnapshot(new BigDecimal("65.00"));
        r.setTotalEstimatedCost(new BigDecimal("195.00"));
        r.setStatus(status);
        return r;
    }

    @Test
    void checkAvailabilityShouldCalculateCostAndDetectConflicts() {
        when(vehicleDao.findById(2L)).thenReturn(Optional.of(sampleVehicle(VehicleStatus.AVAILABLE)));
        when(reservationDao.hasOverlappingBlocking(2L, pickup, ret)).thenReturn(false);

        AvailabilityResponse ok = service.checkAvailability(2L, pickup, ret);
        assertTrue(ok.available());
        assertEquals(3L, ok.rentalDays());
        assertEquals(new BigDecimal("195.00"), ok.estimatedCost());

        when(reservationDao.hasOverlappingBlocking(2L, pickup, ret)).thenReturn(true);
        AvailabilityResponse busy = service.checkAvailability(2L, pickup, ret);
        assertFalse(busy.available());
        assertNotNull(busy.reason());

        when(vehicleDao.findById(2L)).thenReturn(Optional.of(sampleVehicle(VehicleStatus.MAINTENANCE)));
        AvailabilityResponse maint = service.checkAvailability(2L, pickup, ret);
        assertFalse(maint.available());
        assertTrue(maint.reason().toLowerCase().contains("maintenance"));
    }

    @Test
    void checkAvailabilityShouldRejectPastPickupDate() {
        assertThrows(ValidationException.class,
                () -> service.checkAvailability(2L, LocalDate.now().minusDays(1), ret));
    }

    @Test
    void createReservationShouldLockVehicleSnapshotRateAndCommit() throws Exception {
        when(customerDao.findByUserId(10L)).thenReturn(Optional.of(sampleCustomer(20L, ret.plusYears(1))));
        when(connection.getAutoCommit()).thenReturn(true);
        when(vehicleDao.findByIdForUpdate(connection, 2L)).thenReturn(Optional.of(sampleVehicle(VehicleStatus.AVAILABLE)));
        when(reservationDao.hasOverlapping(connection, 2L, pickup, ret, false, null)).thenReturn(false);
        when(reservationDao.create(eq(connection), any(Reservation.class))).thenAnswer(inv -> {
            Reservation r = inv.getArgument(1);
            assertEquals(new BigDecimal("65.00"), r.getDailyRateSnapshot());
            assertEquals(new BigDecimal("195.00"), r.getTotalEstimatedCost());
            assertEquals(ReservationStatus.PENDING, r.getStatus());
            return 101L;
        });
        when(reservationDao.findById(101L)).thenReturn(Optional.of(sampleReservation(101L, 20L, ReservationStatus.PENDING)));

        ReservationResponse res = service.createReservation(
                10L, new CreateReservationRequest(2L, pickup, ret, "Child seat")
        );

        assertEquals(101L, res.id());
        assertEquals(new BigDecimal("195.00"), res.totalEstimatedCost());
        verify(vehicleDao).findByIdForUpdate(connection, 2L);
        verify(connection).commit();
    }

    @Test
    void createReservationShouldThrowConflictAndRollbackOnOverlap() throws Exception {
        when(customerDao.findByUserId(10L)).thenReturn(Optional.of(sampleCustomer(20L, ret.plusYears(1))));
        when(connection.getAutoCommit()).thenReturn(true);
        when(vehicleDao.findByIdForUpdate(connection, 2L)).thenReturn(Optional.of(sampleVehicle(VehicleStatus.AVAILABLE)));
        when(reservationDao.hasOverlapping(connection, 2L, pickup, ret, false, null)).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.createReservation(10L, new CreateReservationRequest(2L, pickup, ret, null)));

        verify(connection).rollback();
        verify(connection, never()).commit();
    }

    @Test
    void createReservationShouldRejectExpiredLicenseBeforeReturnDate() {
        when(customerDao.findByUserId(10L)).thenReturn(Optional.of(sampleCustomer(20L, pickup.plusDays(1))));

        assertThrows(ValidationException.class,
                () -> service.createReservation(10L, new CreateReservationRequest(2L, pickup, ret, null)));
        verifyNoInteractions(reservationDao);
    }

    @Test
    void approveShouldLockVehicleBeforeReservationAndAllowNullStaffIdForAdmin() throws Exception {
        Reservation pending = sampleReservation(101L, 20L, ReservationStatus.PENDING);
        Reservation approved = sampleReservation(101L, 20L, ReservationStatus.APPROVED);

        when(reservationDao.findById(101L)).thenReturn(Optional.of(pending), Optional.of(approved));
        when(connection.getAutoCommit()).thenReturn(true);
        when(vehicleDao.findByIdForUpdate(connection, 2L)).thenReturn(Optional.of(sampleVehicle(VehicleStatus.AVAILABLE)));
        when(reservationDao.findByIdForUpdate(connection, 101L)).thenReturn(Optional.of(pending));
        when(reservationDao.hasOverlapping(connection, 2L, pickup, ret, true, 101L)).thenReturn(false);

        ReservationResponse res = service.approve(101L, null);
        assertEquals(ReservationStatus.APPROVED, res.status());

        InOrder order = inOrder(vehicleDao, reservationDao);
        order.verify(vehicleDao).findByIdForUpdate(connection, 2L);
        order.verify(reservationDao).findByIdForUpdate(connection, 101L);
        verify(reservationDao).updateStatus(connection, 101L, ReservationStatus.APPROVED, null, null);
    }

    @Test
    void approveShouldRejectNonPendingReservation() throws Exception {
        Reservation cancelled = sampleReservation(101L, 20L, ReservationStatus.CANCELLED);
        when(reservationDao.findById(101L)).thenReturn(Optional.of(cancelled));
        when(connection.getAutoCommit()).thenReturn(true);
        when(vehicleDao.findByIdForUpdate(connection, 2L)).thenReturn(Optional.of(sampleVehicle(VehicleStatus.AVAILABLE)));
        when(reservationDao.findByIdForUpdate(connection, 101L)).thenReturn(Optional.of(cancelled));

        assertThrows(ConflictException.class, () -> service.approve(101L, 5L));
        verify(connection).rollback();
    }

    @Test
    void rejectShouldRequireReason() {
        assertThrows(ValidationException.class,
                () -> service.reject(101L, 5L, new RejectReservationRequest("   ")));
    }

    @Test
    void cancelShouldEnforceOwnershipAndEligibleStatus() throws Exception {
        when(customerDao.findByUserId(10L)).thenReturn(Optional.of(sampleCustomer(20L, ret.plusYears(1))));
        when(connection.getAutoCommit()).thenReturn(true);

        // Other customer's booking -> 403
        when(reservationDao.findByIdForUpdate(connection, 101L))
                .thenReturn(Optional.of(sampleReservation(101L, 999L, ReservationStatus.PENDING)));
        assertThrows(ForbiddenException.class, () -> service.cancel(101L, 10L));

        // Active rental -> 409
        when(reservationDao.findByIdForUpdate(connection, 101L))
                .thenReturn(Optional.of(sampleReservation(101L, 20L, ReservationStatus.ACTIVE)));
        assertThrows(ConflictException.class, () -> service.cancel(101L, 10L));

        // Own APPROVED booking -> CANCELLED
        when(reservationDao.findByIdForUpdate(connection, 101L))
                .thenReturn(Optional.of(sampleReservation(101L, 20L, ReservationStatus.APPROVED)));
        when(reservationDao.findById(101L))
                .thenReturn(Optional.of(sampleReservation(101L, 20L, ReservationStatus.CANCELLED)));

        ReservationResponse res = service.cancel(101L, 10L);
        assertEquals(ReservationStatus.CANCELLED, res.status());
    }

    @Test
    void getByIdShouldBlockCustomerViewingAnotherCustomersBooking() {
        when(reservationDao.findById(101L))
                .thenReturn(Optional.of(sampleReservation(101L, 999L, ReservationStatus.PENDING)));
        when(customerDao.findByUserId(10L)).thenReturn(Optional.of(sampleCustomer(20L, ret.plusYears(1))));

        assertThrows(ForbiddenException.class, () -> service.getById(101L, 10L, RoleName.CUSTOMER));
    }
}
