package com.carrental.service;

import com.carrental.config.DatabaseConfig;
import com.carrental.dao.CategoryDao;
import com.carrental.dao.VehicleDao;
import com.carrental.dao.VehicleImageDao;
import com.carrental.dto.request.VehicleFilter;
import com.carrental.dto.request.VehicleImageRequest;
import com.carrental.dto.request.VehicleRequest;
import com.carrental.dto.request.VehicleStatusRequest;
import com.carrental.dto.response.VehicleImageResponse;
import com.carrental.dto.response.VehicleResponse;
import com.carrental.exception.ConflictException;
import com.carrental.exception.ForbiddenException;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.exception.ValidationException;
import com.carrental.model.*;
import com.carrental.util.JdbcUtil;
import com.carrental.util.ValidationUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.Year;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;

public class VehicleService {

    private final VehicleDao vehicleDao;
    private final CategoryDao categoryDao;
    private final VehicleImageDao imageDao;
    private final Supplier<Connection> connectionSupplier;

    public record DeleteOutcome(boolean retiredInsteadOfDeleted, String message) {
    }

    public VehicleService(VehicleDao vehicleDao, CategoryDao categoryDao, VehicleImageDao imageDao) {
        this(vehicleDao, categoryDao, imageDao, DatabaseConfig::getConnection);
    }

    public VehicleService(
            VehicleDao vehicleDao,
            CategoryDao categoryDao,
            VehicleImageDao imageDao,
            Supplier<Connection> connectionSupplier
    ) {
        this.vehicleDao = vehicleDao;
        this.categoryDao = categoryDao;
        this.imageDao = imageDao;
        this.connectionSupplier = connectionSupplier;
    }

    public List<VehicleResponse> searchVehicles(VehicleFilter rawFilter, RoleName viewerRole) {
        VehicleFilter effective = sanitizeFilter(rawFilter, viewerRole);
        return vehicleDao.findAll(effective).stream()
                .map(v -> toResponse(v, Collections.emptyList()))
                .toList();
    }

