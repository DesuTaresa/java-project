package com.carrental.servlet;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import java.time.Instant;

/**
 * Health check endpoint used in Phase 1 to verify Tomcat deployment,
 * Jakarta Servlet 6.0 routing, and MySQL JDBC driver packaging.
 */
@WebServlet(name = "HealthServlet", urlPatterns = {"/api/health"})
public class HealthServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        boolean mysqlDriverLoaded = isMysqlDriverPresent();

        resp.setStatus(HttpServletResponse.SC_OK);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String json = """
                {
                  "success": true,
                  "message": "Car Rental Backend is running",
                  "data": {
                    "status": "UP",
                    "servletContainer": "%s",
                    "mysqlDriverLoaded": %s,
                    "timestamp": "%s"
                  }
                }
                """.formatted(
                escapeJson(getServletContext().getServerInfo()),
                mysqlDriverLoaded,
                Instant.now().toString()
        );

        try (PrintWriter out = resp.getWriter()) {
            out.print(json);
            out.flush();
        }
    }

    private boolean isMysqlDriverPresent() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
