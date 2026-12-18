package com.carrental.service;

import com.carrental.dao.CategoryDao;
import com.carrental.dto.request.CategoryRequest;
import com.carrental.dto.response.CategoryResponse;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.exception.ValidationException;
import com.carrental.model.VehicleCategory;
import com.carrental.util.ValidationUtil;

import java.util.List;

public class CategoryService {

    private final CategoryDao categoryDao;

    public CategoryService(CategoryDao categoryDao) {
        this.categoryDao = categoryDao;
    }

    public List<CategoryResponse> listAll() {
        return categoryDao.findAll().stream()
                .map(c -> new CategoryResponse(c.getId(), c.getName(), c.getDescription()))
                .toList();
    }

    public CategoryResponse create(CategoryRequest req) {
        validate(req);
        VehicleCategory cat = new VehicleCategory();
        cat.setName(req.name().trim());
        cat.setDescription(trimToNull(req.description()));

        long id = categoryDao.create(cat);
        return new CategoryResponse(id, cat.getName(), cat.getDescription());
    }

    public CategoryResponse update(long id, CategoryRequest req) {
        validate(req);
        VehicleCategory existing = categoryDao.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + id));

        existing.setName(req.name().trim());
        existing.setDescription(trimToNull(req.description()));
        categoryDao.update(existing);

        return new CategoryResponse(existing.getId(), existing.getName(), existing.getDescription());
    }

    public void delete(long id) {
        if (!categoryDao.delete(id)) {
            throw new ResourceNotFoundException("Category not found with id: " + id);
        }
    }

    private void validate(CategoryRequest req) {
        if (req == null) {
            throw new ValidationException("Request body is required");
        }
        ValidationUtil.validator()
                .notBlank("name", req.name(), "Category name is required")
                .maxLength("name", req.name(), 60)
                .maxLength("description", req.description(), 255)
                .validate();
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
