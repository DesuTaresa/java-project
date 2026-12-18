package com.carrental.service;

import com.carrental.dao.CategoryDao;
import com.carrental.dao.VehicleDao;
import com.carrental.dao.VehicleImageDao;
import com.carrental.dto.request.VehicleFilter;
import com.carrental.dto.request.VehicleImageRequest;
import com.carrental.dto.request.VehicleRequest;
import com.carrental.dto.request.VehicleStatusRequest;
import com.carrental.dto.response.VehicleImageResponse;
import com.carrental.dto.response.VehicleResponse;
import com.carrental.exception.ConflictException;
import com.carrental.exception.ForbiddenException;
import com.carrental.exception.ResourceNotFoundException;
import com.carrental.exception.ValidationException;
import com.carrental.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock private VehicleDao vehicleDao;
    @Mock private CategoryDao categoryDao;
    @Mock private VehicleImageDao imageDao;
    @Mock private Connection connection;

    private VehicleService vehicleService;

    @BeforeEach
    void setUp() {
        vehicleService = new VehicleService(vehicleDao, categoryDao, imageDao, () -> connection);
    }

    private Vehicle sampleVehicle(long id, VehicleStatus status) {
        Vehicle v = new Vehicle();
        v.setId(id);
        v.setCategoryId(2L);
        v.setCategoryName("Sedan");
        v.setMake("Honda");
        v.setModel("Accord");
        v.setYear(2024);
        v.setLicensePlate("ABC-102");
        v.setVin("1HGCV1F30RA000002");
        v.setTransmission(Transmission.AUTOMATIC);
        v.setFuelType(FuelType.PETROL);
        v.setSeatingCapacity(5);
        v.setDailyRate(new BigDecimal("65.00"));
        v.setCurrentMileage(8200);
        v.setStatus(status);
        return v;
    }

    @Test
    void createShouldNormalizePlateAndVinAndFailIfCategoryMissing() {
        VehicleRequest req = new VehicleRequest(
                99L, "Toyota", "Camry", 2024, "xyz-999", "vin1234567890",
                Transmission.AUTOMATIC, FuelType.HYBRID, 5, new BigDecimal("70.00"), 100
        );
        when(categoryDao.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> vehicleService.create(req));

        when(categoryDao.findById(2L)).thenReturn(Optional.of(new VehicleCategory(2L, "Sedan", "")));
        when(vehicleDao.create(any(Vehicle.class))).thenAnswer(inv -> {
            Vehicle v = inv.getArgument(0);
            assertEquals("XYZ-999", v.getLicensePlate());
            assertEquals("VIN1234567890", v.getVin());
            assertEquals(VehicleStatus.AVAILABLE, v.getStatus());
            return 10L;
        });
        when(vehicleDao.findById(10L)).thenReturn(Optional.of(sampleVehicle(10L, VehicleStatus.AVAILABLE)));
        when(imageDao.findByVehicleId(10L)).thenReturn(Collections.emptyList());

        VehicleRequest validReq = new VehicleRequest(
                2L, "Toyota", "Camry", 2024, " xyz-999 ", " vin1234567890 ",
                Transmission.AUTOMATIC, FuelType.HYBRID, 5, new BigDecimal("70.00"), 100
        );
        VehicleResponse res = vehicleService.create(validReq);
        assertEquals(10L, res.id());
    }

    @Test
    void staffShouldNotBeAllowedToRetireVehicle() {
        when(vehicleDao.findById(2L)).thenReturn(Optional.of(sampleVehicle(2L, VehicleStatus.AVAILABLE)));

        assertThrows(ForbiddenException.class,
                () -> vehicleService.updateStatus(2L, new VehicleStatusRequest(VehicleStatus.RETIRED), RoleName.STAFF));
        verify(vehicleDao, never()).updateStatus(anyLong(), any());
    }

    @Test
    void deleteOrRetireShouldSoftRetireWhenHistoryExists() {
        when(vehicleDao.findById(2L)).thenReturn(Optional.of(sampleVehicle(2L, VehicleStatus.AVAILABLE)));
        when(vehicleDao.deleteHard(2L)).thenThrow(new ConflictException("FK constraint"));

        VehicleService.DeleteOutcome outcome = vehicleService.deleteOrRetire(2L);

        assertTrue(outcome.retiredInsteadOfDeleted());
        verify(vehicleDao).updateStatus(2L, VehicleStatus.RETIRED);
    }

    @Test
    void searchVehiclesShouldRestrictPublicCallersToAvailableAndRequirePairedDates() {
        VehicleFilter unpaired = new VehicleFilter(
                null, null, null, null, null, null, null,
                null, false, LocalDate.of(2026, 12, 20), null
        );
        assertThrows(ValidationException.class, () -> vehicleService.searchVehicles(unpaired, null));

        VehicleFilter publicAllAttempt = new VehicleFilter(
                "Honda", null, null, null, null, null, null,
                VehicleStatus.RETIRED, true, null, null
        );
        when(vehicleDao.findAll(any(VehicleFilter.class))).thenReturn(List.of(sampleVehicle(2L, VehicleStatus.AVAILABLE)));

        vehicleService.searchVehicles(publicAllAttempt, RoleName.CUSTOMER);

        ArgumentCaptor<VehicleFilter> captor = ArgumentCaptor.forClass(VehicleFilter.class);
        verify(vehicleDao).findAll(captor.capture());
        assertEquals(VehicleStatus.AVAILABLE, captor.getValue().status());
        assertFalse(captor.getValue().includeAllStatuses());
    }

    @Test
    void addImageShouldClearPreviousPrimaryInsideTransactionAndRejectNonHttpUrl() throws Exception {
        when(vehicleDao.findById(2L)).thenReturn(Optional.of(sampleVehicle(2L, VehicleStatus.AVAILABLE)));

        assertThrows(ValidationException.class,
                () -> vehicleService.addImage(2L, new VehicleImageRequest("javascript:alert(1)", true)));

        when(connection.getAutoCommit()).thenReturn(true);
        when(imageDao.create(eq(connection), any(VehicleImage.class))).thenReturn(7L);

        VehicleImageResponse res = vehicleService.addImage(
                2L, new VehicleImageRequest("https://example.com/car.jpg", true)
        );
        assertEquals(7L, res.id());
        verify(imageDao).clearPrimaryFlags(connection, 2L);
        verify(connection).commit();
    }
}
