package com.carrental.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Domain model mirroring the rental_records table (plus joined reservation/vehicle/customer details).
 */
public class RentalRecord {

    private long id;
    private long reservationId;
    private long customerId;
    private String customerName;
    private long vehicleId;
    private String vehicleMake;
    private String vehicleModel;
    private int vehicleYear;
    private String licensePlate;
    private LocalDate scheduledPickupDate;
    private LocalDate scheduledReturnDate;
    private BigDecimal dailyRateSnapshot;
    private BigDecimal totalEstimatedCost;
    private long pickupStaffId;
    private Long returnStaffId;
    private LocalDateTime actualPickupTime;
    private LocalDateTime actualReturnTime;
    private int pickupMileage;
    private Integer returnMileage;
    private String pickupConditionNotes;
    private String returnConditionNotes;
    private BigDecimal lateFee;
    private BigDecimal damageFee;
    private BigDecimal finalTotalCost;
    private RentalStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public RentalRecord() {
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }
    public long getReservationId() { return reservationId; }
    public void setReservationId(long reservationId) { this.reservationId = reservationId; }
    public long getCustomerId() { return customerId; }
    public void setCustomerId(long customerId) { this.customerId = customerId; }
    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
    public long getVehicleId() { return vehicleId; }
    public void setVehicleId(long vehicleId) { this.vehicleId = vehicleId; }
    public String getVehicleMake() { return vehicleMake; }
    public void setVehicleMake(String vehicleMake) { this.vehicleMake = vehicleMake; }
    public String getVehicleModel() { return vehicleModel; }
    public void setVehicleModel(String vehicleModel) { this.vehicleModel = vehicleModel; }
    public int getVehicleYear() { return vehicleYear; }
    public void setVehicleYear(int vehicleYear) { this.vehicleYear = vehicleYear; }
    public String getLicensePlate() { return licensePlate; }
    public void setLicensePlate(String licensePlate) { this.licensePlate = licensePlate; }
    public LocalDate getScheduledPickupDate() { return scheduledPickupDate; }
    public void setScheduledPickupDate(LocalDate scheduledPickupDate) { this.scheduledPickupDate = scheduledPickupDate; }
    public LocalDate getScheduledReturnDate() { return scheduledReturnDate; }
    public void setScheduledReturnDate(LocalDate scheduledReturnDate) { this.scheduledReturnDate = scheduledReturnDate; }
    public BigDecimal getDailyRateSnapshot() { return dailyRateSnapshot; }
    public void setDailyRateSnapshot(BigDecimal dailyRateSnapshot) { this.dailyRateSnapshot = dailyRateSnapshot; }
    public BigDecimal getTotalEstimatedCost() { return totalEstimatedCost; }
    public void setTotalEstimatedCost(BigDecimal totalEstimatedCost) { this.totalEstimatedCost = totalEstimatedCost; }
    public long getPickupStaffId() { return pickupStaffId; }
    public void setPickupStaffId(long pickupStaffId) { this.pickupStaffId = pickupStaffId; }
    public Long getReturnStaffId() { return returnStaffId; }
    public void setReturnStaffId(Long returnStaffId) { this.returnStaffId = returnStaffId; }
    public LocalDateTime getActualPickupTime() { return actualPickupTime; }
    public void setActualPickupTime(LocalDateTime actualPickupTime) { this.actualPickupTime = actualPickupTime; }
    public LocalDateTime getActualReturnTime() { return actualReturnTime; }
    public void setActualReturnTime(LocalDateTime actualReturnTime) { this.actualReturnTime = actualReturnTime; }
    public int getPickupMileage() { return pickupMileage; }
    public void setPickupMileage(int pickupMileage) { this.pickupMileage = pickupMileage; }
    public Integer getReturnMileage() { return returnMileage; }
    public void setReturnMileage(Integer returnMileage) { this.returnMileage = returnMileage; }
    public String getPickupConditionNotes() { return pickupConditionNotes; }
    public void setPickupConditionNotes(String pickupConditionNotes) { this.pickupConditionNotes = pickupConditionNotes; }
    public String getReturnConditionNotes() { return returnConditionNotes; }
    public void setReturnConditionNotes(String returnConditionNotes) { this.returnConditionNotes = returnConditionNotes; }
    public BigDecimal getLateFee() { return lateFee; }
    public void setLateFee(BigDecimal lateFee) { this.lateFee = lateFee; }
    public BigDecimal getDamageFee() { return damageFee; }
    public void setDamageFee(BigDecimal damageFee) { this.damageFee = damageFee; }
    public BigDecimal getFinalTotalCost() { return finalTotalCost; }
    public void setFinalTotalCost(BigDecimal finalTotalCost) { this.finalTotalCost = finalTotalCost; }
    public RentalStatus getStatus() { return status; }
    public void setStatus(RentalStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
