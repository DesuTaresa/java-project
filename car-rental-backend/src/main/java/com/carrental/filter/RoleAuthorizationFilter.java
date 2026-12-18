package com.carrental.filter;

import com.carrental.dto.response.ApiError;
import com.carrental.model.RoleName;
import com.carrental.util.JsonUtil;
import com.carrental.util.SessionKeys;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Set;

/**
 * Third filter in chain: enforces server-side RBAC on protected /api/* routes.
 */
public class RoleAuthorizationFilter implements Filter {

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
        Object rawRole = session == null ? null : session.getAttribute(SessionKeys.USER_ROLE);
        RoleName userRole = rawRole instanceof RoleName r ? r : null;

        Set<RoleName> allowed = SecurityPolicy.allowedRoles(req.getMethod(), path);
        if (userRole == null || !allowed.contains(userRole)) {
            JsonUtil.writeJson(
                    resp,
                    HttpServletResponse.SC_FORBIDDEN,
                    ApiError.of("FORBIDDEN", "You do not have permission to perform this action")
            );
            return;
        }

        chain.doFilter(request, response);
    }
}
