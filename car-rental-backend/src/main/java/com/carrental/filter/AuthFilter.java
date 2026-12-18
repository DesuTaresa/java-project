package com.carrental.filter;

import com.carrental.dto.response.ApiError;
import com.carrental.util.JsonUtil;
import com.carrental.util.SessionKeys;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/**
 * Second filter in chain: enforces an active HttpSession on all non-public /api/* routes.
 */
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = SecurityPolicy.normalizePath(req.getContextPath(), req.getRequestURI());
        if (SecurityPolicy.isPublic(req.getMethod(), path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute(SessionKeys.USER_ID) == null) {
            JsonUtil.writeJson(
                    resp,
                    HttpServletResponse.SC_UNAUTHORIZED,
                    ApiError.of("UNAUTHORIZED", "Authentication is required to access this resource")
            );
            return;
        }

        chain.doFilter(request, response);
    }
}
