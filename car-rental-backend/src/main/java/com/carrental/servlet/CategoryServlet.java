package com.carrental.servlet;

import com.carrental.dao.jdbc.JdbcCategoryDao;
import com.carrental.dto.request.CategoryRequest;
import com.carrental.dto.response.CategoryResponse;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.service.CategoryService;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;

/**
 * Thin controller for vehicle categories:
 *   GET    /api/categories
 *   POST   /api/categories       (ADMIN)
 *   PUT    /api/categories/{id}  (ADMIN)
 *   DELETE /api/categories/{id}  (ADMIN)
 */
@WebServlet(name = "CategoryServlet", urlPatterns = {"/api/categories", "/api/categories/*"})
public class CategoryServlet extends BaseServlet {

    private final CategoryService categoryService;

    public CategoryServlet() {
        this.categoryService = new CategoryService(new JdbcCategoryDao());
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (pathSegments(req).length != 0) {
            throw new ResourceNotFoundException("Category endpoint not found");
        }
        List<CategoryResponse> categories = categoryService.listAll();
        sendOk(resp, "Vehicle categories retrieved", categories);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (pathSegments(req).length != 0) {
            throw new ResourceNotFoundException("Category endpoint not found");
        }
        CategoryRequest body = readBody(req, CategoryRequest.class);
        CategoryResponse created = categoryService.create(body);
        sendCreated(resp, "Vehicle category created", created);
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);
        if (segments.length != 1) {
            throw new ResourceNotFoundException("Category endpoint not found");
        }
        long id = parsePositiveLong(segments[0], "categoryId");
        CategoryRequest body = readBody(req, CategoryRequest.class);
        CategoryResponse updated = categoryService.update(id, body);
        sendOk(resp, "Vehicle category updated", updated);
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String[] segments = pathSegments(req);
        if (segments.length != 1) {
            throw new ResourceNotFoundException("Category endpoint not found");
        }
        long id = parsePositiveLong(segments[0], "categoryId");
        categoryService.delete(id);
        sendOk(resp, "Vehicle category deleted", null);
    }
}
