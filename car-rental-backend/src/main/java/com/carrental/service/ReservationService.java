package com.carrental.service;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.CustomerDao;
import com.carrental.dao.ReservationDao;
import com.carrental.dao.VehicleDao;
import com.carrental.dto.request.CreateReservationRequest;
import com.carrental.dto.request.RejectReservationRequest;
import com.carrental.dto.response.AvailabilityResponse;
import com.carrental.dto.response.ReservationResponse;
import com.carrental.exception.ConflictException;
import com.carrental.exception.ForbiddenException;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.exception.ValidationException;
import com.carrental.model.*;
import com.carrental.util.JdbcUtil;
import com.carrental.util.ValidationUtil;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Supplier;

/**
 * Handles availability checking, cost calculation, concurrency-safe booking creation
 * (SELECT ... FOR UPDATE), and strict reservation lifecycle transitions.
 */
public class ReservationService {

    private final ReservationDao reservationDao;
    private final VehicleDao vehicleDao;
    private final CustomerDao customerDao;
    private final Supplier<Connection> connectionSupplier;

    public ReservationService(ReservationDao reservationDao, VehicleDao vehicleDao, CustomerDao customerDao) {
        this(reservationDao, vehicleDao, customerDao, DatabaseConfig::getConnection);
    }

    public ReservationService(
            ReservationDao reservationDao,
            VehicleDao vehicleDao,
            CustomerDao customerDao,
            Supplier<Connection> connectionSupplier
    ) {
        this.reservationDao = reservationDao;
        this.vehicleDao = vehicleDao;
        this.customerDao = customerDao;
        this.connectionSupplier = connectionSupplier;
    }

