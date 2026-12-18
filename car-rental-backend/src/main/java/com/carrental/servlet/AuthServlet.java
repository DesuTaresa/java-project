package com.carrental.servlet;

import com.carrental.dao.jdbc.JdbcCustomerDao;
import com.carrental.dao.jdbc.JdbcRoleDao;
import com.carrental.dao.jdbc.JdbcStaffDao;
import com.carrental.dao.jdbc.JdbcUserDao;
import com.carrental.dto.request.LoginRequest;
import com.carrental.dto.request.RegisterRequest;
import com.carrental.dto.response.AuthUserResponse;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.exception.UnauthorizedException;
import com.carrental.service.AuthService;
import com.carrental.util.SessionKeys;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Thin HTTP controller for authentication endpoints:
 *   POST /api/auth/register
 *   POST /api/auth/login
 *   POST /api/auth/logout
 *   GET  /api/auth/me
 */
@WebServlet(name = "AuthServlet", urlPatterns = {"/api/auth/*"})
public class AuthServlet extends BaseServlet {

    private final AuthService authService;

    public AuthServlet() {
        this.authService = new AuthService(
                new JdbcUserDao(),
                new JdbcCustomerDao(),
                new JdbcStaffDao(),
                new JdbcRoleDao()
        );
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);
        if (segments.length != 1) {
            throw new ResourceNotFoundException("Auth endpoint not found");
        }

        switch (segments[0]) {
            case "register" -> handleRegister(req, resp);
            case "login" -> handleLogin(req, resp);
            case "logout" -> handleLogout(req, resp);
            default -> throw new ResourceNotFoundException("Auth endpoint not found");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);
        if (segments.length == 1 && "me".equals(segments[0])) {
            handleMe(req, resp);
            return;
        }
        throw new ResourceNotFoundException("Auth endpoint not found");
    }

    private void handleRegister(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        RegisterRequest body = readBody(req, RegisterRequest.class);
        AuthUserResponse created = authService.registerCustomer(body);
        sendCreated(resp, "Customer account registered successfully", created);
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        LoginRequest body = readBody(req, LoginRequest.class);
        AuthUserResponse user = authService.login(body);

        // Mitigate session fixation by invalidating any pre-existing session before creating a new one
        HttpSession existing = req.getSession(false);
        if (existing != null) {
            existing.invalidate();
        }

        HttpSession session = req.getSession(true);
        session.setAttribute(SessionKeys.USER_ID, user.id());
        session.setAttribute(SessionKeys.USER_EMAIL, user.email());
        session.setAttribute(SessionKeys.USER_ROLE, user.role());
        if (user.customerId() != null) {
            session.setAttribute(SessionKeys.CUSTOMER_ID, user.customerId());
        }
        if (user.staffId() != null) {
            session.setAttribute(SessionKeys.STAFF_ID, user.staffId());
        }

        sendOk(resp, "Login successful", user);
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        // Explicitly expire JSESSIONID cookie in the browser / Postman client
        Cookie expired = new Cookie("JSESSIONID", "");
        String contextPath = req.getContextPath();
        expired.setPath((contextPath == null || contextPath.isEmpty()) ? "/" : contextPath);
        expired.setHttpOnly(true);
        expired.setMaxAge(0);
        resp.addCookie(expired);

        sendOk(resp, "Logged out successfully", null);
    }

    private void handleMe(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session == null || !(session.getAttribute(SessionKeys.USER_ID) instanceof Long userId)) {
            throw new UnauthorizedException("Authentication is required");
        }
        AuthUserResponse user = authService.getCurrentUser(userId);
        sendOk(resp, "Authenticated user retrieved", user);
    }
}
