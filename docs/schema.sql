-- Smart Parking Lot — PostgreSQL Schema
-- (In production, the in-memory repository would be replaced by JPA entities backed by these tables)

CREATE TYPE vehicle_type  AS ENUM ('MOTORCYCLE', 'CAR', 'BUS');
CREATE TYPE spot_status   AS ENUM ('AVAILABLE', 'OCCUPIED', 'RESERVED');
CREATE TYPE ticket_status AS ENUM ('ACTIVE', 'COMPLETED', 'CANCELLED');

-- Floors
CREATE TABLE parking_floor (
    floor_id      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    floor_number  INT  NOT NULL UNIQUE,
    name          VARCHAR(100) NOT NULL
);

-- Spots
CREATE TABLE parking_spot (
    spot_id      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    floor_id     UUID NOT NULL REFERENCES parking_floor(floor_id),
    spot_code    VARCHAR(20) NOT NULL UNIQUE,   -- e.g. F1-R2-C3
    vehicle_type vehicle_type NOT NULL,
    status       spot_status  NOT NULL DEFAULT 'AVAILABLE',
    row_number   INT NOT NULL,
    col_number   INT NOT NULL
);

CREATE INDEX idx_spot_type_status ON parking_spot(vehicle_type, status);

-- Vehicles
CREATE TABLE vehicle (
    vehicle_id    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    license_plate VARCHAR(20)  NOT NULL UNIQUE,
    vehicle_type  vehicle_type NOT NULL,
    first_seen_at TIMESTAMP    NOT NULL DEFAULT now()
);

-- Tickets (one per parking session)
CREATE TABLE parking_ticket (
    ticket_id     UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    spot_id       UUID          NOT NULL REFERENCES parking_spot(spot_id),
    vehicle_id    UUID          NOT NULL REFERENCES vehicle(vehicle_id),
    license_plate VARCHAR(20)   NOT NULL,
    entry_time    TIMESTAMP     NOT NULL DEFAULT now(),
    exit_time     TIMESTAMP,
    fee_amount    NUMERIC(10,2) DEFAULT 0,
    status        ticket_status NOT NULL DEFAULT 'ACTIVE'
);

CREATE INDEX idx_ticket_plate_active ON parking_ticket(license_plate, status)
    WHERE status = 'ACTIVE';

-- Fee rate configuration (avoids hardcoding rates in application code)
CREATE TABLE rate_config (
    vehicle_type  vehicle_type   NOT NULL PRIMARY KEY,
    base_rate     NUMERIC(10,2)  NOT NULL,
    hourly_rate   NUMERIC(10,2)  NOT NULL
);

INSERT INTO rate_config VALUES
    ('MOTORCYCLE', 20.00,  10.00),
    ('CAR',        40.00,  20.00),
    ('BUS',       100.00,  50.00);
