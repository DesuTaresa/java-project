package com.carrental.service;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.*;
import com.carrental.dto.request.MaintenanceRequest;
import com.carrental.dto.request.PickupRequest;
import com.carrental.dto.request.ReturnRequest;
import com.carrental.dto.response.MaintenanceResponse;
import com.carrental.dto.response.RentalRecordResponse;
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
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.function.Supplier;

/**
 * Coordinates physical vehicle pickup, return inspection, automatic late-fee calculation,
 * vehicle mileage/status synchronization, and maintenance reporting.
 */
public class RentalService {

    private static final BigDecimal LATE_FEE_MULTIPLIER = new BigDecimal("1.50");

    private final RentalRecordDao rentalRecordDao;
    private final ReservationDao reservationDao;
    private final VehicleDao vehicleDao;
    private final CustomerDao customerDao;
    private final VehicleMaintenanceDao maintenanceDao;
    private final Supplier<Connection> connectionSupplier;

    public RentalService(
            RentalRecordDao rentalRecordDao,
            ReservationDao reservationDao,
            VehicleDao vehicleDao,
            CustomerDao customerDao,
            VehicleMaintenanceDao maintenanceDao
    ) {
        this(rentalRecordDao, reservationDao, vehicleDao, customerDao, maintenanceDao, DatabaseConfig::getConnection);
    }

    public RentalService(
            RentalRecordDao rentalRecordDao,
            ReservationDao reservationDao,
            VehicleDao vehicleDao,
            CustomerDao customerDao,
            VehicleMaintenanceDao maintenanceDao,
            Supplier<Connection> connectionSupplier
    ) {
        this.rentalRecordDao = rentalRecordDao;
        this.reservationDao = reservationDao;
        this.vehicleDao = vehicleDao;
        this.customerDao = customerDao;
        this.maintenanceDao = maintenanceDao;
        this.connectionSupplier = connectionSupplier;
    }

