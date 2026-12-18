package com.carrental.servlet;

import com.carrental.config.DatabaseConfig;
import com.carrental.dto.response.ApiResponse;
import com.carrental.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Health check endpoint verifying Tomcat deployment, Jackson serialization,
 * and live MySQL connectivity via HikariCP.
 */
@WebServlet(name = "HealthServlet", urlPatterns = {"/api/health"})
public class HealthServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        boolean dbUp = DatabaseConfig.isHealthy();

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("status", dbUp ? "UP" : "DEGRADED");
        data.put("database", dbUp ? "UP" : "DOWN");
        data.put("servletContainer", getServletContext().getServerInfo());
        data.put("timestamp", Instant.now());

        if (dbUp) {
            sendOk(resp, "Car Rental Backend and database are running", data);
        } else {
            JsonUtil.writeJson(
                    resp,
                    HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    new ApiResponse<>(false, "Backend is running, but database is unreachable", data)
            );
        }
    }
}
