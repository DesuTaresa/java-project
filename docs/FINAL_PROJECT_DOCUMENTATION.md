# Car Rental Management System — Final Software Engineering Documentation

## 1. Project Introduction
The **Car Rental Management System** is a full-stack web application connecting rental customers, branch rental staff, and fleet administrators. It is built without Spring or ORM frameworks, using **Java 21**, **Jakarta Servlet 6.0**, **raw JDBC (`PreparedStatement`)**, **HikariCP**, **MySQL 8.4**, and **Apache Tomcat 10.1** on the backend, paired with a **React 18 + Vite + Tailwind CSS** Single-Page Application on the frontend.

## 2. Problem Statement
Manual spreadsheet or paper-based rental tracking leads to overlapping bookings, inconsistent daily pricing when rates change, missing vehicle odometer/condition logs, and weak access control between branch staff and administrators. This platform eliminates those failures with transactional database locking, snapshot pricing, and strict server-side role enforcement.

## 3. Project Objectives
- Provide customers with self-service account registration, live fleet filtering, date-based cost calculation, and online booking/cancellation.
- Prevent concurrent double bookings using InnoDB row-level locking (`SELECT ... FOR UPDATE`) and date-overlap SQL.
- Equip rental staff with structured workflows for booking approval/rejection, vehicle pickup/return inspections, automatic late-fee calculation, and maintenance reporting.
- Give administrators centralized fleet/category CRUD, customer/staff account lifecycle controls, and real-time operational KPIs.

## 4. Project Scope
### In Scope (Implemented)
- Session-based authentication (`HttpSession` + `HttpOnly` cookie) with BCrypt password hashing and 3 roles (`ADMIN`, `STAFF`, `CUSTOMER`).
- Vehicle categories, fleet CRUD, soft-retire fallback, primary/gallery image management, and dynamic multi-criteria search with date-availability filtering.
- Concurrency-safe reservation workflow (`PENDING → APPROVED → ACTIVE → COMPLETED`, plus `REJECTED` and `CANCELLED`).
- Physical pickup/return tracking with mileage validation, `1.5×` daily-rate late fees, damage fees, and maintenance logging.
- Admin KPI dashboard computing fleet, booking, rental, and completed rental revenue metrics.
- OpenAPI 3.0.3 specification (`docs/openapi.yaml`) and Postman v2.1 collection (`docs/CarRentalAPI.postman_collection.json`).

### Excluded / Optional Scope
- **Phase 8 Payment Processing (`payments` table):** Excluded from this release per scope selection; revenue KPIs are derived from `rental_records.final_total_cost`. The `payments` table remains ready in `schema.sql` for future integration.

## 5. Functional Requirements
- **FR-1 Authentication & Profile:** Customer registration, BCrypt login, session logout, `/auth/me`, and profile updates (`users` + `customers`).
- **FR-2 Fleet & Categories:** Public catalog browsing/filtering; admin CRUD for categories, vehicles, and image URLs; staff/admin status toggles (`AVAILABLE`/`MAINTENANCE`, admin-only `RETIRED`).
- **FR-3 Availability & Reservations:** Public date-range availability & cost estimator; customer booking creation and eligible cancellation; staff/admin approval and rejection (with mandatory reason).
- **FR-4 Rentals & Maintenance:** Staff pickup handover (`APPROVED → ACTIVE`), return inspection (`ACTIVE → COMPLETED` with late/damage fee computation), and maintenance issue logging.
- **FR-5 Admin Governance:** Live KPI dashboard, customer account activation/deactivation (with self-lockout guard), and staff onboarding.

## 6. Non-Functional Requirements
- **Security:** `PreparedStatement` everywhere (zero SQL concatenation), BCrypt salted hashing, `HttpOnly` session cookies, server-side RBAC failing closed on unknown paths, credentialed exact-origin CORS, and environment-variable secrets.
- **Concurrency & Data Integrity:** 3NF relational schema, `CHECK` constraints, `FOREIGN KEY` constraints, rate snapshots, and consistent lock ordering (`vehicles → reservations → rental_records`).
- **Maintainability:** Clean 7-layer backend separation (`filter`, `servlet`, `service`, `dao`, `model`, `dto`, `exception`, `util`, `config`) and modular React layouts/services.

## 7. System Actors
| Actor | Role Code | Responsibilities |
| :--- | :--- | :--- |
| **Customer** | `CUSTOMER` | Registers, manages profile/license, searches available cars, checks prices, submits/cancels reservations, views rental history. |
| **Rental Staff** | `STAFF` | Reviews pending bookings, approves/rejects requests, records pickups and returns, calculates/applies damage fees, logs maintenance. |
| **Administrator** | `ADMIN` | Views dashboard KPIs, manages categories/vehicles/photos, manages customer access, onboards staff, monitors all bookings and rentals. |

