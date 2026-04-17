package com.parking.repository;

import com.parking.enums.VehicleType;
import com.parking.models.ParkingFloor;
import com.parking.models.ParkingSpot;
import com.parking.models.ParkingTicket;
import com.parking.models.Vehicle;
import org.springframework.stereotype.Repository;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory store simulating a database.
 * In production this would be backed by PostgreSQL via JPA/Hibernate.
 */
@Repository
public class ParkingLotRepository {

    // Floor store
    private final List<ParkingFloor> floors = new ArrayList<>();

    // Active ticket lookup: licensePlate -> ticket
    private final Map<String, ParkingTicket> activeTickets = new ConcurrentHashMap<>();

    // All tickets ever issued
    private final Map<String, ParkingTicket> allTickets = new ConcurrentHashMap<>();

    // Vehicle registry: licensePlate -> vehicle
    private final Map<String, Vehicle> vehicles = new ConcurrentHashMap<>();

    // Spot lookup: spotId -> spot
    private final Map<String, ParkingSpot> spotsById = new ConcurrentHashMap<>();

    public void addFloor(ParkingFloor floor) {
        floors.add(floor);
        floor.getAllSpots().forEach(s -> spotsById.put(s.getSpotId(), s));
    }

    public List<ParkingFloor> getAllFloors() {
        return Collections.unmodifiableList(floors);
    }

    public Optional<ParkingSpot> findSpotById(String spotId) {
        return Optional.ofNullable(spotsById.get(spotId));
    }

    public void saveTicket(ParkingTicket ticket) {
        allTickets.put(ticket.getTicketId(), ticket);
        activeTickets.put(ticket.getLicensePlate(), ticket);
    }

    public Optional<ParkingTicket> findActiveTicket(String licensePlate) {
        return Optional.ofNullable(activeTickets.get(licensePlate));
    }

    public void closeTicket(String licensePlate) {
        activeTickets.remove(licensePlate);
    }

    public void saveVehicle(Vehicle vehicle) {
        vehicles.putIfAbsent(vehicle.getLicensePlate(), vehicle);
    }

    public Optional<Vehicle> findVehicle(String licensePlate) {
        return Optional.ofNullable(vehicles.get(licensePlate));
    }

    public Map<String, Long> getAvailabilitySnapshot() {
        Map<String, Long> snapshot = new LinkedHashMap<>();
        for (VehicleType type : VehicleType.values()) {
            long count = floors.stream()
                    .flatMap(f -> f.getAllSpots().stream())
                    .filter(s -> s.getVehicleType() == type && s.isAvailable())
                    .count();
            snapshot.put(type.name(), count);
        }
        return snapshot;
    }
}