    public AvailabilityResponse checkAvailability(long vehicleId, LocalDate pickupDate, LocalDate returnDate) {
        validateBookingDates(pickupDate, returnDate);

        Vehicle vehicle = vehicleDao.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + vehicleId));

        long days = ChronoUnit.DAYS.between(pickupDate, returnDate);
        BigDecimal estimatedCost = calculateTotal(vehicle.getDailyRate(), days);
        String vehicleName = vehicle.getYear() + " " + vehicle.getMake() + " " + vehicle.getModel();

        if (vehicle.getStatus() == VehicleStatus.MAINTENANCE) {
            return new AvailabilityResponse(vehicleId, vehicleName, false,
                    "Vehicle is currently under maintenance", pickupDate, returnDate,
                    days, vehicle.getDailyRate(), estimatedCost);
        }
        if (vehicle.getStatus() == VehicleStatus.RETIRED) {
            return new AvailabilityResponse(vehicleId, vehicleName, false,
                    "Vehicle is retired and no longer available for booking", pickupDate, returnDate,
                    days, vehicle.getDailyRate(), estimatedCost);
        }

        boolean overlaps = reservationDao.hasOverlappingBlocking(vehicleId, pickupDate, returnDate);
        if (overlaps) {
            return new AvailabilityResponse(vehicleId, vehicleName, false,
                    "Vehicle is already reserved for the selected dates", pickupDate, returnDate,
                    days, vehicle.getDailyRate(), estimatedCost);
        }

        return new AvailabilityResponse(vehicleId, vehicleName, true,
                null, pickupDate, returnDate, days, vehicle.getDailyRate(), estimatedCost);
    }

    public ReservationResponse createReservation(long userId, CreateReservationRequest req) {
        if (req == null) {
            throw new ValidationException("Request body is required");
        }
        ValidationUtil.validator()
                .notNull("vehicleId", req.vehicleId(), "Vehicle ID is required")
                .check(req.vehicleId() == null || req.vehicleId() > 0, "vehicleId", "Vehicle ID must be positive")
                .maxLength("notes", req.notes(), 500)
                .validate();
        validateBookingDates(req.pickupDate(), req.returnDate());

        Customer customer = requireCustomerByUserId(userId);
        if (customer.getLicenseExpiryDate() != null && customer.getLicenseExpiryDate().isBefore(req.returnDate())) {
            throw new ValidationException("Driver license must remain valid through the return date");
        }

        long days = ChronoUnit.DAYS.between(req.pickupDate(), req.returnDate());

        long createdId = JdbcUtil.inTransaction(connectionSupplier, conn -> {
            // Lock target vehicle row first to serialize concurrent booking requests
            Vehicle vehicle = vehicleDao.findByIdForUpdate(conn, req.vehicleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + req.vehicleId()));

            if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
                throw new ConflictException("Vehicle is not available for reservation (status: " + vehicle.getStatus() + ")");
            }

            if (reservationDao.hasOverlapping(conn, vehicle.getId(), req.pickupDate(), req.returnDate(), false, null)) {
                throw new ConflictException("Vehicle is already reserved for the selected dates");
            }

            BigDecimal rateSnapshot = vehicle.getDailyRate().setScale(2, RoundingMode.HALF_UP);
            BigDecimal estimatedCost = calculateTotal(rateSnapshot, days);

            Reservation r = new Reservation();
            r.setCustomerId(customer.getId());
            r.setVehicleId(vehicle.getId());
            r.setPickupDate(req.pickupDate());
            r.setReturnDate(req.returnDate());
            r.setDailyRateSnapshot(rateSnapshot);
            r.setTotalEstimatedCost(estimatedCost);
            r.setStatus(ReservationStatus.PENDING);
            r.setNotes(req.notes() == null || req.notes().isBlank() ? null : req.notes().trim());

            return reservationDao.create(conn, r);
        });

        return reservationDao.findById(createdId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found after creation"));
    }

    public ReservationResponse approve(long reservationId, Long reviewerStaffId) {
        // Read vehicleId first so transaction locks follow consistent order: vehicles -> reservations
        long vehicleId = reservationDao.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + reservationId))
                .getVehicleId();

        JdbcUtil.inTransaction(connectionSupplier, conn -> {
            Vehicle vehicle = vehicleDao.findByIdForUpdate(conn, vehicleId)
                    .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + vehicleId));

            Reservation reservation = reservationDao.findByIdForUpdate(conn, reservationId)
                    .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + reservationId));

            if (reservation.getStatus() != ReservationStatus.PENDING) {
                throw new ConflictException("Only PENDING reservations can be approved (current: " + reservation.getStatus() + ")");
            }
            if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
                throw new ConflictException("Cannot approve reservation because vehicle is " + vehicle.getStatus());
            }
            if (reservationDao.hasOverlapping(conn, vehicleId,
                    reservation.getPickupDate(), reservation.getReturnDate(), true, reservationId)) {
                throw new ConflictException("Cannot approve reservation due to an overlapping approved or active booking");
            }

            reservationDao.updateStatus(conn, reservationId, ReservationStatus.APPROVED, reviewerStaffId, null);
            return null;
        });

        return reservationDao.findById(reservationId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));
    }

    public ReservationResponse reject(long reservationId, Long reviewerStaffId, RejectReservationRequest req) {
        if (req == null) {
            throw new ValidationException("Request body is required");
        }
        ValidationUtil.validator()
                .notBlank("rejectionReason", req.rejectionReason(), "Rejection reason is required")
                .maxLength("rejectionReason", req.rejectionReason(), 255)
                .validate();

        JdbcUtil.inTransaction(connectionSupplier, conn -> {
            Reservation reservation = reservationDao.findByIdForUpdate(conn, reservationId)
                    .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + reservationId));

            if (reservation.getStatus() != ReservationStatus.PENDING) {
                throw new ConflictException("Only PENDING reservations can be rejected (current: " + reservation.getStatus() + ")");
            }

            reservationDao.updateStatus(conn, reservationId, ReservationStatus.REJECTED,
                    reviewerStaffId, req.rejectionReason().trim());
            return null;
        });

        return reservationDao.findById(reservationId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));
    }

    public ReservationResponse cancel(long reservationId, long userId) {
        Customer customer = requireCustomerByUserId(userId);

        JdbcUtil.inTransaction(connectionSupplier, conn -> {
            Reservation reservation = reservationDao.findByIdForUpdate(conn, reservationId)
                    .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + reservationId));

            if (reservation.getCustomerId() != customer.getId()) {
                throw new ForbiddenException("You can only cancel your own reservations");
            }
            if (reservation.getStatus() != ReservationStatus.PENDING
                    && reservation.getStatus() != ReservationStatus.APPROVED) {
                throw new ConflictException("Only PENDING or APPROVED reservations can be cancelled (current: " + reservation.getStatus() + ")");
            }

            reservationDao.updateStatus(conn, reservationId, ReservationStatus.CANCELLED,
                    reservation.getReviewedByStaffId(), null);
            return null;
        });

        return reservationDao.findById(reservationId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));
    }

    public ReservationResponse getById(long reservationId, long userId, RoleName role) {
        Reservation reservation = reservationDao.findById(reservationId)
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + reservationId));

        if (role == RoleName.CUSTOMER) {
            Customer customer = requireCustomerByUserId(userId);
            if (reservation.getCustomerId() != customer.getId()) {
                throw new ForbiddenException("You do not have permission to view this reservation");
            }
        }
        return toResponse(reservation);
    }

    public List<ReservationResponse> listMyReservations(long userId) {
        Customer customer = requireCustomerByUserId(userId);
        return reservationDao.findByCustomerId(customer.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<ReservationResponse> listAll(ReservationStatus status, LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && toDate.isBefore(fromDate)) {
            throw new ValidationException("toDate must not be before fromDate");
        }
        return reservationDao.findAll(status, fromDate, toDate).stream()
                .map(this::toResponse)
                .toList();
    }

    public BigDecimal calculateTotal(BigDecimal dailyRate, long rentalDays) {
        return dailyRate.multiply(BigDecimal.valueOf(rentalDays)).setScale(2, RoundingMode.HALF_UP);
    }

    private void validateBookingDates(LocalDate pickupDate, LocalDate returnDate) {
        ValidationUtil.validator()
                .dateRange("pickupDate", pickupDate, "returnDate", returnDate)
                .check(
                        pickupDate == null || !pickupDate.isBefore(LocalDate.now()),
                        "pickupDate",
                        "Pickup date cannot be in the past"
                )
                .validate();
    }

    private Customer requireCustomerByUserId(long userId) {
        return customerDao.findByUserId(userId)
                .orElseThrow(() -> new ForbiddenException("Customer profile not found for this account"));
    }

    private ReservationResponse toResponse(Reservation r) {
        long days = ChronoUnit.DAYS.between(r.getPickupDate(), r.getReturnDate());
        String vehicleName = r.getVehicleYear() + " " + r.getVehicleMake() + " " + r.getVehicleModel();
        return new ReservationResponse(
                r.getId(),
                r.getCustomerId(),
                r.getCustomerName(),
                r.getCustomerEmail(),
                r.getVehicleId(),
                vehicleName,
                r.getLicensePlate(),
                r.getReviewedByStaffId(),
                r.getPickupDate(),
                r.getReturnDate(),
                days,
                r.getDailyRateSnapshot(),
                r.getTotalEstimatedCost(),
                r.getStatus(),
                r.getRejectionReason(),
                r.getNotes(),
                r.getCreatedAt()
        );
    }
}
