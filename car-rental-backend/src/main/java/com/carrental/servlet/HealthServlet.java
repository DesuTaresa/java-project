package com.carrental.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Health check endpoint verifying Tomcat deployment, Jackson serialization,
 * and MySQL JDBC driver availability.
 */
@WebServlet(name = "HealthServlet", urlPatterns = {"/api/health"})
public class HealthServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", "UP");
        data.put("servletContainer", getServletContext().getServerInfo());
        data.put("mysqlDriverLoaded", isMysqlDriverPresent());
        data.put("timestamp", Instant.now());

        sendOk(resp, "Car Rental Backend is running", data);
    }

    private boolean isMysqlDriverPresent() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }
}
