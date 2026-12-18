package com.carrental.filter;

import com.carrental.config.AppConfig;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * First filter in chain: applies credential-safe CORS headers and handles OPTIONS preflight.
 * Declared explicitly in web.xml so it always runs before AuthFilter.
 */
public class CorsFilter implements Filter {

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String allowedOrigin = AppConfig.getFrontendOrigin();
        String origin = req.getHeader("Origin");

        // Never use "*" alongside Access-Control-Allow-Credentials: true
        if (origin != null && origin.equals(allowedOrigin)) {
            resp.setHeader("Access-Control-Allow-Origin", allowedOrigin);
            resp.setHeader("Vary", "Origin");
            resp.setHeader("Access-Control-Allow-Credentials", "true");
            resp.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, PATCH, DELETE, OPTIONS");
            resp.setHeader("Access-Control-Allow-Headers", "Content-Type, Accept, Authorization");
            resp.setHeader("Access-Control-Max-Age", "3600");
        }

        if ("OPTIONS".equalsIgnoreCase(req.getMethod())) {
            resp.setStatus(HttpServletResponse.SC_NO_CONTENT);
            return;
        }

        chain.doFilter(request, response);
    }
}
