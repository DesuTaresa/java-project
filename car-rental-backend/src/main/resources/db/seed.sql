-- ============================================================================
-- Car Rental Management System - Idempotent Local Dev Seed Data
-- ============================================================================
-- Local development test credentials ONLY (change/remove before production):
--   Admin    : admin@carrental.local    / Admin123!
--   Staff    : staff@carrental.local    / Staff123!
--   Customer : customer@carrental.local / Customer123!
-- ============================================================================

USE car_rental_db;

-- 1. Roles
INSERT IGNORE INTO roles (name, description) VALUES
('ADMIN', 'System administrator with full fleet, user, and reporting control'),
('STAFF', 'Rental staff handling booking approvals, pickups, returns, and maintenance'),
('CUSTOMER', 'Registered customer able to browse and reserve vehicles');

-- 2. Users (real BCrypt cost-10 hashes)
INSERT IGNORE INTO users (role_id, email, password_hash, full_name, phone, is_active) VALUES
((SELECT id FROM roles WHERE name = 'ADMIN'),
 'admin@carrental.local',
 '$2a$10$b4K5GNlu76v3pplOBwhn3eob2x7I6LIRn5ewUyOWNE8swde/0SM8S',
 'System Administrator', '+1-555-0100', TRUE),

((SELECT id FROM roles WHERE name = 'STAFF'),
 'staff@carrental.local',
 '$2a$10$FvVlPBQad8bnd.Bsz1eNb.0XygyqLp2VzDw356JYivSOHb1FkrkTW',
 'Alex Morgan', '+1-555-0101', TRUE),

((SELECT id FROM roles WHERE name = 'CUSTOMER'),
 'customer@carrental.local',
 '$2a$10$CInucRvph7FrZe04G4E94uwDmAJO1cys14BVovmnRGudm3RlOORxm',
 'Sam Rivera', '+1-555-0102', TRUE);

-- 3. Staff & Customer 1-to-1 Profiles
INSERT IGNORE INTO staff (user_id, employee_code, branch_location, hire_date) VALUES
((SELECT id FROM users WHERE email = 'staff@carrental.local'),
 'EMP-001', 'Downtown Branch', '2025-01-15');

INSERT IGNORE INTO customers (user_id, driver_license_number, license_expiry_date, address) VALUES
((SELECT id FROM users WHERE email = 'customer@carrental.local'),
 'DL-100200300', '2030-06-30', '123 Main Street, Suite 4B');

-- 4. Vehicle Categories
INSERT IGNORE INTO vehicle_categories (name, description) VALUES
('Compact', 'Fuel-efficient city cars'),
('Sedan', 'Comfortable mid-size and executive sedans'),
('SUV', 'Spacious sport utility vehicles for families and long trips'),
('Electric', 'Zero-emission electric vehicles');

-- 5. Sample Vehicles
INSERT IGNORE INTO vehicles (category_id, make, model, year, license_plate, vin, transmission, fuel_type, seating_capacity, daily_rate, current_mileage, status) VALUES
((SELECT id FROM vehicle_categories WHERE name = 'Compact'),
 'Toyota', 'Corolla', 2023, 'ABC-101', 'JTDBR32E030000001', 'AUTOMATIC', 'HYBRID', 5, 45.00, 12500, 'AVAILABLE'),

((SELECT id FROM vehicle_categories WHERE name = 'Sedan'),
 'Honda', 'Accord', 2024, 'ABC-102', '1HGCV1F30RA000002', 'AUTOMATIC', 'PETROL', 5, 65.00, 8200, 'AVAILABLE'),

((SELECT id FROM vehicle_categories WHERE name = 'SUV'),
 'Ford', 'Explorer', 2023, 'ABC-103', '1FM5K8D80PGA00003', 'AUTOMATIC', 'PETROL', 7, 95.00, 18400, 'AVAILABLE'),

((SELECT id FROM vehicle_categories WHERE name = 'Electric'),
 'Tesla', 'Model 3', 2024, 'EV-202', '5YJ3E1EA0RF000004', 'AUTOMATIC', 'ELECTRIC', 5, 110.00, 4100, 'AVAILABLE');

-- 6. Primary Placeholder Images (insert only if vehicle has no primary image yet)
INSERT INTO vehicle_images (vehicle_id, image_url, is_primary)
SELECT v.id, 'https://placehold.co/800x500?text=Toyota+Corolla', TRUE
FROM vehicles v
WHERE v.license_plate = 'ABC-101'
  AND NOT EXISTS (SELECT 1 FROM vehicle_images i WHERE i.vehicle_id = v.id);

INSERT INTO vehicle_images (vehicle_id, image_url, is_primary)
SELECT v.id, 'https://placehold.co/800x500?text=Honda+Accord', TRUE
FROM vehicles v
WHERE v.license_plate = 'ABC-102'
  AND NOT EXISTS (SELECT 1 FROM vehicle_images i WHERE i.vehicle_id = v.id);

INSERT INTO vehicle_images (vehicle_id, image_url, is_primary)
SELECT v.id, 'https://placehold.co/800x500?text=Ford+Explorer', TRUE
FROM vehicles v
WHERE v.license_plate = 'ABC-103'
  AND NOT EXISTS (SELECT 1 FROM vehicle_images i WHERE i.vehicle_id = v.id);

INSERT INTO vehicle_images (vehicle_id, image_url, is_primary)
SELECT v.id, 'https://placehold.co/800x500?text=Tesla+Model+3', TRUE
FROM vehicles v
WHERE v.license_plate = 'EV-202'
  AND NOT EXISTS (SELECT 1 FROM vehicle_images i WHERE i.vehicle_id = v.id);