    public VehicleResponse getById(long id) {
        Vehicle vehicle = vehicleDao.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + id));
        List<VehicleImageResponse> images = imageDao.findByVehicleId(id).stream()
                .map(img -> new VehicleImageResponse(img.getId(), img.getVehicleId(), img.getImageUrl(), img.isPrimary()))
                .toList();
        return toResponse(vehicle, images);
    }

    public VehicleResponse create(VehicleRequest req) {
        validateVehicleRequest(req);
        ensureCategoryExists(req.categoryId());

        Vehicle vehicle = new Vehicle();
        applyRequest(vehicle, req);
        vehicle.setStatus(VehicleStatus.AVAILABLE);

        long id = vehicleDao.create(vehicle);
        return getById(id);
    }

    public VehicleResponse update(long id, VehicleRequest req) {
        validateVehicleRequest(req);
        Vehicle existing = vehicleDao.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + id));
        ensureCategoryExists(req.categoryId());

        applyRequest(existing, req);
        vehicleDao.update(existing);
        return getById(id);
    }

    public VehicleResponse updateStatus(long id, VehicleStatusRequest req, RoleName actorRole) {
        if (req == null || req.status() == null) {
            throw new ValidationException("Vehicle status is required");
        }
        Vehicle existing = vehicleDao.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + id));

        // Only ADMIN can retire vehicles or bring a retired vehicle back into service
        if (actorRole != RoleName.ADMIN
                && (req.status() == VehicleStatus.RETIRED || existing.getStatus() == VehicleStatus.RETIRED)) {
            throw new ForbiddenException("Only administrators can retire or reactivate retired vehicles");
        }

        vehicleDao.updateStatus(id, req.status());
        return getById(id);
    }

    public DeleteOutcome deleteOrRetire(long id) {
        Vehicle existing = vehicleDao.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + id));

        try {
            vehicleDao.deleteHard(existing.getId());
            return new DeleteOutcome(false, "Vehicle deleted permanently");
        } catch (ConflictException ex) {
            vehicleDao.updateStatus(existing.getId(), VehicleStatus.RETIRED);
            return new DeleteOutcome(true, "Vehicle has existing history and was marked RETIRED");
        }
    }

    public VehicleImageResponse addImage(long vehicleId, VehicleImageRequest req) {
        if (req == null) {
            throw new ValidationException("Request body is required");
        }
        vehicleDao.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found with id: " + vehicleId));

        String url = req.imageUrl() == null ? "" : req.imageUrl().trim();
        ValidationUtil.validator()
                .notBlank("imageUrl", url, "Image URL is required")
                .maxLength("imageUrl", url, 500)
                .check(
                        url.startsWith("https://") || url.startsWith("http://"),
                        "imageUrl",
                        "Image URL must start with http:// or https://"
                )
                .validate();

        return JdbcUtil.inTransaction(connectionSupplier, conn -> {
            if (req.isPrimary()) {
                imageDao.clearPrimaryFlags(conn, vehicleId);
            }
            VehicleImage img = new VehicleImage();
            img.setVehicleId(vehicleId);
            img.setImageUrl(url);
            img.setPrimary(req.isPrimary());
            long id = imageDao.create(conn, img);
            return new VehicleImageResponse(id, vehicleId, img.getImageUrl(), img.isPrimary());
        });
    }

    public void deleteImage(long vehicleId, long imageId) {
        if (!imageDao.delete(vehicleId, imageId)) {
            throw new ResourceNotFoundException("Vehicle image not found");
        }
    }

    private VehicleFilter sanitizeFilter(VehicleFilter raw, RoleName viewerRole) {
        if (raw == null) {
            return new VehicleFilter(null, null, null, null, null, null, null,
                    VehicleStatus.AVAILABLE, false, null, null);
        }

        if ((raw.pickupDate() == null) != (raw.returnDate() == null)) {
            throw new ValidationException("Both pickupDate and returnDate must be provided together");
        }
        if (raw.pickupDate() != null) {
            ValidationUtil.validator()
                    .dateRange("pickupDate", raw.pickupDate(), "returnDate", raw.returnDate())
                    .validate();
        }
        if (raw.minRate() != null && raw.minRate().compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("minRate must not be negative");
        }
        if (raw.maxRate() != null && raw.maxRate().compareTo(BigDecimal.ZERO) < 0) {
            throw new ValidationException("maxRate must not be negative");
        }
        if (raw.minRate() != null && raw.maxRate() != null && raw.minRate().compareTo(raw.maxRate()) > 0) {
            throw new ValidationException("minRate must not exceed maxRate");
        }

        boolean privileged = viewerRole == RoleName.ADMIN || viewerRole == RoleName.STAFF;
        VehicleStatus status = privileged ? raw.status() : VehicleStatus.AVAILABLE;
        boolean includeAll = privileged && raw.includeAllStatuses();

        return new VehicleFilter(
                raw.query(),
                raw.categoryId(),
                raw.transmission(),
                raw.fuelType(),
                raw.minSeats(),
                raw.minRate(),
                raw.maxRate(),
                status,
                includeAll,
                raw.pickupDate(),
                raw.returnDate()
        );
    }

    private void ensureCategoryExists(Long categoryId) {
        if (categoryDao.findById(categoryId).isEmpty()) {
            throw new ResourceNotFoundException("Vehicle category not found with id: " + categoryId);
        }
    }

    private void validateVehicleRequest(VehicleRequest req) {
        if (req == null) {
            throw new ValidationException("Request body is required");
        }
        int maxYear = Year.now().getValue() + 1;
        ValidationUtil.validator()
                .notNull("categoryId", req.categoryId(), "Category ID is required")
                .check(req.categoryId() == null || req.categoryId() > 0, "categoryId", "Category ID must be positive")
                .notBlank("make", req.make(), "Make is required")
                .maxLength("make", req.make(), 60)
                .notBlank("model", req.model(), "Model is required")
                .maxLength("model", req.model(), 60)
                .notNull("year", req.year(), "Year is required")
                .check(
                        req.year() == null || (req.year() >= 1980 && req.year() <= maxYear),
                        "year",
                        "Year must be between 1980 and " + maxYear
                )
                .notBlank("licensePlate", req.licensePlate(), "License plate is required")
                .maxLength("licensePlate", req.licensePlate(), 25)
                .notBlank("vin", req.vin(), "VIN is required")
                .maxLength("vin", req.vin(), 30)
                .notNull("transmission", req.transmission(), "Transmission is required")
                .notNull("fuelType", req.fuelType(), "Fuel type is required")
                .notNull("seatingCapacity", req.seatingCapacity(), "Seating capacity is required")
                .check(
                        req.seatingCapacity() == null || (req.seatingCapacity() >= 1 && req.seatingCapacity() <= 20),
                        "seatingCapacity",
                        "Seating capacity must be between 1 and 20"
                )
                .positive("dailyRate", req.dailyRate(), "Daily rate must be greater than zero")
                .notNull("currentMileage", req.currentMileage(), "Current mileage is required")
                .check(
                        req.currentMileage() == null || req.currentMileage() >= 0,
                        "currentMileage",
                        "Current mileage must not be negative"
                )
                .validate();
    }

    private void applyRequest(Vehicle vehicle, VehicleRequest req) {
        vehicle.setCategoryId(req.categoryId());
        vehicle.setMake(req.make().trim());
        vehicle.setModel(req.model().trim());
        vehicle.setYear(req.year());
        vehicle.setLicensePlate(req.licensePlate().trim().toUpperCase(Locale.ROOT));
        vehicle.setVin(req.vin().trim().toUpperCase(Locale.ROOT));
        vehicle.setTransmission(req.transmission());
        vehicle.setFuelType(req.fuelType());
        vehicle.setSeatingCapacity(req.seatingCapacity());
        vehicle.setDailyRate(req.dailyRate());
        vehicle.setCurrentMileage(req.currentMileage());
    }

    private VehicleResponse toResponse(Vehicle v, List<VehicleImageResponse> images) {
        return new VehicleResponse(
                v.getId(),
                v.getCategoryId(),
                v.getCategoryName(),
                v.getMake(),
                v.getModel(),
                v.getYear(),
                v.getLicensePlate(),
                v.getVin(),
                v.getTransmission(),
                v.getFuelType(),
                v.getSeatingCapacity(),
                v.getDailyRate(),
                v.getCurrentMileage(),
                v.getStatus(),
                v.getPrimaryImageUrl(),
                images
        );
    }
}
