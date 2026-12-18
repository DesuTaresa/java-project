package com.carrental.servlet;

import com.carrental.dao.jdbc.JdbcCategoryDao;
import com.carrental.dao.jdbc.JdbcVehicleDao;
import com.carrental.dao.jdbc.JdbcVehicleImageDao;
import com.carrental.dto.request.VehicleFilter;
import com.carrental.dto.request.VehicleImageRequest;
import com.carrental.dto.request.VehicleRequest;
import com.carrental.dto.request.VehicleStatusRequest;
import com.carrental.dto.response.VehicleImageResponse;
import com.carrental.dto.response.VehicleResponse;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.exception.ValidationException;
import com.carrental.model.FuelType;
import com.carrental.model.RoleName;
import com.carrental.model.Transmission;
import com.carrental.model.VehicleStatus;
import com.carrental.service.VehicleService;
import com.carrental.util.SessionKeys;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Thin controller for fleet management & image endpoints:
 *   GET    /api/vehicles
 *   GET    /api/vehicles/{id}
 *   POST   /api/vehicles                       (ADMIN)
 *   PUT    /api/vehicles/{id}                  (ADMIN)
 *   PATCH  /api/vehicles/{id}/status           (ADMIN, STAFF)
 *   DELETE /api/vehicles/{id}                  (ADMIN)
 *   POST   /api/vehicles/{id}/images           (ADMIN)
 *   DELETE /api/vehicles/{id}/images/{imageId} (ADMIN)
 */
@WebServlet(name = "VehicleServlet", urlPatterns = {"/api/vehicles", "/api/vehicles/*"})
public class VehicleServlet extends BaseServlet {

    private final VehicleService vehicleService;

    public VehicleServlet() {
        this.vehicleService = new VehicleService(
                new JdbcVehicleDao(),
                new JdbcCategoryDao(),
                new JdbcVehicleImageDao()
        );
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);
        if (segments.length == 0) {
            VehicleFilter filter = parseFilter(req);
            List<VehicleResponse> vehicles = vehicleService.searchVehicles(filter, currentRoleOrNull(req));
            sendOk(resp, "Vehicles retrieved", vehicles);
            return;
        }
        if (segments.length == 1) {
            long id = parsePositiveLong(segments[0], "vehicleId");
            VehicleResponse vehicle = vehicleService.getById(id);
            sendOk(resp, "Vehicle retrieved", vehicle);
            return;
        }
        throw new ResourceNotFoundException("Vehicle endpoint not found");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);
        if (segments.length == 0) {
            VehicleRequest body = readBody(req, VehicleRequest.class);
            VehicleResponse created = vehicleService.create(body);
            sendCreated(resp, "Vehicle created", created);
            return;
        }
        if (segments.length == 2 && "images".equals(segments[1])) {
            long vehicleId = parsePositiveLong(segments[0], "vehicleId");
            VehicleImageRequest body = readBody(req, VehicleImageRequest.class);
            VehicleImageResponse image = vehicleService.addImage(vehicleId, body);
            sendCreated(resp, "Vehicle image added", image);
            return;
        }
        throw new ResourceNotFoundException("Vehicle endpoint not found");
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);
        if (segments.length != 1) {
            throw new ResourceNotFoundException("Vehicle endpoint not found");
        }
        long id = parsePositiveLong(segments[0], "vehicleId");
        VehicleRequest body = readBody(req, VehicleRequest.class);
        VehicleResponse updated = vehicleService.update(id, body);
        sendOk(resp, "Vehicle updated", updated);
    }

    @Override
    protected void doPatch(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);
        if (segments.length != 2 || !"status".equals(segments[1])) {
            throw new ResourceNotFoundException("Vehicle endpoint not found");
        }
        long id = parsePositiveLong(segments[0], "vehicleId");
        VehicleStatusRequest body = readBody(req, VehicleStatusRequest.class);
        VehicleResponse updated = vehicleService.updateStatus(id, body, currentRoleOrNull(req));
        sendOk(resp, "Vehicle status updated", updated);
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);
        if (segments.length == 1) {
            long id = parsePositiveLong(segments[0], "vehicleId");
            VehicleService.DeleteOutcome outcome = vehicleService.deleteOrRetire(id);
            sendOk(resp, outcome.message(), Map.of("retired", outcome.retiredInsteadOfDeleted()));
            return;
        }
        if (segments.length == 3 && "images".equals(segments[1])) {
            long vehicleId = parsePositiveLong(segments[0], "vehicleId");
            long imageId = parsePositiveLong(segments[2], "imageId");
            vehicleService.deleteImage(vehicleId, imageId);
            sendOk(resp, "Vehicle image deleted", null);
            return;
        }
        throw new ResourceNotFoundException("Vehicle endpoint not found");
    }

    private VehicleFilter parseFilter(HttpServletRequest req) {
        String rawStatus = req.getParameter("status");
        boolean includeAll = rawStatus != null && "ALL".equalsIgnoreCase(rawStatus.trim());
        VehicleStatus status = includeAll ? null : parseOptionalEnum(rawStatus, VehicleStatus.class, "status");

        return new VehicleFilter(
                req.getParameter("q"),
                parseOptionalLong(req.getParameter("categoryId"), "categoryId"),
                parseOptionalEnum(req.getParameter("transmission"), Transmission.class, "transmission"),
                parseOptionalEnum(req.getParameter("fuelType"), FuelType.class, "fuelType"),
                parseOptionalInt(req.getParameter("minSeats"), "minSeats"),
                parseOptionalDecimal(req.getParameter("minRate"), "minRate"),
                parseOptionalDecimal(req.getParameter("maxRate"), "maxRate"),
                status,
                includeAll,
                parseOptionalDate(req.getParameter("pickupDate"), "pickupDate"),
                parseOptionalDate(req.getParameter("returnDate"), "returnDate")
        );
    }

    private RoleName currentRoleOrNull(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute(SessionKeys.USER_ROLE) instanceof RoleName role) {
            return role;
        }
        return null;
    }

    private Long parseOptionalLong(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return parsePositiveLong(raw.trim(), name);
    }

    private Integer parseOptionalInt(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Invalid integer for " + name + ": " + raw);
        }
    }

    private BigDecimal parseOptionalDecimal(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Invalid number for " + name + ": " + raw);
        }
    }

    private LocalDate parseOptionalDate(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException e) {
            throw new ValidationException("Invalid ISO date (YYYY-MM-DD) for " + name + ": " + raw);
        }
    }

    private <E extends Enum<E>> E parseOptionalEnum(String raw, Class<E> enumType, String name) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Enum.valueOf(enumType, raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Invalid value for " + name + ": " + raw);
        }
    }
}
