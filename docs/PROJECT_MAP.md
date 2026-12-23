# UrbanPark Project Map

## 1. Backend

### Endpoints & Roles
Configured in [SecurityConfig.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/config/SecurityConfig.java) (`securityFilterChain`).

| Method | Path | Access / Role | Controller Method |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Public (`permitAll`) | [HealthController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/HealthController.java) `health()` |
| `POST` | `/api/auth/register` | Public (`permitAll`) | [AuthController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/AuthController.java) `register()` |
| `POST` | `/api/auth/login` | Public (`permitAll`) | [AuthController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/AuthController.java) `login()` |
| `GET` | `/api/auth/me` | Authenticated | [AuthController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/AuthController.java) `me()` |
| `GET` | `/api/search` | Public (`permitAll`) | [SearchController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/SearchController.java) `search()` |
| `POST` | `/api/listings` | `OWNER` | [ListingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/ListingController.java) `create()` |
| `GET` | `/api/listings/mine` | `OWNER` | [ListingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/ListingController.java) `getMine()` |
| `GET` | `/api/listings/{id}` | Public (`permitAll`) | [ListingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/ListingController.java) `getById()` |
| `PUT` | `/api/listings/{id}` | `OWNER` (must own listing) | [ListingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/ListingController.java) `update()` |
| `DELETE` | `/api/listings/{id}` | `OWNER` (must own listing) | [ListingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/ListingController.java) `deactivate()` |
| `POST` | `/api/listings/{id}/availability` | `OWNER` (must own listing) | [ListingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/ListingController.java) `addRule()` |
| `GET` | `/api/listings/{id}/availability` | Public (`permitAll`; inactive listings require owning `OWNER`) | [ListingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/ListingController.java) `getRules()` |
| `DELETE` | `/api/listings/{id}/availability/{ruleId}` | `OWNER` (must own listing) | [ListingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/ListingController.java) `deleteRule()` |
| `POST` | `/api/bookings` | `DRIVER` | [BookingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/BookingController.java) `create()` |
| `GET` | `/api/bookings/mine` | `DRIVER` | [BookingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/BookingController.java) `getMine()` |
| `GET` | `/api/bookings/{id}` | Authenticated (driver or listing owner) | [BookingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/BookingController.java) `getById()` |
| `PATCH` | `/api/bookings/{id}/confirm` | `OWNER` (must own listing) | [BookingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/BookingController.java) `confirm()` |
| `PATCH` | `/api/bookings/{id}/cancel` | Authenticated (driver or listing owner) | [BookingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/BookingController.java) `cancel()` |
| `PATCH` | `/api/bookings/{id}/complete` | `OWNER` (must own listing) | [BookingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/BookingController.java) `complete()` |
| `PATCH` | `/api/bookings/{id}/pay` | `DRIVER` (must be booking's driver) | [BookingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/BookingController.java) `pay()` |
| `GET` | `/api/owner/bookings` | `OWNER` (optional `status` param) | [OwnerController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/OwnerController.java) `getBookings()` |
| `GET` | `/api/owner/earnings` | `OWNER` | [OwnerController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/OwnerController.java) `getEarnings()` |

Swagger/OpenAPI endpoints (`/swagger-ui/**`, `/swagger-ui.html`, `/v3/api-docs/**`) are also `permitAll` in [SecurityConfig.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/config/SecurityConfig.java).

### Entities & Relationships
- [User.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/entity/User.java) (`users` table): `id`, `name`, `email` (unique), `phone`, `passwordHash`, `role` (`Role`: `OWNER` / `DRIVER`), `createdAt`.
- [Listing.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/entity/Listing.java) (`listings` table): `id`, `owner` (`@ManyToOne` -> `User`, `owner_id`), `title`, `description`, `address`, `city`, `latitude`, `longitude`, `vehicleType` (`VehicleType`), `pricePerHour`, `photoUrl`, `parkingDetails`, `active` (default `true`), `createdAt`.
- [AvailabilityRule.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/entity/AvailabilityRule.java) (`availability_rules` table): `id`, `listing` (`@ManyToOne` -> `Listing`, `listing_id`), `dayOfWeek` (`DayOfWeek`), `startTime`, `endTime`.
- [Booking.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/entity/Booking.java) (`bookings` table): `id`, `listing` (`@ManyToOne` -> `Listing`, `listing_id`), `driver` (`@ManyToOne` -> `User`, `driver_id`), `startTime`, `endTime`, `totalAmount`, `status` (`BookingStatus`, default `PENDING`), `paymentStatus` (`PaymentStatus`: `UNPAID` / `PAID` / `REFUNDED`, default `UNPAID`), `createdAt`.

### Key Services
- [AuthService.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/service/AuthService.java): `register()`, `login()`, `getCurrentUser()` — BCrypt password hashing and JWT issuance via `JwtService`.
- [ListingService.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/service/ListingService.java): `create()`, `getById()`, `getMine()`, `update()`, `deactivate()` (soft-delete `active = false`), `addRule()` (rejects overlapping rules on the same day), `getRules()` (allows active listings publicly, and inactive listings only for the owning `OWNER`), `deleteRule()`.
- [SearchService.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/service/SearchService.java): `search()` — validates coordinates, radius (`0.1`–`50.0` km), duration (`>= 30` min), and `AppTime` (`Asia/Kolkata`) non-past window; queries [ListingRepository.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/repository/ListingRepository.java) `findNearbyAvailable()` using bounding box + MySQL `ST_Distance_Sphere`, matching `availability_rules`, and excluding overlapping `PENDING`/`CONFIRMED` bookings.
- [BookingService.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/service/BookingService.java): `createBooking()` (locks `Listing` row first via `findByIdForUpdate`, then checks availability and `findOverlappingForUpdate`), `getMine()`, `getById()`, `confirm()`, `cancel()`, `complete()`, `pay()`, and `@Scheduled(fixedDelay = 60000)` `expireStalePendingBookings()` (30-minute default cutoff in `Asia/Kolkata` via [AppTime.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/config/AppTime.java)).
- [OwnerService.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/service/OwnerService.java): `getBookings()` and `getEarnings()` (counts by status + `sumPaidCompletedForOwner` minus `app.commission-percent` platform fee).

---

## 2. Frontend

Routes defined in [App.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/App.jsx), auth state in [AuthContext.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/context/AuthContext.jsx), HTTP client in [client.js](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/api/client.js).

| Route | Guard | Page Component | APIs Called |
| --- | --- | --- | --- |
| `/` | Public | [Home.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/pages/Home.jsx) | None (links to `/search`, `/register`) |
| `/login` | Public | [Login.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/pages/Login.jsx) | `POST /api/auth/login` (via `AuthContext.login()`) |
| `/register` | Public | [Register.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/pages/Register.jsx) | `POST /api/auth/register` (via `AuthContext.register()`) |
| `/search` | Public | [Search.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/pages/Search.jsx) | `GET /api/search` |
| `/listings/:id` | Public | [ListingDetail.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/pages/ListingDetail.jsx) | `GET /api/listings/{id}`, `GET /api/listings/{id}/availability`, `POST /api/bookings` |
| `/my-bookings` | `ProtectedRoute role="DRIVER"` | [MyBookings.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/pages/MyBookings.jsx) | `GET /api/bookings/mine`, `PATCH /api/bookings/{id}/pay`, `PATCH /api/bookings/{id}/cancel` |
| `/owner/listings` | `ProtectedRoute role="OWNER"` | [MyListings.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/pages/owner/MyListings.jsx) | `GET /api/listings/mine`, `POST /api/listings`, `PUT /api/listings/{id}`, `DELETE /api/listings/{id}`, `GET /api/listings/{id}/availability`, `POST /api/listings/{id}/availability`, `DELETE /api/listings/{id}/availability/{ruleId}` |
| `/owner/bookings` | `ProtectedRoute role="OWNER"` | [OwnerBookings.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/pages/owner/OwnerBookings.jsx) | `GET /api/owner/bookings`, `PATCH /api/bookings/{id}/confirm`, `PATCH /api/bookings/{id}/complete`, `PATCH /api/bookings/{id}/cancel` |
| `/owner/earnings` | `ProtectedRoute role="OWNER"` | [Earnings.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/pages/owner/Earnings.jsx) | `GET /api/owner/earnings` |
| `*` | Public | [NotFound.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/pages/NotFound.jsx) | None |

On startup with a stored token, [AuthContext.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/context/AuthContext.jsx) also calls `GET /api/auth/me`.

---

## 3. Booking Status Transitions (As Coded)

Implemented in [BookingService.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/service/BookingService.java), [Booking.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/entity/Booking.java), [AppTime.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/config/AppTime.java), and [BookingRepository.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/repository/BookingRepository.java):

- **Create** (`createBooking()`): Initial state `status = PENDING`, `paymentStatus = UNPAID`, `createdAt` set in `Asia/Kolkata` (`AppTime.nowDateTime()`).
- **`PENDING` -> `CONFIRMED`** (`confirm()`): `OWNER` of the listing only, when `status == PENDING` and `AppTime.nowDateTime().isBefore(booking.getStartTime())`.
- **`PENDING` or `CONFIRMED` -> `CANCELLED`** (`cancel()`): Booking's `driver` or listing's `owner`, when `status` is `PENDING` or `CONFIRMED` and `AppTime.nowDateTime().isBefore(booking.getStartTime())`. If `paymentStatus == PAID`, sets `paymentStatus` to `REFUNDED` (displayed as `"Refunded (simulated)"` in [StatusBadge.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/components/StatusBadge.jsx)); `UNPAID` stays `UNPAID`. Refunded bookings cannot be paid (`pay()` requires `CONFIRMED` + `UNPAID`) or counted in owner earnings (`sumPaidCompletedForOwner()` requires `COMPLETED` + `PAID`).
- **`PENDING` -> `CANCELLED` (auto-expiry)** (`expireStalePendingBookings()` -> `BookingRepository.expirePendingBookings()`): Scheduled every 60s (`@Scheduled(fixedDelay = 60000)`), cancels `PENDING` rows where `createdAt < AppTime.nowDateTime().minusMinutes(pendingExpiryMinutes)` (`30` minutes across config, tests, and README).
- **`CONFIRMED` -> `COMPLETED`** (`complete()`): `OWNER` of the listing only, when `status == CONFIRMED`, `paymentStatus == PAID`, and `!AppTime.nowDateTime().isBefore(booking.getStartTime())` (at or after start time in `Asia/Kolkata`).
- **Payment (`UNPAID` -> `PAID`)** (`pay()`): Booking's `driver` only, when `status == CONFIRMED` and `paymentStatus == UNPAID`. Does not change `status`.

---

## 4. Schema Creation & Migrations

- Hibernate is configured with `spring.jpa.hibernate.ddl-auto=validate` in [application-local.properties](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/resources/application-local.properties), [application-prod.properties](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/resources/application-prod.properties), and [application-test.properties](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/test/resources/application-test.properties). There is no Flyway or Liquibase.
- [docker-compose.yml](file:///Users/sakshamkatiyar/Documents/project/parking-system/docker-compose.yml) mounts `./db:/docker-entrypoint-initdb.d`, so on a fresh MySQL 8 container volume it runs [schema.sql](file:///Users/sakshamkatiyar/Documents/project/parking-system/db/schema.sql) and [seed.sql](file:///Users/sakshamkatiyar/Documents/project/parking-system/db/seed.sql).
- [001_add_parking_details.sql](file:///Users/sakshamkatiyar/Documents/project/parking-system/db/migrations/001_add_parking_details.sql) is a manual `ALTER TABLE listings ADD COLUMN parking_details VARCHAR(200);` script (already folded into [schema.sql](file:///Users/sakshamkatiyar/Documents/project/parking-system/db/schema.sql)).

---

## 5. Existing Tests & How to Run App and Tests

### Existing Tests (`backend/src/test/java/com/urbanpark/`)
All six test classes use `@SpringBootTest` + `@ActiveProfiles("test")` and require MySQL 8 running at `localhost:3306/urbanpark` ([application-test.properties](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/test/resources/application-test.properties)):
1. [BookingCancellationRefundTest.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/test/java/com/urbanpark/BookingCancellationRefundTest.java): 3 `MockMvc` tests verifying driver/owner cancellation of `PAID` bookings sets `paymentStatus = REFUNDED`, blocks `/pay` (`409`), excludes from owner earnings, and keeps `UNPAID` cancellations as `UNPAID`.
2. [BookingCompletionTest.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/test/java/com/urbanpark/BookingCompletionTest.java): 7 `MockMvc` tests verifying `complete()` succeeds for `CONFIRMED` + `PAID` at/after start (`200`), rejects `UNPAID`, before-start, `PENDING`, and `CANCELLED` (`409`), and rejects another owner or a `DRIVER` (`403`).
3. [BookingConcurrencyTest.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/test/java/com/urbanpark/BookingConcurrencyTest.java): `tenConcurrentBookingsForSameSlot_onlyOneSucceeds` — 10 threads invoke `BookingService.createBooking()` concurrently; expects 1 success and 9 `ConflictException`s.
4. [BookingExpiryTest.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/test/java/com/urbanpark/BookingExpiryTest.java): `expireStalePendingBookings_cancelsExpiredPendingAndLeavesConfirmedUntouched` — uses `AppTime` and 30-minute cutoff to verify `31` min old `PENDING` expires to `CANCELLED`, `29` min old `PENDING` stays `PENDING`, `CONFIRMED` stays untouched, and expired slot can be rebooked.
5. [SecurityIntegrationTest.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/test/java/com/urbanpark/SecurityIntegrationTest.java): 3 `MockMvc` tests for role and ownership checks.
6. [InactiveListingAvailabilityTest.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/test/java/com/urbanpark/InactiveListingAvailabilityTest.java): 5 `MockMvc` tests verifying owner `200` on `GET /api/listings/{id}/availability` for inactive listings, `404` for anonymous/driver/other owner, owner `POST`/`DELETE` availability on inactive listings, public `200` on active listings, and inactive listings remaining hidden from `GET /api/listings/{id}`, `GET /api/search`, and `POST /api/bookings`.

No frontend unit/E2E tests exist in [package.json](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/package.json).

### How to Run
From [README.md](file:///Users/sakshamkatiyar/Documents/project/parking-system/README.md):
- Start MySQL: `docker compose up -d`
- Run backend: `cd backend && ./mvnw spring-boot:run`
- Run frontend: `cd frontend && npm install && npm run dev`
- Run backend tests: `cd backend && ./mvnw test`
- Run frontend lint & build: `cd frontend && npm run lint && npm run build`

---

## 6. Mismatches & Notable Gaps Between Frontend and Backend

- **Unused backend endpoints**: `GET /api/bookings/{id}` ([BookingController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/BookingController.java) `getById()`) and `GET /api/health` ([HealthController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/HealthController.java) `health()`) are not called by the frontend.
- **Server-side status filter unused**: [OwnerController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/OwnerController.java) `getBookings()` accepts `@RequestParam(required = false) BookingStatus status`, whereas [OwnerBookings.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/pages/owner/OwnerBookings.jsx) fetches `/api/owner/bookings` without `status` and filters in memory.
- **User `phone` not stored in frontend auth state**: [AuthController.java](file:///Users/sakshamkatiyar/Documents/project/parking-system/backend/src/main/java/com/urbanpark/controller/AuthController.java) `me()` returns `phone` in `UserMeResponse`, but [AuthContext.jsx](file:///Users/sakshamkatiyar/Documents/project/parking-system/frontend/src/context/AuthContext.jsx) omits `phone` when setting `user`.

---

## 7. Build & Test Run Results (2026-12-23)

1. **`cd backend && ./mvnw test`** (against `urbanpark-mysql`):
   - Exit code `0`: `Tests run: 20, Failures: 0, Errors: 0, Skipped: 0` (`BookingCancellationRefundTest`: 3, `BookingCompletionTest`: 7, `BookingConcurrencyTest`: 1, `BookingExpiryTest`: 1, `SecurityIntegrationTest`: 3, `InactiveListingAvailabilityTest`: 5).
2. **`cd frontend && npm run lint && npm run build`**:
   - Exit code `0`: `oxlint` finished with `0 errors` and `7 warnings` (`react(set-state-in-effect)` in 6 files, `react(only-export-components)` in `AuthContext.jsx`); `vite build` succeeded.
