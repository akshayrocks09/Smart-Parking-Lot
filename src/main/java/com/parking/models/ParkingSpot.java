package com.parking.models;

import com.parking.enums.SpotStatus;
import com.parking.enums.VehicleType;

import java.util.UUID;

public class ParkingSpot {

    private final String spotId;
    private final String floorId;
    private final String spotCode;       // e.g. "F1-R2-C3"
    private final VehicleType vehicleType;
    private final int floorNumber;
    private final int rowNumber;
    private final int colNumber;
    private SpotStatus status;

    public ParkingSpot(String floorId, int floorNumber, VehicleType vehicleType,
                       int rowNumber, int colNumber) {
        this.spotId      = UUID.randomUUID().toString();
        this.floorId     = floorId;
        this.floorNumber = floorNumber;
        this.vehicleType = vehicleType;
        this.rowNumber   = rowNumber;
        this.colNumber   = colNumber;
        this.spotCode    = "F" + floorNumber + "-R" + rowNumber + "-C" + colNumber;
        this.status      = SpotStatus.AVAILABLE;
    }

    // Allocation score: lower = closer to entrance
    public int getAllocationScore() {
        return (floorNumber * 1000) + (rowNumber * 100) + colNumber;
    }

    public boolean isAvailable() {
        return status == SpotStatus.AVAILABLE;
    }

    public synchronized void occupy() {
        if (status != SpotStatus.AVAILABLE) {
            throw new IllegalStateException("Spot " + spotCode + " is not available.");
        }
        this.status = SpotStatus.OCCUPIED;
    }

    public synchronized void free() {
        this.status = SpotStatus.AVAILABLE;
    }

    public String getSpotId()          { return spotId; }
    public String getFloorId()         { return floorId; }
    public String getSpotCode()        { return spotCode; }
    public VehicleType getVehicleType(){ return vehicleType; }
    public int getFloorNumber()        { return floorNumber; }
    public int getRowNumber()          { return rowNumber; }
    public int getColNumber()          { return colNumber; }
    public SpotStatus getStatus()      { return status; }

    @Override
    public String toString() {
        return "ParkingSpot{code='" + spotCode + "', type=" + vehicleType + ", status=" + status + "}";
    }
}
