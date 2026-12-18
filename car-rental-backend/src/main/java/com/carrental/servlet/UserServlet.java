package com.carrental.servlet;

import com.carrental.dao.jdbc.JdbcCustomerDao;
import com.carrental.dao.jdbc.JdbcStaffDao;
import com.carrental.dao.jdbc.JdbcUserDao;
import com.carrental.dto.request.UpdateProfileRequest;
import com.carrental.dto.request.UpdateUserStatusRequest;
import com.carrental.dto.response.AuthUserResponse;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.exception.UnauthorizedException;
import com.carrental.filter.SecurityPolicy;
import com.carrental.service.UserService;
import com.carrental.util.SessionKeys;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Thin controller for profile and admin user/customer management:
 *   GET   /api/users/profile             (Authenticated)
 *   PUT   /api/users/profile             (Authenticated)
 *   GET   /api/admin/customers           (ADMIN)
 *   PATCH /api/admin/users/{id}/status   (ADMIN)
 */
@WebServlet(
        name = "UserServlet",
        urlPatterns = {"/api/users/*", "/api/admin/customers", "/api/admin/users/*"}
)
public class UserServlet extends BaseServlet {

    private static final Pattern ADMIN_USER_STATUS_PATH = Pattern.compile("^/api/admin/users/(\\d+)/status$");
    private final UserService userService;

    public UserServlet() {
        this.userService = new UserService(
                new JdbcUserDao(),
                new JdbcCustomerDao(),
                new JdbcStaffDao()
        );
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = SecurityPolicy.normalizePath(req.getContextPath(), req.getRequestURI());
        if ("/api/users/profile".equals(path)) {
            long userId = requireUserId(req);
            sendOk(resp, "Profile retrieved", userService.getProfile(userId));
            return;
        }
        if ("/api/admin/customers".equals(path)) {
            sendOk(resp, "Customers retrieved", userService.listCustomers());
            return;
        }
        throw new ResourceNotFoundException("User endpoint not found");
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = SecurityPolicy.normalizePath(req.getContextPath(), req.getRequestURI());
        if ("/api/users/profile".equals(path)) {
            long userId = requireUserId(req);
            UpdateProfileRequest body = readBody(req, UpdateProfileRequest.class);
            AuthUserResponse updated = userService.updateProfile(userId, body);
            sendOk(resp, "Profile updated", updated);
            return;
        }
        throw new ResourceNotFoundException("User endpoint not found");
    }

    @Override
    protected void doPatch(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = SecurityPolicy.normalizePath(req.getContextPath(), req.getRequestURI());
        Matcher matcher = ADMIN_USER_STATUS_PATH.matcher(path);
        if (matcher.matches()) {
            long targetUserId = parsePositiveLong(matcher.group(1), "userId");
            long actingAdminId = requireUserId(req);
            UpdateUserStatusRequest body = readBody(req, UpdateUserStatusRequest.class);
            AuthUserResponse updated = userService.updateUserStatus(targetUserId, actingAdminId, body);
            sendOk(resp, "User account status updated", updated);
            return;
        }
        throw new ResourceNotFoundException("User endpoint not found");
    }

    private long requireUserId(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null && session.getAttribute(SessionKeys.USER_ID) instanceof Long id) {
            return id;
        }
        throw new UnauthorizedException("Authentication is required");
    }
}
