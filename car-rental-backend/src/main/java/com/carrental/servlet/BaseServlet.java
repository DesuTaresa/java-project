package com.carrental.servlet;

import com.carrental.dto.response.ApiError;
import com.carrental.dto.response.ApiResponse;
import com.carrental.exception.AppException;
import com.carrental.exception.ValidationException;
import com.carrental.util.JsonUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

/**
 * Shared base servlet providing central exception handling, uniform JSON envelopes,
 * PATCH routing, and safe path/body parsing helpers for all thin controllers.
 */
public abstract class BaseServlet extends HttpServlet {

    private static final Logger log = LoggerFactory.getLogger(BaseServlet.class);

    @Override
    protected void service(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            if ("PATCH".equalsIgnoreCase(req.getMethod())) {
                doPatch(req, resp);
            } else {
                super.service(req, resp);
            }
        } catch (ValidationException ex) {
            log.debug("Validation error on {} {}: {}", req.getMethod(), req.getRequestURI(), ex.getMessage());
            JsonUtil.writeJson(resp, ex.getHttpStatus(),
                    ApiError.of(ex.getErrorCode(), ex.getMessage(), ex.getDetails()));
        } catch (AppException ex) {
            log.warn("Application error [{}] on {} {}: {}",
                    ex.getErrorCode(), req.getMethod(), req.getRequestURI(), ex.getMessage());
            JsonUtil.writeJson(resp, ex.getHttpStatus(),
                    ApiError.of(ex.getErrorCode(), ex.getMessage()));
        } catch (Exception ex) {
            log.error("Unhandled server error on {} {}", req.getMethod(), req.getRequestURI(), ex);
            JsonUtil.writeJson(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    ApiError.of("INTERNAL_ERROR", "An unexpected server error occurred"));
        }
    }

    /**
     * Override in subclasses that handle HTTP PATCH requests.
     */
    protected void doPatch(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        JsonUtil.writeJson(resp, HttpServletResponse.SC_METHOD_NOT_ALLOWED,
                ApiError.of("METHOD_NOT_ALLOWED", "PATCH is not supported on this endpoint"));
    }

    protected <T> T readBody(HttpServletRequest req, Class<T> clazz) throws IOException {
        return JsonUtil.readJson(req, clazz);
    }

    protected <T> void sendOk(HttpServletResponse resp, String message, T data) throws IOException {
        JsonUtil.writeJson(resp, HttpServletResponse.SC_OK, ApiResponse.ok(message, data));
    }

    protected <T> void sendCreated(HttpServletResponse resp, String message, T data) throws IOException {
        JsonUtil.writeJson(resp, HttpServletResponse.SC_CREATED, ApiResponse.ok(message, data));
    }

    protected <T> void sendSuccess(HttpServletResponse resp, int status, String message, T data) throws IOException {
        JsonUtil.writeJson(resp, status, ApiResponse.ok(message, data));
    }

    /**
     * Splits req.getPathInfo() into non-empty segments, e.g. "/12/approve" -> ["12", "approve"].
     */
    protected String[] pathSegments(HttpServletRequest req) {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.isBlank() || "/".equals(pathInfo)) {
            return new String[0];
        }
        String trimmed = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        if (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed.isEmpty() ? new String[0] : trimmed.split("/");
    }

    protected long parsePositiveLong(String raw, String fieldName) {
        try {
            long value = Long.parseLong(raw);
            if (value <= 0) {
                throw new ValidationException(fieldName + " must be a positive number");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ValidationException("Invalid numeric " + fieldName + ": " + raw);
        }
    }
}
