# RentEase: Building Tenant & Rent Management System

## 1. Overview

RentEase is a RESTful backend API for managing residential buildings, rooms, tenants, tenancies, and rent/utility payments with strict role-based access control.

It supports three user roles:
- **OWNER**: Registers, creates and manages buildings, assigns/removes managers, and has full access to rooms, tenants, payments, and monthly reports in their buildings.
- **MANAGER**: Created by an Owner and assigned to specific buildings; manages rooms, tenants, and payments in assigned buildings only.
- **TENANT**: Created when added to a room; can view their own tenant record, room, building, and payment history, update their own name and phone, and pay their own pending monthly rent.

---

## 2. Technologies Used

- Java 17
- Spring Boot 4.2.0 (Web, Data JPA, Validation, Security)
- JWT (`jjwt`) for stateless authentication
- MySQL 8.x & Flyway (`V1__create_tables.sql`)
- Lombok
- springdoc-openapi (`springdoc-openapi-starter-webmvc-ui` 3.0.0) for Swagger UI
- JUnit 5, Mockito, and Testcontainers (MySQL 8.4)

---

## 3. Prerequisites

- JDK 17+
- Maven (or `./mvnw` wrapper included in the project)
- MySQL 8.0.16+
- Docker (required for running `RentFlowIT` integration tests with Testcontainers)

---

## 4. Setup Steps

1. **Create the MySQL database:**
   ```sql
   CREATE DATABASE rent_db;
   ```
2. **Set environment variables:**
   ```bash
   export DB_USERNAME=root
   export DB_PASSWORD=your_mysql_password
   export JWT_SECRET=your_256_bit_secret_key_here_at_least_32_chars
   ```
3. **Run the application:**
   ```bash
   ./mvnw spring-boot:run
   ```
   Flyway will automatically apply `src/main/resources/db/migration/V1__create_tables.sql` on startup.
4. **Run tests:**
   ```bash
   ./mvnw test -Dtest=TenantServiceImplTest,PaymentServiceImplTest,RentFlowIT
   ```

---

## 5. API Documentation

- **Swagger UI:** `http://localhost:8080/swagger-ui/index.html` (when running locally)
- **API Reference:** [docs/API_Request_Response.md](docs/API_Request_Response.md)
- **Postman Collection:** Place exported Postman collection (v2.1) and environment in `docs/postman/`

---

## 6. Roles and Access

| Resource / Action | OWNER | MANAGER | TENANT |
|---|---|---|---|
| Register (`POST /api/v1/auth/register`) | Public | - | - |
| Login (`POST /api/v1/auth/login`) | Public | Public | Public |
| Profile (`GET/PUT /api/v1/profile`) | Own | Own | Own |
| Create Manager (`POST /api/v1/users`) | Yes | No (403) | No (403) |
| Buildings (`POST/PUT/DELETE`) | Own | No (403) | No (403) |
| Buildings (`GET /buildings`, `GET /buildings/{id}`) | Own | Assigned only | Own building (`GET /{id}` only) |
| Building Managers (`POST/GET/DELETE /buildings/{id}/managers`) | Own | No (403) | No (403) |
| Rooms (`POST/PUT/DELETE`, `GET`) | Own | Assigned buildings | Own room (`GET /rooms/{id}` only) |
| Tenants (`POST/DELETE/move-out`, `GET /tenants`) | Own | Assigned buildings | No (403) |
| Tenants (`GET/PUT /tenants/{id}`) | Own | Assigned buildings | Own record (update name & phone only) |
| Payments (`POST/PUT/DELETE`, `GET /payments`) | Own | Assigned buildings | No (403) |
| Payments (`GET /tenants/{id}/payments`) | Own | Assigned buildings | Own payments |
| Pay Rent (`POST /api/v1/payments/{id}/pay`) | No (403) | No (403) | Own pending `MONTHLY_RENT` |

---

## 7. Database Design

- **Migration Script:** [docs/V1__create_tables.sql](docs/V1__create_tables.sql)
- **Core Tables:** `roles`, `users`, `buildings`, `building_managers`, `rooms`, `tenants`, `tenancies`, `payments`
- **Database-Enforced Rules:**
  - Unique `users.email`
  - Unique `(building_id, room_number)` on `rooms`
  - One active tenancy per room (`active_room_id` generated column) and per tenant (`active_tenant_id` generated column)
  - Unique `(tenancy_id, payment_type, billing_key)` on `payments` preventing duplicate deposits or duplicate monthly bills/rent

---

## 8. Project Structure

```text
src/main/java/com/example/rentease_api/
├── config/          # SecurityConfig, OpenApiConfig, ApiPaths
├── controller/      # Auth, Profile, User, Building, Room, Tenant, Payment
├── dto/             # request/ and response/ records
├── entity/          # JPA entities & BaseEntity
├── enums/           # RoleName, UserStatus, RoomType, RoomStatus, TenantType, TenancyStatus, PaymentType, PaymentStatus
├── exception/       # GlobalExceptionHandler & custom exceptions
├── repository/      # Spring Data JPA repositories
├── security/        # JwtService, JwtAuthFilter, CustomUserDetails, AccessService
└── service/         # Service interfaces and impl/
```

---

## 9. Assumptions

- All endpoints are versioned under `/api/v1`; the profile endpoint is `/api/v1/profile` instead of `/api/users/me`.
- Managers can manage rooms, tenants, and payments in assigned buildings, but cannot create, edit, or delete buildings or managers.
- A tenant can pay only their own pending monthly rent through `POST /api/v1/payments/{id}/pay`. It records a payment made outside the system and is not verified automatically.
- A paid payment's amount is locked, it cannot go back to pending, and it cannot be deleted. A building can be deleted only without rooms; a room only without tenancy history; a tenant only without payments.
- The tenant list shows current tenants by default (`status=ACTIVE`).
- `users.phone` is optional.
- List endpoints are paged (`page`, `size`).

---
