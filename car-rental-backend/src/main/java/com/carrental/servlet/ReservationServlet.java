package com.carrental.servlet;

import com.carrental.dao.jdbc.JdbcCustomerDao;
import com.carrental.dao.jdbc.JdbcReservationDao;
import com.carrental.dao.jdbc.JdbcVehicleDao;
import com.carrental.dto.request.CreateReservationRequest;
import com.carrental.dto.request.RejectReservationRequest;
import com.carrental.dto.response.AvailabilityResponse;
import com.carrental.dto.response.ReservationResponse;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.exception.UnauthorizedException;
import com.carrental.exception.ValidationException;
import com.carrental.model.ReservationStatus;
import com.carrental.model.RoleName;
import com.carrental.service.ReservationService;
import com.carrental.util.SessionKeys;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;

/**
 * Thin controller for availability checking and reservation workflows:
 *   GET   /api/reservations/check-availability  (Public)
 *   POST  /api/reservations                     (CUSTOMER)
 *   GET   /api/reservations/my                  (CUSTOMER)
 *   GET   /api/reservations                     (ADMIN, STAFF)
 *   GET   /api/reservations/{id}                (Owner, STAFF, ADMIN)
 *   PATCH /api/reservations/{id}/approve        (STAFF, ADMIN)
 *   PATCH /api/reservations/{id}/reject         (STAFF, ADMIN)
 *   PATCH /api/reservations/{id}/cancel         (CUSTOMER owner)
 */
@WebServlet(name = "ReservationServlet", urlPatterns = {"/api/reservations", "/api/reservations/*"})
public class ReservationServlet extends BaseServlet {

    private final ReservationService reservationService;

    public ReservationServlet() {
        this.reservationService = new ReservationService(
                new JdbcReservationDao(),
                new JdbcVehicleDao(),
                new JdbcCustomerDao()
        );
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);

        if (segments.length == 0) {
            ReservationStatus status = parseOptionalStatus(req.getParameter("status"));
            LocalDate fromDate = parseOptionalDate(req.getParameter("fromDate"), "fromDate");
            LocalDate toDate = parseOptionalDate(req.getParameter("toDate"), "toDate");
            List<ReservationResponse> list = reservationService.listAll(status, fromDate, toDate);
            sendOk(resp, "Reservations retrieved", list);
            return;
        }
        if (segments.length == 1 && "check-availability".equals(segments[0])) {
            long vehicleId = parseRequiredLong(req.getParameter("vehicleId"), "vehicleId");
            LocalDate pickup = parseRequiredDate(req.getParameter("pickupDate"), "pickupDate");
            LocalDate ret = parseRequiredDate(req.getParameter("returnDate"), "returnDate");
            AvailabilityResponse result = reservationService.checkAvailability(vehicleId, pickup, ret);
            sendOk(resp, "Availability checked", result);
            return;
        }
        if (segments.length == 1 && "my".equals(segments[0])) {
            long userId = requireUserId(req);
            sendOk(resp, "Customer reservations retrieved", reservationService.listMyReservations(userId));
            return;
        }
        if (segments.length == 1) {
            long id = parsePositiveLong(segments[0], "reservationId");
            long userId = requireUserId(req);
            RoleName role = requireRole(req);
            sendOk(resp, "Reservation retrieved", reservationService.getById(id, userId, role));
            return;
        }
        throw new ResourceNotFoundException("Reservation endpoint not found");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (pathSegments(req).length != 0) {
            throw new ResourceNotFoundException("Reservation endpoint not found");
        }
        long userId = requireUserId(req);
        CreateReservationRequest body = readBody(req, CreateReservationRequest.class);
        ReservationResponse created = reservationService.createReservation(userId, body);
        sendCreated(resp, "Reservation request submitted", created);
    }

    @Override
    protected void doPatch(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);
        if (segments.length != 2) {
            throw new ResourceNotFoundException("Reservation endpoint not found");
        }
        long id = parsePositiveLong(segments[0], "reservationId");
        String action = segments[1];

        switch (action) {
            case "approve" -> {
                ReservationResponse approved = reservationService.approve(id, staffIdOrNull(req));
                sendOk(resp, "Reservation approved", approved);
            }
            case "reject" -> {
                RejectReservationRequest body = readBody(req, RejectReservationRequest.class);
                ReservationResponse rejected = reservationService.reject(id, staffIdOrNull(req), body);
                sendOk(resp, "Reservation rejected", rejected);
            }
            case "cancel" -> {
                long userId = requireUserId(req);
                ReservationResponse cancelled = reservationService.cancel(id, userId);
                sendOk(resp, "Reservation cancelled", cancelled);
            }
            default -> throw new ResourceNotFoundException("Reservation endpoint not found");
        }
    }

    private long requireUserId(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute(SessionKeys.USER_ID) instanceof Long id) {
            return id;
        }
        throw new UnauthorizedException("Authentication is required");
    }

    private RoleName requireRole(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute(SessionKeys.USER_ROLE) instanceof RoleName role) {
            return role;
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

    private long parseRequiredLong(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(name + " query parameter is required");
        }
        return parsePositiveLong(raw.trim(), name);
    }

    private LocalDate parseRequiredDate(String raw, String name) {
        if (raw == null || raw.isBlank()) {
            throw new ValidationException(name + " query parameter is required");
        }
        return parseOptionalDate(raw, name);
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

    private ReservationStatus parseOptionalStatus(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return ReservationStatus.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Invalid reservation status: " + raw);
        }
    }
}
