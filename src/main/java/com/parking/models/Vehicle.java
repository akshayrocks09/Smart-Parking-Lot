package com.parking.models;

import com.parking.enums.VehicleType;

import java.time.LocalDateTime;
import java.util.UUID;

public class Vehicle {

    private final String vehicleId;
    private final String licensePlate;
    private final VehicleType vehicleType;
    private final LocalDateTime firstSeenAt;

    public Vehicle(String licensePlate, VehicleType vehicleType) {
        this.vehicleId = UUID.randomUUID().toString();
        this.licensePlate = licensePlate;
        this.vehicleType = vehicleType;
        this.firstSeenAt = LocalDateTime.now();
    }

    public String getVehicleId()       { return vehicleId; }
    public String getLicensePlate()    { return licensePlate; }
    public VehicleType getVehicleType(){ return vehicleType; }
    public LocalDateTime getFirstSeenAt() { return firstSeenAt; }

    @Override
    public String toString() {
        return "Vehicle{licensePlate='" + licensePlate + "', type=" + vehicleType + "}";
    }
}
