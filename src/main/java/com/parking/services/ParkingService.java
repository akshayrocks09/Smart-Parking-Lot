package com.parking.services;

import com.parking.enums.VehicleType;
import com.parking.models.ParkingSpot;
import com.parking.models.ParkingTicket;
import com.parking.models.Vehicle;
import com.parking.repository.ParkingLotRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

/**
 * Orchestrates the full check-in and check-out lifecycle.
 *
 * Check-in flow:
 *   1. Register vehicle (if new).
 *   2. Ensure vehicle is not already parked.
 *   3. Ask SpotAllocatorService for nearest available spot.
 *   4. Create and persist a ParkingTicket.
 *
 * Check-out flow:
 *   1. Look up the active ticket by license plate.
 *   2. Calculate fee via FeeCalculatorService.
 *   3. Complete the ticket, release the spot.
 */
@Service
public class ParkingService {

    private final ParkingLotRepository  repository;
    private final SpotAllocatorService  allocator;
    private final FeeCalculatorService  feeCalculator;

    public ParkingService(ParkingLotRepository repository,
                          SpotAllocatorService allocator,
                          FeeCalculatorService feeCalculator) {
        this.repository    = repository;
        this.allocator     = allocator;
        this.feeCalculator = feeCalculator;
    }

    /**
     * Handles vehicle entry.
     * @return the issued ParkingTicket
     * @throws IllegalStateException if already parked or lot is full
     */
    public ParkingTicket checkIn(String licensePlate, VehicleType vehicleType) {
        // Prevent duplicate check-in
        if (repository.findActiveTicket(licensePlate).isPresent()) {
            throw new IllegalStateException(
                "Vehicle " + licensePlate + " is already checked in.");
        }

        // Register vehicle if first visit
        Vehicle vehicle = repository.findVehicle(licensePlate)
                .orElseGet(() -> {
                    Vehicle v = new Vehicle(licensePlate, vehicleType);
                    repository.saveVehicle(v);
                    return v;
                });

        // Allocate nearest spot (thread-safe)
        ParkingSpot spot = allocator.allocate(vehicleType)
                .orElseThrow(() -> new IllegalStateException(
                    "Parking lot is full for vehicle type: " + vehicleType));

        // Issue ticket
        ParkingTicket ticket = new ParkingTicket(
                spot.getSpotId(), vehicle.getVehicleId(), licensePlate);
        repository.saveTicket(ticket);

        System.out.printf("[CHECK-IN]  %s → spot %s%n",
                licensePlate, spot.getSpotCode());

        return ticket;
    }

    /**
     * Handles vehicle exit.
     * @return the completed ParkingTicket with fee
     * @throws IllegalStateException if no active ticket found
     */
    public ParkingTicket checkOut(String licensePlate) {
        ParkingTicket ticket = repository.findActiveTicket(licensePlate)
                .orElseThrow(() -> new IllegalStateException(
                    "No active ticket found for: " + licensePlate));

        // Look up spot to get vehicle type for fee calc
        ParkingSpot spot = repository.findSpotById(ticket.getSpotId())
                .orElseThrow(() -> new IllegalStateException("Spot not found."));

        Vehicle vehicle = repository.findVehicle(licensePlate)
                .orElseThrow(() -> new IllegalStateException("Vehicle not found."));

        // Calculate fee
        double fee = feeCalculator.calculate(
                vehicle.getVehicleType(),
                ticket.getEntryTime(),
                LocalDateTime.now());

        // Complete ticket and free spot
        ticket.complete(fee);
        repository.closeTicket(licensePlate);
        allocator.release(spot.getSpotId());

        System.out.printf("[CHECK-OUT] %s → fee ₹%.2f, spot %s released%n",
                licensePlate, fee, spot.getSpotCode());

        return ticket;
    }

    /**
     * Returns real-time count of available spots per vehicle type.
     */
    public Map<String, Long> getAvailability() {
        return repository.getAvailabilitySnapshot();
    }
}