## 8. Use Case Descriptions
- **UC-01 Register & Authenticate:** Customer submits unique email and driver's license; backend hashes password with BCrypt and persists `users` + `customers` atomically. Login issues a fresh `HttpSession` after invalidating any prior session.
- **UC-02 Check Availability & Reserve:** Customer selects dates; backend verifies `returnDate > pickupDate`, locks `vehicles` row `FOR UPDATE`, checks overlapping `PENDING`/`APPROVED`/`ACTIVE` rows, snapshots `daily_rate`, and inserts `PENDING` reservation.
- **UC-03 Approve / Reject / Cancel:** Staff approves (`PENDING → APPROVED`, re-verifying overlap) or rejects with reason (`PENDING → REJECTED`). Customer cancels own `PENDING` or `APPROVED` booking (`→ CANCELLED`).
- **UC-04 Pickup & Return:** Staff hands over keys (`APPROVED → ACTIVE`, inserts `rental_records`, updates vehicle mileage). On return (`ACTIVE → COMPLETED`), backend computes `lateFee = dailyRate × 1.50 × lateDays`, adds `damageFee`, updates vehicle mileage/status, and completes the reservation.

## 9. Use Case Diagram

```mermaid
flowchart LR
    C["Customer"] --> UC1["Browse & Filter Fleet"]
    C --> UC2["Check Availability & Reserve"]
    C --> UC3["Cancel Eligible Booking & Edit Profile"]
    S["Rental Staff"] --> UC4["Approve / Reject Bookings"]
    S --> UC5["Record Pickup & Return"]
    S --> UC6["Report Vehicle Maintenance"]
    A["Administrator"] --> UC7["Manage Categories, Fleet & Photos"]
    A --> UC8["Manage Customers & Onboard Staff"]
    A --> UC9["View Dashboard KPIs"]
```

## 10. System Architecture Diagram

```mermaid
flowchart TD
    UI["React 18 SPA (Vite :5173, Axios withCredentials)"] -->|HTTP JSON + JSESSIONID Cookie| F["Filter Chain: CorsFilter -> AuthFilter -> RoleAuthorizationFilter"]
    F --> SV["Presentation Layer: BaseServlet + 9 Thin HttpServlets"]
    SV -->|Request DTO| S["Service Layer: Business Rules, Pricing, JDBC Transactions"]
    S -->|Domain Model| D["DAO Layer: Interfaces + Jdbc*Dao (PreparedStatement)"]
    D -->|HikariCP Pool| DB[("MySQL 8.4 InnoDB :3306")]
    S -.->|AppException Hierarchy| E["Centralized Error Mapping (400/401/403/404/409/500)"]
```

### Reservation State Lifecycle

```mermaid
stateDiagram-v2
    [*] --> PENDING: Customer submits booking
    PENDING --> APPROVED: Staff/Admin approves
    PENDING --> REJECTED: Staff/Admin rejects (with reason)
    PENDING --> CANCELLED: Customer cancels
    APPROVED --> CANCELLED: Customer cancels before pickup
    APPROVED --> ACTIVE: Staff records pickup
    ACTIVE --> COMPLETED: Staff/Admin records return
```

## 11. ER Diagram

```mermaid
erDiagram
    ROLES ||--o{ USERS : assigns
    USERS ||--o| CUSTOMERS : extends
    USERS ||--o| STAFF : extends
    USERS ||--o{ AUDIT_LOGS : triggers
    VEHICLE_CATEGORIES ||--o{ VEHICLES : categorizes
    VEHICLES ||--o{ VEHICLE_IMAGES : has
    VEHICLES ||--o{ VEHICLE_MAINTENANCE : undergoes
    STAFF ||--o{ VEHICLE_MAINTENANCE : reports
    CUSTOMERS ||--o{ RESERVATIONS : places
    VEHICLES ||--o{ RESERVATIONS : booked_in
    STAFF ||--o{ RESERVATIONS : reviews
    RESERVATIONS ||--o| RENTAL_RECORDS : fulfilled_by
    STAFF ||--o{ RENTAL_RECORDS : handles
    RESERVATIONS ||--o{ PAYMENTS : paid_via
```

## 12. Database Documentation
- **Schema File:** `car-rental-backend/src/main/resources/db/schema.sql` (12 InnoDB tables normalized to 3NF, `utf8mb4_unicode_ci`).
- **Seed File:** `car-rental-backend/src/main/resources/db/seed.sql` (idempotent `INSERT IGNORE` for roles, sample categories, 4 vehicles, placeholder images, and BCrypt-hashed dev accounts).
- **Key Composite Indexes:** `idx_reservations_vehicle_dates(vehicle_id, status, pickup_date, return_date)`, `idx_reservations_customer_status(customer_id, status)`, `idx_vehicles_category_status(category_id, status, daily_rate)`, `idx_rental_records_status(status)`.

