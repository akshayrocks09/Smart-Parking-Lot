package com.parking.models;

import com.parking.enums.SpotStatus;
import com.parking.enums.VehicleType;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public class ParkingFloor {

    private final String floorId;
    private final int floorNumber;
    private final String name;
    private final List<ParkingSpot> spots;

    public ParkingFloor(int floorNumber, String name) {
        this.floorId     = UUID.randomUUID().toString();
        this.floorNumber = floorNumber;
        this.name        = name;
        this.spots       = new ArrayList<>();
    }

    public void addSpot(ParkingSpot spot) {
        spots.add(spot);
    }

    public List<ParkingSpot> getAvailableSpots(VehicleType vehicleType) {
        return spots.stream()
                .filter(s -> s.getVehicleType() == vehicleType && s.isAvailable())
                .collect(Collectors.toList());
    }

    public List<ParkingSpot> getAllSpots() { return spots; }
    public String getFloorId()            { return floorId; }
    public int getFloorNumber()           { return floorNumber; }
    public String getName()               { return name; }

    public long getAvailableCount(VehicleType type) {
        return spots.stream()
                .filter(s -> s.getVehicleType() == type && s.isAvailable())
                .count();
    }
}
