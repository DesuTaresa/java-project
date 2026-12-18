package com.carrental.servlet;

import com.carrental.dao.jdbc.JdbcRoleDao;
import com.carrental.dao.jdbc.JdbcStaffDao;
import com.carrental.dao.jdbc.JdbcUserDao;
import com.carrental.dto.request.CreateStaffRequest;
import com.carrental.dto.response.StaffSummaryResponse;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.service.StaffService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Thin controller for admin staff management:
 *   GET  /api/admin/staff   (ADMIN)
 *   POST /api/admin/staff   (ADMIN)
 */
@WebServlet(name = "StaffServlet", urlPatterns = {"/api/admin/staff"})
public class StaffServlet extends BaseServlet {

    private final StaffService staffService;

    public StaffServlet() {
        this.staffService = new StaffService(
                new JdbcUserDao(),
                new JdbcStaffDao(),
                new JdbcRoleDao()
        );
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (pathSegments(req).length != 0) {
            throw new ResourceNotFoundException("Staff endpoint not found");
        }
        sendOk(resp, "Staff accounts retrieved", staffService.listStaff());
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (pathSegments(req).length != 0) {
            throw new ResourceNotFoundException("Staff endpoint not found");
        }
        CreateStaffRequest body = readBody(req, CreateStaffRequest.class);
        StaffSummaryResponse created = staffService.createStaff(body);
        sendCreated(resp, "Staff account created", created);
    }
}
