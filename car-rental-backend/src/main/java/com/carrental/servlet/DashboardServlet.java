package com.carrental.servlet;

import com.carrental.dao.jdbc.JdbcDashboardDao;
import com.carrental.service.DashboardService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Thin controller for admin dashboard KPI metrics:
 *   GET /api/admin/dashboard/stats   (ADMIN)
 */
@WebServlet(name = "DashboardServlet", urlPatterns = {"/api/admin/dashboard/stats"})
public class DashboardServlet extends BaseServlet {

    private final DashboardService dashboardService;

    public DashboardServlet() {
        this.dashboardService = new DashboardService(new JdbcDashboardDao());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        sendOk(resp, "Dashboard statistics retrieved", dashboardService.getStats());
    }
}
