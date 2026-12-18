-- ============================================================================
-- Car Rental Management System - MySQL 8.4 Database Schema (3NF)
-- ============================================================================

CREATE DATABASE IF NOT EXISTS car_rental_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE car_rental_db;

-- 1. Roles Lookup Table
CREATE TABLE IF NOT EXISTS roles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(20) NOT NULL UNIQUE,
    description VARCHAR(255) NULL
) ENGINE=InnoDB;

-- 2. Users (Core Authentication Table)
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id BIGINT NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password_hash VARCHAR(100) NOT NULL,
    full_name VARCHAR(120) NOT NULL,
    phone VARCHAR(25) NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles(id),
    INDEX idx_users_role (role_id)
) ENGINE=InnoDB;

-- 3. Customers (1-to-1 Profile Extension)
CREATE TABLE IF NOT EXISTS customers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    driver_license_number VARCHAR(50) NOT NULL UNIQUE,
    license_expiry_date DATE NOT NULL,
    address VARCHAR(255) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_customers_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 4. Staff (1-to-1 Profile Extension)
CREATE TABLE IF NOT EXISTS staff (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL UNIQUE,
    employee_code VARCHAR(30) NOT NULL UNIQUE,
    branch_location VARCHAR(100) NOT NULL,
    hire_date DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_staff_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;

-- 5. Vehicle Categories Lookup Table
CREATE TABLE IF NOT EXISTS vehicle_categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(60) NOT NULL UNIQUE,
    description VARCHAR(255) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB;

-- 6. Vehicles Fleet Table
CREATE TABLE IF NOT EXISTS vehicles (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category_id BIGINT NOT NULL,
    make VARCHAR(60) NOT NULL,
    model VARCHAR(60) NOT NULL,
    year SMALLINT UNSIGNED NOT NULL,
    license_plate VARCHAR(25) NOT NULL UNIQUE,
    vin VARCHAR(30) NOT NULL UNIQUE,
    transmission ENUM('AUTOMATIC', 'MANUAL') NOT NULL,
    fuel_type ENUM('PETROL', 'DIESEL', 'HYBRID', 'ELECTRIC') NOT NULL,
    seating_capacity TINYINT UNSIGNED NOT NULL,
    daily_rate DECIMAL(10, 2) NOT NULL,
    current_mileage INT UNSIGNED NOT NULL DEFAULT 0,
    status ENUM('AVAILABLE', 'MAINTENANCE', 'RETIRED') NOT NULL DEFAULT 'AVAILABLE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_vehicles_category FOREIGN KEY (category_id) REFERENCES vehicle_categories(id),
    CONSTRAINT chk_vehicles_rate CHECK (daily_rate > 0),
    CONSTRAINT chk_vehicles_seats CHECK (seating_capacity > 0),
    INDEX idx_vehicles_category_status (category_id, status, daily_rate)
) ENGINE=InnoDB;

-- 7. Vehicle Images (1-to-Many)
CREATE TABLE IF NOT EXISTS vehicle_images (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    image_url VARCHAR(500) NOT NULL,
    is_primary BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_vehicle_images_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id) ON DELETE CASCADE,
    INDEX idx_vehicle_images_vehicle (vehicle_id)
) ENGINE=InnoDB;

-- 8. Reservations (Future Booking Requests & Lifecycle)
CREATE TABLE IF NOT EXISTS reservations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    customer_id BIGINT NOT NULL,
    vehicle_id BIGINT NOT NULL,
    reviewed_by_staff_id BIGINT NULL,
    pickup_date DATE NOT NULL,
    return_date DATE NOT NULL,
    daily_rate_snapshot DECIMAL(10, 2) NOT NULL,
    total_estimated_cost DECIMAL(10, 2) NOT NULL,
    status ENUM('PENDING', 'APPROVED', 'REJECTED', 'CANCELLED', 'ACTIVE', 'COMPLETED') NOT NULL DEFAULT 'PENDING',
    rejection_reason VARCHAR(255) NULL,
    notes VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_res_customer FOREIGN KEY (customer_id) REFERENCES customers(id),
    CONSTRAINT fk_res_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT fk_res_staff FOREIGN KEY (reviewed_by_staff_id) REFERENCES staff(id),
    CONSTRAINT chk_res_dates CHECK (return_date > pickup_date),
    CONSTRAINT chk_res_rate CHECK (daily_rate_snapshot > 0),
    CONSTRAINT chk_res_total CHECK (total_estimated_cost >= 0),
    INDEX idx_reservations_vehicle_dates (vehicle_id, status, pickup_date, return_date),
    INDEX idx_reservations_customer_status (customer_id, status)
) ENGINE=InnoDB;

