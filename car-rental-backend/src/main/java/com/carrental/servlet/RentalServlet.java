package com.carrental.servlet;

import com.carrental.dao.jdbc.*;
import com.carrental.dto.request.MaintenanceRequest;
import com.carrental.dto.request.PickupRequest;
import com.carrental.dto.request.ReturnRequest;
import com.carrental.dto.response.MaintenanceResponse;
import com.carrental.dto.response.RentalRecordResponse;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.exception.UnauthorizedException;
import com.carrental.exception.ValidationException;
import com.carrental.model.MaintenanceStatus;
import com.carrental.model.RentalStatus;
import com.carrental.service.RentalService;
import com.carrental.util.SessionKeys;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

/**
 * Thin controller for physical rental operations and maintenance logs:
 *   POST /api/rentals/pickup        (STAFF, ADMIN with staff profile)
 *   POST /api/rentals/{id}/return   (STAFF, ADMIN)
 *   GET  /api/rentals               (STAFF, ADMIN)
 *   GET  /api/rentals/my            (CUSTOMER)
 *   POST /api/rentals/maintenance   (STAFF, ADMIN with staff profile)
 *   GET  /api/rentals/maintenance   (STAFF, ADMIN)
 */
@WebServlet(name = "RentalServlet", urlPatterns = {"/api/rentals", "/api/rentals/*"})
public class RentalServlet extends BaseServlet {

    private final RentalService rentalService;

    public RentalServlet() {
        this.rentalService = new RentalService(
                new JdbcRentalRecordDao(),
                new JdbcReservationDao(),
                new JdbcVehicleDao(),
                new JdbcCustomerDao(),
                new JdbcVehicleMaintenanceDao()
        );
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);

        if (segments.length == 0) {
            RentalStatus status = parseOptionalEnum(req.getParameter("status"), RentalStatus.class, "status");
            List<RentalRecordResponse> rentals = rentalService.listAll(status);
            sendOk(resp, "Rental records retrieved", rentals);
            return;
        }
        if (segments.length == 1 && "my".equals(segments[0])) {
            long userId = requireUserId(req);
            sendOk(resp, "Customer rental history retrieved", rentalService.listMyRentals(userId));
            return;
        }
        if (segments.length == 1 && "maintenance".equals(segments[0])) {
            String rawVehicleId = req.getParameter("vehicleId");
            Long vehicleId = (rawVehicleId == null || rawVehicleId.isBlank())
                    ? null : parsePositiveLong(rawVehicleId.trim(), "vehicleId");
            MaintenanceStatus status = parseOptionalEnum(
                    req.getParameter("status"), MaintenanceStatus.class, "status");
            List<MaintenanceResponse> logs = rentalService.listMaintenance(vehicleId, status);
            sendOk(resp, "Maintenance logs retrieved", logs);
            return;
        }
        throw new ResourceNotFoundException("Rental endpoint not found");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);

        if (segments.length == 1 && "pickup".equals(segments[0])) {
            PickupRequest body = readBody(req, PickupRequest.class);
            RentalRecordResponse created = rentalService.recordPickup(staffIdOrNull(req), body);
            sendCreated(resp, "Vehicle pickup recorded", created);
            return;
        }
        if (segments.length == 2 && "return".equals(segments[1])) {
            long rentalId = parsePositiveLong(segments[0], "rentalId");
            ReturnRequest body = readBody(req, ReturnRequest.class);
            RentalRecordResponse updated = rentalService.recordReturn(rentalId, staffIdOrNull(req), body);
            sendOk(resp, "Vehicle return recorded", updated);
            return;
        }
        if (segments.length == 1 && "maintenance".equals(segments[0])) {
            MaintenanceRequest body = readBody(req, MaintenanceRequest.class);
            MaintenanceResponse created = rentalService.reportMaintenance(staffIdOrNull(req), body);
            sendCreated(resp, "Vehicle maintenance reported", created);
            return;
        }
        throw new ResourceNotFoundException("Rental endpoint not found");
    }

    private long requireUserId(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute(SessionKeys.USER_ID) instanceof Long id) {
            return id;
        }
        throw new UnauthorizedException("Authentication is required");
    }

    private Long staffIdOrNull(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute(SessionKeys.STAFF_ID) instanceof Long staffId) {
            return staffId;
        }
        return null;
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
