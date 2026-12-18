# Car Rental Management System

Full-stack Car Rental Management System built with **Java 21**, **Jakarta Servlet 6.0**, **raw JDBC (`PreparedStatement`)**, **HikariCP**, **MySQL 8.4**, **Apache Tomcat 10.1**, and **React 18 + Vite + Tailwind CSS**.

*(No Spring Boot, no Hibernate, no JPA/ORM.)*

## Repository Layout

- `car-rental-backend/` — Layered Java Servlet REST API (`filter`, `servlet`, `service`, `dao`, `model`, `dto`, `exception`, `util`, `config`) + 46 JUnit 5/Mockito tests
- `car-rental-frontend/` — React SPA with separate `Public`, `Customer`, `Staff`, and `Admin` role layouts
- `docs/openapi.yaml` — OpenAPI 3.0.3 API specification (29 implemented paths)
- `docs/CarRentalAPI.postman_collection.json` — Importable Postman v2.1 test collection
- `Car_Rental_Management_System_Documentation.pdf` — Master technical blueprint & roadmap

## Quick Start

### 1. Database (MySQL 8.4)
```bash
sudo systemctl start mysql
sudo mysql < car-rental-backend/src/main/resources/db/schema.sql
sudo mysql < car-rental-backend/src/main/resources/db/seed.sql
```
Create a least-privilege application user (`car_rental_user`) with `SELECT, INSERT, UPDATE, DELETE ON car_rental_db.*`.

Local dev seed accounts (change/remove before production):
- **Admin:** `admin@carrental.local` / `Admin123!`
- **Staff:** `staff@carrental.local` / `Staff123!`
- **Customer:** `customer@carrental.local` / `Customer123!`

### 2. Backend (Maven + Apache Tomcat 10.1)
Configure environment variables in Tomcat's `bin/setenv.sh`:
```bash
export DB_URL="jdbc:mysql://localhost:3306/car_rental_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USER="car_rental_user"
export DB_PASSWORD="your_password"
export FRONTEND_ORIGIN="http://localhost:5173"
```
Build, test, and deploy:
```bash
cd car-rental-backend
mvn clean test package
cp target/car-rental.war ~/servers/tomcat10/webapps/
~/servers/tomcat10/bin/startup.sh
```
Health check: `http://localhost:8080/car-rental/api/health`

### 3. Frontend (React + Vite)
```bash
cd car-rental-frontend
cp .env.example .env   # if not already present
npm install
npm run dev
```
Open `http://localhost:5173`.