-- 9. Rental Records (Physical Pickup & Return Tracking)
CREATE TABLE IF NOT EXISTS rental_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reservation_id BIGINT NOT NULL UNIQUE,
    pickup_staff_id BIGINT NOT NULL,
    return_staff_id BIGINT NULL,
    actual_pickup_time DATETIME NOT NULL,
    actual_return_time DATETIME NULL,
    pickup_mileage INT UNSIGNED NOT NULL,
    return_mileage INT UNSIGNED NULL,
    pickup_condition_notes VARCHAR(500) NOT NULL,
    return_condition_notes VARCHAR(500) NULL,
    late_fee DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    damage_fee DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    final_total_cost DECIMAL(10, 2) NULL,
    status ENUM('ACTIVE', 'COMPLETED', 'OVERDUE') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_rental_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id),
    CONSTRAINT fk_rental_pickup_staff FOREIGN KEY (pickup_staff_id) REFERENCES staff(id),
    CONSTRAINT fk_rental_return_staff FOREIGN KEY (return_staff_id) REFERENCES staff(id),
    CONSTRAINT chk_rental_mileage CHECK (return_mileage IS NULL OR return_mileage >= pickup_mileage),
    CONSTRAINT chk_rental_fees CHECK (late_fee >= 0 AND damage_fee >= 0),
    INDEX idx_rental_records_status (status)
) ENGINE=InnoDB;

-- 10. Payments (Optional Module - Never Stores Card Numbers or CVV)
CREATE TABLE IF NOT EXISTS payments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    reservation_id BIGINT NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    payment_method ENUM('CARD', 'CASH', 'BANK_TRANSFER') NOT NULL,
    status ENUM('PENDING', 'PAID', 'REFUNDED', 'FAILED') NOT NULL DEFAULT 'PENDING',
    transaction_reference VARCHAR(100) NOT NULL UNIQUE,
    paid_at DATETIME NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_payments_reservation FOREIGN KEY (reservation_id) REFERENCES reservations(id),
    CONSTRAINT chk_payments_amount CHECK (amount > 0),
    INDEX idx_payments_reservation (reservation_id, status)
) ENGINE=InnoDB;

-- 11. Vehicle Maintenance Logs
CREATE TABLE IF NOT EXISTS vehicle_maintenance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    vehicle_id BIGINT NOT NULL,
    reported_by_staff_id BIGINT NOT NULL,
    description VARCHAR(500) NOT NULL,
    start_date DATE NOT NULL,
    end_date DATE NULL,
    cost DECIMAL(10, 2) NOT NULL DEFAULT 0.00,
    status ENUM('REPORTED', 'IN_PROGRESS', 'COMPLETED') NOT NULL DEFAULT 'REPORTED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_maint_vehicle FOREIGN KEY (vehicle_id) REFERENCES vehicles(id),
    CONSTRAINT fk_maint_staff FOREIGN KEY (reported_by_staff_id) REFERENCES staff(id),
    CONSTRAINT chk_maint_cost CHECK (cost >= 0),
    INDEX idx_maint_vehicle_status (vehicle_id, status)
) ENGINE=InnoDB;

-- 12. Audit Logs
CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(60) NOT NULL,
    entity_id BIGINT NULL,
    details VARCHAR(500) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_audit_entity (entity_type, entity_id),
    INDEX idx_audit_created (created_at)
) ENGINE=InnoDB;
