# Smart Parking Lot — Low-Level Design

A Spring Boot backend implementing the low-level design of a smart parking lot system supporting multi-floor parking, automatic spot allocation, real-time availability tracking, and fee calculation.

---

## Problem Statement

Design a backend system for an urban parking lot with multiple floors and numerous spots. The system must:
- Automatically assign spots based on vehicle size (Motorcycle / Car / Bus)
- Record entry and exit times
- Calculate fees based on duration and vehicle type
- Handle multiple simultaneous entries and exits safely

---

## Architecture

```
Client / Kiosk
      │
      ▼
ParkingController        ← REST API layer
      │
      ▼
ParkingService           ← Orchestrates check-in / check-out
   ├── SpotAllocatorService  ← Nearest-available algorithm + concurrency lock
   └── FeeCalculatorService  ← Duration × rate by vehicle type
      │
      ▼
ParkingLotRepository     ← In-memory store (simulates PostgreSQL + Redis)
```

---

## Project Structure

```
src/main/java/com/parking/
├── enums/
│   ├── VehicleType.java        MOTORCYCLE | CAR | BUS
│   ├── SpotStatus.java         AVAILABLE | OCCUPIED | RESERVED
│   └── TicketStatus.java       ACTIVE | COMPLETED | CANCELLED
├── models/
│   ├── Vehicle.java
│   ├── ParkingSpot.java        includes allocation score calculation
│   ├── ParkingFloor.java
│   └── ParkingTicket.java
├── repository/
│   └── ParkingLotRepository.java   ConcurrentHashMap-backed in-memory store
├── services/
│   ├── SpotAllocatorService.java   allocation algorithm + ReentrantLock
│   ├── FeeCalculatorService.java   fee formula
│   └── ParkingService.java         check-in / check-out orchestration
├── controllers/
│   └── ParkingController.java      REST endpoints
└── ParkingLotApplication.java      entry point + lot initializer
```

---

## Data Model

See [`docs/schema.sql`](docs/schema.sql) for the full PostgreSQL schema.

Key tables: `parking_floor`, `parking_spot`, `vehicle`, `parking_ticket`, `rate_config`

---

## Spot Allocation Algorithm

Each spot has an **allocation score**:

```
score = (floorNumber × 1000) + (rowNumber × 100) + colNumber
```

Lower score = closer to the entrance (ground floor, front row). On entry, `SpotAllocatorService` finds all `AVAILABLE` spots for the given `VehicleType`, picks the one with the minimum score, and marks it `OCCUPIED` — all under a `ReentrantLock` scoped per vehicle type to prevent race conditions.

In a distributed deployment, this lock would be replaced by a **Redis SETNX** distributed lock before falling back to the DB-level `SELECT FOR UPDATE`.

---

## Fee Calculation

```
billableHours = max(1, ceil(durationSeconds / 3600))
fee = baseRate + (billableHours - 1) × hourlyRate
```

| Vehicle Type | Base Rate | Hourly Rate |
|---|---|---|
| MOTORCYCLE | ₹20 | ₹10 |
| CAR | ₹40 | ₹20 |
| BUS | ₹100 | ₹50 |

Fractional hours are always rounded up. Rates are stored in a `rate_config` table (not hardcoded) so pricing can change without a redeployment.

---

## Concurrency Handling

| Scenario | Mechanism |
|---|---|
| Two vehicles of the same type entering simultaneously | `ReentrantLock` per `VehicleType` in `SpotAllocatorService` |
| Distributed multi-instance deployment | Redis `SETNX` lock (described in design; not implemented here as no Redis is used) |
| Spot state integrity | `synchronized` methods on `ParkingSpot.occupy()` and `ParkingSpot.free()` |
| Thread-safe ticket store | `ConcurrentHashMap` in repository |

---

## Running the Project

**Prerequisites:** Java 17+, Maven 3.8+

```bash
# Clone the repo
git clone https://github.com/your-username/smart-parking-lot.git
cd smart-parking-lot

# Build and run
mvn spring-boot:run
```

The app starts at `http://localhost:8080` and initializes a 3-floor lot with 30 motorcycle, 24 car, and 6 bus spots.

---

## API Reference

### Check In
```
POST /api/park/entry
Content-Type: application/json

{
  "licensePlate": "MP09AB1234",
  "vehicleType": "CAR"
}
```

**Response:**
```json
{
  "ticketId": "uuid",
  "licensePlate": "MP09AB1234",
  "spotId": "uuid",
  "entryTime": "2024-01-15T10:30:00",
  "status": "ACTIVE"
}
```

---

### Check Out
```
POST /api/park/exit
Content-Type: application/json

{
  "licensePlate": "MP09AB1234"
}
```

**Response:**
```json
{
  "ticketId": "uuid",
  "licensePlate": "MP09AB1234",
  "entryTime": "2024-01-15T10:30:00",
  "exitTime": "2024-01-15T12:45:00",
  "feeAmount": 80.0,
  "status": "COMPLETED"
}
```

---

### Real-Time Availability
```
GET /api/spots/availability
```

**Response:**
```json
{
  "MOTORCYCLE": 28,
  "CAR": 22,
  "BUS": 5
}
```

---

## Design Decisions

- **In-memory repository** — No database setup required to run and evaluate the design. The repository interface is structured so it can be swapped for a JPA implementation backed by PostgreSQL with zero changes to the service layer.
- **ReentrantLock per VehicleType** — Finer granularity than a single global lock; motorcycles and cars don't block each other.
- **Allocation score** — Simple arithmetic avoids a full table scan on every entry; in production this maps directly to a Redis sorted set keyed by vehicle type.
- **Rate config as data** — `FeeCalculatorService` reads from a map that mirrors the `rate_config` DB table, making fee changes an ops task not a code change.
