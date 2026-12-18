package com.carrental.service;

import com.carrental.dao.CategoryDao;
import com.carrental.dto.request.CategoryRequest;
import com.carrental.dto.response.CategoryResponse;
import com.carrental.exception.ConflictException;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.exception.ValidationException;
import com.carrental.model.VehicleCategory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock private CategoryDao categoryDao;
    private CategoryService categoryService;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryService(categoryDao);
    }

    @Test
    void createShouldTrimNameAndReturnCreatedCategory() {
        when(categoryDao.create(any(VehicleCategory.class))).thenAnswer(inv -> {
            VehicleCategory c = inv.getArgument(0);
            assertEquals("Luxury", c.getName());
            return 5L;
        });

        CategoryResponse res = categoryService.create(new CategoryRequest("  Luxury  ", "Premium vehicles"));
        assertEquals(5L, res.id());
        assertEquals("Luxury", res.name());
    }

    @Test
    void createShouldRejectBlankName() {
        assertThrows(ValidationException.class, () -> categoryService.create(new CategoryRequest("   ", "desc")));
    }

    @Test
    void updateShouldThrowNotFoundWhenMissing() {
        when(categoryDao.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class,
                () -> categoryService.update(99L, new CategoryRequest("SUV", "Updated")));
    }

    @Test
    void deleteShouldPropagateConflictWhenCategoryInUse() {
        when(categoryDao.delete(1L)).thenThrow(new ConflictException("Cannot delete category while vehicles are assigned to it"));
        assertThrows(ConflictException.class, () -> categoryService.delete(1L));
    }
}
