# UrbanPark – Parking Space Rental Platform

UrbanPark is a peer-to-peer parking slot sharing platform for India where space owners monetize idle residential or commercial parking bays over defined time windows and drivers discover, book, and manage nearby spots by vehicle type and schedule.

## Features

- JWT-based authentication with `OWNER` and `DRIVER` roles and BCrypt password hashing
- Owner listing management (create, update, soft-deactivate) and non-overlapping weekly availability rules
- Public geospatial parking search (`ST_Distance_Sphere` + bounding box) filtered by date, time window, radius, and vehicle type (`BIKE`, `CAR`, `SUV`)
- Concurrency-safe booking creation with pessimistic row locking to prevent double bookings
- Booking lifecycle transitions (`PENDING` -> `CONFIRMED` -> `COMPLETED`, `CANCELLED` with mock refund), automatic expiry of stale `PENDING` bookings (`@Scheduled`, default 15 min), and simulated payment
- Owner dashboard for listing management, booking history, status filtering, and earnings breakdown (gross, platform fee, net)
- OpenAPI / Swagger UI documentation with Bearer JWT support

## Live Demo

- **Frontend**: https://urbanppark.vercel.app
- **Demo accounts** (password for all: `Demo@1234`):
  - Owners: `owner1@urbanpark.demo`, `owner2@urbanpark.demo`
  - Drivers: `driver1@urbanpark.demo`, `driver2@urbanpark.demo`
- **Quick demo flow**:
  1. Sign in as `driver1@urbanpark.demo`, search nearby spots (e.g. Greater Noida), open a listing, and create a `PENDING` booking.
  2. Sign in as `owner1@urbanpark.demo`, open **Owner Bookings** to confirm or cancel the booking, and check **My Listings** / **Earnings**.
  3. Back as `driver1@urbanpark.demo` in **My Bookings**, click **Simulate payment** on a `CONFIRMED` booking (no real money is charged).

## Tech Stack

- **Backend**: Java 21, Spring Boot 3.4, Maven, Spring Web, Spring Data JPA, Spring Security, Bean Validation, Lombok, jjwt, springdoc-openapi
- **Database**: MySQL 8 (local via Docker Compose; `ddl-auto=validate`, schema managed via `db/schema.sql`)
- **Frontend**: React 19, Vite, JavaScript, Tailwind CSS, Axios, React Router, Leaflet + OpenStreetMap

## Architecture

Layered backend architecture (`controller` -> `service` -> `repository` -> `entity`), with DTOs at the API boundary and all lazy-loaded entity mappings resolved inside `@Transactional` service methods:

```text
HTTP Request (JWT)
  -> JwtAuthFilter -> SecurityFilterChain
  -> Controller (validation, auth principal)
  -> Service (@Transactional business rules & DTO mapping)
  -> Repository (Spring Data JPA / native MySQL spatial & locking queries)
  -> MySQL 8 (InnoDB)
```

## Run Locally

1. Start MySQL 8 with Docker Compose (initializes `db/schema.sql` and `db/seed.sql` on a fresh volume):
   ```bash
   docker compose up -d
   ```
   Local DB credentials (from `docker-compose.yml`): database `urbanpark`, user `urbanuser`, password `urbanpass`, port `3306`.

2. Start the Spring Boot backend (uses the `local` profile by default):
   ```bash
   cd backend && ./mvnw spring-boot:run
   ```