## 13. Backend Architecture (`com.carrental`)
- **`config`:** `AppConfig` (OS env loader), `DatabaseConfig` (`@WebListener` HikariCP pool lifecycle).
- **`filter`:** `CorsFilter` → `AuthFilter` → `RoleAuthorizationFilter` (explicit order in `web.xml`), backed by `SecurityPolicy`.
- **`servlet`:** `BaseServlet`, `HealthServlet`, `AuthServlet`, `UserServlet`, `StaffServlet`, `CategoryServlet`, `VehicleServlet`, `ReservationServlet`, `RentalServlet`, `DashboardServlet`.
- **`service`:** `AuthService`, `UserService`, `StaffService`, `CategoryService`, `VehicleService`, `ReservationService`, `RentalService`, `DashboardService`.
- **`dao` & `dao.jdbc`:** Interface + JDBC implementation pairs (`RoleDao`, `UserDao`, `CustomerDao`, `StaffDao`, `CategoryDao`, `VehicleDao`, `VehicleImageDao`, `ReservationDao`, `RentalRecordDao`, `VehicleMaintenanceDao`, `DashboardDao`).
- **`model` & `dto`:** Domain POJOs/enums and Java 21 `record` Request/Response DTOs.
- **`exception` & `util`:** `AppException` hierarchy, `JsonUtil`, `PasswordUtil`, `ValidationUtil`, `JdbcUtil`, `SessionKeys`.

## 14. REST API Documentation
- **Machine-Readable Contract:** `docs/openapi.yaml` (OpenAPI 3.0.3, 29 paths).
- **Postman Collection:** `docs/CarRentalAPI.postman_collection.json` (6 folders with test assertions).
- **Standard Envelopes:**
  - Success: `{"success": true, "message": "...", "data": ...}`
  - Error: `{"success": false, "error": "CODE", "message": "...", "details": [...]}`

## 15. Frontend Architecture (`car-rental-frontend/src`)
- **Layouts:** `PublicLayout`, `CustomerLayout`, `StaffLayout`, `AdminLayout` (the latter three share `DashboardSidebarLayout`).
- **State & Routing:** `AuthContext` + `useAuth` hydrate session state via `/api/auth/me` and clear state on 401 via Axios response interceptor; `ProtectedRoute` enforces role access; `ErrorBoundary` catches render errors.
- **Services:** `api.js`, `authService.js`, `vehicleService.js`, `reservationService.js`, `rentalService.js`, `adminService.js`.
- **Pages:** Public (`HomePage`, `VehiclesPage`, `VehicleDetailPage`, `LoginPage`, `RegisterPage`), Customer (`CustomerOverviewPage`, `CustomerReservationsPage`, `CustomerRentalsPage`, `CustomerProfilePage`), Staff (`StaffRentalsPage`, `StaffMaintenancePage`, reused `AdminReservationsPage`), Admin (`AdminDashboardPage`, `AdminVehiclesPage`, `AdminCategoriesPage`, `AdminReservationsPage`, `AdminRentalsPage`, `AdminCustomersPage`, `AdminStaffPage`).

## 16. Security Considerations
- BCrypt password hashing (`jBCrypt` cost 10); password hashes never leave the DAO/Service layers.
- `HttpOnly` session cookies (`web.xml`) + session invalidation/recreation on login to prevent session fixation.
- Strict server-side authorization in `RoleAuthorizationFilter` + `SecurityPolicy` (fail closed) and per-record ownership checks in `ReservationService`.
- Least-privilege MySQL application user (`SELECT, INSERT, UPDATE, DELETE` only) configured via environment variables (`DB_URL`, `DB_USER`, `DB_PASSWORD`, `FRONTEND_ORIGIN`).

## 17. Testing Strategy
- **Automated Backend Unit Tests (`mvn test`):** 46 JUnit 5 + Mockito tests across 10 test classes covering utilities, JDBC transaction commits/rollbacks, RBAC policy rules, auth, categories, vehicles, reservations/conflicts, rentals/late-fee math, profiles, and staff creation.
- **Frontend Production Verification (`npm run build`):** Vite bundle verification across all routes, forms, and Tailwind styles.
- **End-to-End Integration:** Postman collection (`docs/CarRentalAPI.postman_collection.json`) + browser manual flows across Customer, Staff, and Admin roles.

## 18. Deployment Strategy
1. Execute `schema.sql` (and optionally non-dev seed roles/categories) on production MySQL 8.4 with a least-privilege DB user.
2. Export `DB_URL`, `DB_USER`, `DB_PASSWORD`, and `FRONTEND_ORIGIN` in Tomcat's `bin/setenv.sh`.
3. Build backend with `mvn clean package` and deploy `target/car-rental.war` to Apache Tomcat 10.1 `webapps/`.
4. Build frontend with `npm run build` (`VITE_API_BASE_URL` pointing to production `/car-rental/api`) and serve `dist/` via Nginx/Apache HTTP Server over HTTPS, reverse-proxying `/car-rental/api` to Tomcat.

## 19. Future Improvements
- Implement Optional Phase 8 (`payments` table + `PaymentServlet`/Stripe/gateway webhook verification).
- Add automated scheduled job to mark overdue rentals (`rental_records.status = 'OVERDUE'`) and email customer reminders.
- Add `audit_logs` DAO/interceptor recording administrative fleet/user mutations.
- Add file/object-storage upload (e.g., S3/MinIO) for vehicle photos instead of external URLs, plus server-side pagination on large lists.