    public RentalRecordResponse recordPickup(Long staffId, PickupRequest req) {
        if (staffId == null) {
            throw new ForbiddenException("A staff profile is required to record vehicle pickup");
        }
        if (req == null) {
            throw new ValidationException("Request body is required");
        }
        ValidationUtil.validator()
                .notNull("reservationId", req.reservationId(), "Reservation ID is required")
                .check(req.reservationId() == null || req.reservationId() > 0, "reservationId", "Reservation ID must be positive")
                .notNull("pickupMileage", req.pickupMileage(), "Pickup mileage is required")
                .check(req.pickupMileage() == null || req.pickupMileage() >= 0, "pickupMileage", "Pickup mileage must not be negative")
                .notBlank("pickupConditionNotes", req.pickupConditionNotes(), "Pickup condition notes are required")
                .maxLength("pickupConditionNotes", req.pickupConditionNotes(), 500)
                .validate();

        long vehicleId = reservationDao.findById(req.reservationId())
                .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + req.reservationId()))
                .getVehicleId();

        long rentalId = JdbcUtil.inTransaction(connectionSupplier, conn -> {
            // Consistent lock order: vehicles -> reservations -> rental_records
            Vehicle vehicle = vehicleDao.findByIdForUpdate(conn, vehicleId)
                    .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + vehicleId));
            Reservation reservation = reservationDao.findByIdForUpdate(conn, req.reservationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Reservation not found with id: " + req.reservationId()));

            if (reservation.getStatus() != ReservationStatus.APPROVED) {
                throw new ConflictException("Only APPROVED reservations can be picked up (current: " + reservation.getStatus() + ")");
            }
            if (vehicle.getStatus() != VehicleStatus.AVAILABLE) {
                throw new ConflictException("Vehicle is not AVAILABLE for pickup (current: " + vehicle.getStatus() + ")");
            }
            if (req.pickupMileage() < vehicle.getCurrentMileage()) {
                throw new ValidationException("Pickup mileage cannot be less than vehicle current mileage (" + vehicle.getCurrentMileage() + ")");
            }
            if (rentalRecordDao.findByReservationId(conn, reservation.getId()).isPresent()) {
                throw new ConflictException("A rental record already exists for this reservation");
            }

            RentalRecord rr = new RentalRecord();
            rr.setReservationId(reservation.getId());
            rr.setPickupStaffId(staffId);
            rr.setActualPickupTime(LocalDateTime.now());
            rr.setPickupMileage(req.pickupMileage());
            rr.setPickupConditionNotes(req.pickupConditionNotes().trim());
            rr.setStatus(RentalStatus.ACTIVE);

            long id = rentalRecordDao.create(conn, rr);
            reservationDao.updateStatus(conn, reservation.getId(), ReservationStatus.ACTIVE,
                    reservation.getReviewedByStaffId(), null);
            vehicleDao.updateMileageAndStatus(conn, vehicle.getId(), req.pickupMileage(), VehicleStatus.AVAILABLE);
            return id;
        });

        return rentalRecordDao.findById(rentalId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Rental record not found after pickup"));
    }

    public RentalRecordResponse recordReturn(long rentalId, Long staffId, ReturnRequest req) {
        if (req == null) {
            throw new ValidationException("Request body is required");
        }
        BigDecimal damageFee = req.damageFee() == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : req.damageFee().setScale(2, RoundingMode.HALF_UP);

        ValidationUtil.validator()
                .notNull("returnMileage", req.returnMileage(), "Return mileage is required")
                .check(req.returnMileage() == null || req.returnMileage() >= 0, "returnMileage", "Return mileage must not be negative")
                .notBlank("returnConditionNotes", req.returnConditionNotes(), "Return condition notes are required")
                .maxLength("returnConditionNotes", req.returnConditionNotes(), 500)
                .nonNegative("damageFee", damageFee, "Damage fee must not be negative")
                .validate();

        RentalRecord snapshot = rentalRecordDao.findById(rentalId)
                .orElseThrow(() -> new ResourceNotFoundException("Rental record not found with id: " + rentalId));

        LocalDateTime returnTime = req.actualReturnTime() != null ? req.actualReturnTime() : LocalDateTime.now();

        JdbcUtil.inTransaction(connectionSupplier, conn -> {
            Vehicle vehicle = vehicleDao.findByIdForUpdate(conn, snapshot.getVehicleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found"));
            Reservation reservation = reservationDao.findByIdForUpdate(conn, snapshot.getReservationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Reservation not found"));
            RentalRecord rental = rentalRecordDao.findByIdForUpdate(conn, rentalId)
                    .orElseThrow(() -> new ResourceNotFoundException("Rental record not found with id: " + rentalId));

            if (rental.getStatus() != RentalStatus.ACTIVE && rental.getStatus() != RentalStatus.OVERDUE) {
                throw new ConflictException("Only ACTIVE or OVERDUE rentals can be returned (current: " + rental.getStatus() + ")");
            }
            if (req.returnMileage() < rental.getPickupMileage()) {
                throw new ValidationException("Return mileage cannot be less than pickup mileage (" + rental.getPickupMileage() + ")");
            }

            BigDecimal lateFee = calculateLateFee(
                    reservation.getReturnDate(),
                    returnTime.toLocalDate(),
                    reservation.getDailyRateSnapshot()
            );
            BigDecimal finalTotal = reservation.getTotalEstimatedCost()
                    .add(lateFee)
                    .add(damageFee)
                    .setScale(2, RoundingMode.HALF_UP);

            rental.setReturnStaffId(staffId);
            rental.setActualReturnTime(returnTime);
            rental.setReturnMileage(req.returnMileage());
            rental.setReturnConditionNotes(req.returnConditionNotes().trim());
            rental.setLateFee(lateFee);
            rental.setDamageFee(damageFee);
            rental.setFinalTotalCost(finalTotal);
            rental.setStatus(RentalStatus.COMPLETED);

            rentalRecordDao.completeReturn(conn, rental);
            reservationDao.updateStatus(conn, reservation.getId(), ReservationStatus.COMPLETED,
                    reservation.getReviewedByStaffId(), null);

            VehicleStatus nextVehicleStatus = req.markMaintenance() ? VehicleStatus.MAINTENANCE : vehicle.getStatus();
            if (nextVehicleStatus != VehicleStatus.RETIRED && !req.markMaintenance()) {
                nextVehicleStatus = VehicleStatus.AVAILABLE;
            }
            vehicleDao.updateMileageAndStatus(conn, vehicle.getId(), req.returnMileage(), nextVehicleStatus);
            return null;
        });

        return rentalRecordDao.findById(rentalId)
                .map(this::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Rental record not found"));
    }

    public List<RentalRecordResponse> listAll(RentalStatus status) {
        return rentalRecordDao.findAll(status).stream().map(this::toResponse).toList();
    }

    public List<RentalRecordResponse> listMyRentals(long userId) {
        Customer customer = customerDao.findByUserId(userId)
                .orElseThrow(() -> new ForbiddenException("Customer profile not found for this account"));
        return rentalRecordDao.findByCustomerId(customer.getId()).stream().map(this::toResponse).toList();
    }

    public MaintenanceResponse reportMaintenance(Long staffId, MaintenanceRequest req) {
        if (staffId == null) {
            throw new ForbiddenException("A staff profile is required to report vehicle maintenance");
        }
        if (req == null) {
            throw new ValidationException("Request body is required");
        }
        BigDecimal cost = req.cost() == null
                ? BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP)
                : req.cost().setScale(2, RoundingMode.HALF_UP);

        ValidationUtil.validator()
                .notNull("vehicleId", req.vehicleId(), "Vehicle ID is required")
                .notBlank("description", req.description(), "Maintenance description is required")
                .maxLength("description", req.description(), 500)
                .notNull("startDate", req.startDate(), "Start date is required")
                .check(
                        req.endDate() == null || req.startDate() == null || !req.endDate().isBefore(req.startDate()),
                        "endDate",
                        "End date cannot be before start date"
                )
                .nonNegative("cost", cost, "Maintenance cost must not be negative")
                .validate();

        return JdbcUtil.inTransaction(connectionSupplier, conn -> {
            Vehicle vehicle = vehicleDao.findByIdForUpdate(conn, req.vehicleId())
                    .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + req.vehicleId()));
            if (vehicle.getStatus() == VehicleStatus.RETIRED) {
                throw new ConflictException("Cannot schedule maintenance for a RETIRED vehicle");
            }

            VehicleMaintenance m = new VehicleMaintenance();
            m.setVehicleId(vehicle.getId());
            m.setReportedByStaffId(staffId);
            m.setDescription(req.description().trim());
            m.setStartDate(req.startDate());
            m.setEndDate(req.endDate());
            m.setCost(cost);
            m.setStatus(MaintenanceStatus.REPORTED);

            long id = maintenanceDao.create(conn, m);
            vehicleDao.updateMileageAndStatus(conn, vehicle.getId(), vehicle.getCurrentMileage(), VehicleStatus.MAINTENANCE);

            String vehicleName = vehicle.getYear() + " " + vehicle.getMake() + " " + vehicle.getModel();
            return new MaintenanceResponse(
                    id, vehicle.getId(), vehicleName, vehicle.getLicensePlate(),
                    staffId, m.getDescription(), m.getStartDate(), m.getEndDate(), m.getCost(), m.getStatus()
            );
        });
    }

    public List<MaintenanceResponse> listMaintenance(Long vehicleId, MaintenanceStatus status) {
        return maintenanceDao.findAll(vehicleId, status).stream()
                .map(m -> new MaintenanceResponse(
                        m.getId(), m.getVehicleId(), m.getVehicleName(), m.getLicensePlate(),
                        m.getReportedByStaffId(), m.getDescription(), m.getStartDate(), m.getEndDate(),
                        m.getCost(), m.getStatus()
                ))
                .toList();
    }

    public BigDecimal calculateLateFee(LocalDate scheduledReturnDate, LocalDate actualReturnDate, BigDecimal dailyRate) {
        long lateDays = ChronoUnit.DAYS.between(scheduledReturnDate, actualReturnDate);
        if (lateDays <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return dailyRate
                .multiply(LATE_FEE_MULTIPLIER)
                .multiply(BigDecimal.valueOf(lateDays))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private RentalRecordResponse toResponse(RentalRecord rr) {
        String vehicleName = rr.getVehicleYear() + " " + rr.getVehicleMake() + " " + rr.getVehicleModel();
        return new RentalRecordResponse(
                rr.getId(),
                rr.getReservationId(),
                rr.getCustomerId(),
                rr.getCustomerName(),
                rr.getVehicleId(),
                vehicleName,
                rr.getLicensePlate(),
                rr.getScheduledPickupDate(),
                rr.getScheduledReturnDate(),
                rr.getPickupStaffId(),
                rr.getReturnStaffId(),
                rr.getActualPickupTime(),
                rr.getActualReturnTime(),
                rr.getPickupMileage(),
                rr.getReturnMileage(),
                rr.getPickupConditionNotes(),
                rr.getReturnConditionNotes(),
                rr.getTotalEstimatedCost(),
                rr.getLateFee(),
                rr.getDamageFee(),
                rr.getFinalTotalCost(),
                rr.getStatus()
        );
    }
}