3. Start the React frontend (runs at http://localhost:5173):
   ```bash
   cd frontend && npm install && npm run dev
   ```

4. Open Swagger UI:
   - http://localhost:8080/swagger-ui.html

5. Demo accounts (password for all: `Demo@1234`):
   - `owner1@urbanpark.demo` (`OWNER`)
   - `owner2@urbanpark.demo` (`OWNER`)
   - `driver1@urbanpark.demo` (`DRIVER`)
   - `driver2@urbanpark.demo` (`DRIVER`)

## Running Tests & Checks

- **Backend integration tests** (requires local MySQL running via `docker compose up -d`):
  ```bash
  cd backend && ./mvnw test
  ```
  Covers concurrent booking locking (`BookingConcurrencyTest`), role/ownership security (`SecurityIntegrationTest`), and `PENDING` auto-expiry (`BookingExpiryTest`).
- **Frontend lint & build**:
  ```bash
  cd frontend && npm run lint && npm run build
  ```

## API Summary

| Method | Path | Role Required | Description |
| --- | --- | --- | --- |
| GET | `/api/health` | Public | Health check (`{"status":"UP"}`) |
| POST | `/api/auth/register` | Public | Register a new `OWNER` or `DRIVER` account |
| POST | `/api/auth/login` | Public | Authenticate and receive a JWT |
| GET | `/api/auth/me` | Authenticated | Get the current user's profile |
| GET | `/api/search` | Public | Search nearby available listings for a time window |
| POST | `/api/listings` | `OWNER` | Create a new parking listing |
| GET | `/api/listings/mine` | `OWNER` | List all listings owned by the current owner |
| GET | `/api/listings/{id}` | Public | Get an active listing by ID |
| PUT | `/api/listings/{id}` | `OWNER` | Update an owned listing |
| DELETE | `/api/listings/{id}` | `OWNER` | Soft-deactivate an owned listing |
| POST | `/api/listings/{id}/availability` | `OWNER` | Add a weekly availability rule to a listing |
| GET | `/api/listings/{id}/availability` | Public | List availability rules for an active listing |
| DELETE | `/api/listings/{id}/availability/{ruleId}` | `OWNER` | Delete an availability rule from an owned listing |
| POST | `/api/bookings` | `DRIVER` | Create a booking for a listing and time window |
| GET | `/api/bookings/mine` | `DRIVER` | List the current driver's bookings (newest start first) |
| GET | `/api/bookings/{id}` | Authenticated (driver or listing owner) | Get booking details |
| PATCH | `/api/bookings/{id}/confirm` | `OWNER` | Confirm a `PENDING` booking |
| PATCH | `/api/bookings/{id}/cancel` | Authenticated (driver or listing owner) | Cancel a `PENDING` or `CONFIRMED` booking |
| PATCH | `/api/bookings/{id}/complete` | `OWNER` | Mark a `CONFIRMED` booking as `COMPLETED` |
| PATCH | `/api/bookings/{id}/pay` | `DRIVER` | Mark a `CONFIRMED` booking as `PAID` (mock) |
| GET | `/api/owner/bookings` | `OWNER` | List bookings across the owner's listings (optional `status`) |
| GET | `/api/owner/earnings` | `OWNER` | Get booking counts and earnings summary |

## How Double Booking Is Prevented

Inside `BookingService.createBooking` (`@Transactional`), the listing row is locked **first** using `SELECT ... FOR UPDATE` (`findByIdForUpdate`) before any plain `SELECT` runs. Because MySQL InnoDB `REPEATABLE READ` establishes its consistent-read snapshot at the first plain `SELECT`, locking the listing row first serializes concurrent booking transactions for the same listing and ensures the subsequent overlap check (`findOverlappingForUpdate`) sees every committed booking.

The overlap rule is:
```text
existing.start < new.end AND existing.end > new.start
```
Touching windows (e.g., `12:00–14:00` and `14:00–16:00`) do not overlap and are permitted. Verified by `BookingConcurrencyTest` (`backend/src/test/java/com/urbanpark/BookingConcurrencyTest.java`), where 10 concurrent threads target the same listing and slot and exactly 1 succeeds while 9 fail with `ConflictException`.

## Booking Lifecycle

```text
                confirm (OWNER, before start)
  [PENDING] ------------------------------------> [CONFIRMED] ---> pay (DRIVER): paymentStatus = PAID
      |                                                |
      | cancel (OWNER/DRIVER, before start)            | complete (OWNER, at/after start)
      v                                                v
  [CANCELLED] <----------------------------------- [COMPLETED]
   (if PAID, paymentStatus resets to UNPAID)
```

## Known Limitations

- A single availability rule must cover the entire requested booking window.
- Overnight windows (spanning midnight) are not supported.
- Payment is simulated (`PATCH /api/bookings/{id}/pay`), with no real payment gateway.
- Vehicle type filtering in search is an exact match (`BIKE`, `CAR`, or `SUV`).
- Nearby search relies on MySQL `ST_Distance_Sphere`.

## Roadmap

- Driver and owner ratings
- Real payment gateway integration
