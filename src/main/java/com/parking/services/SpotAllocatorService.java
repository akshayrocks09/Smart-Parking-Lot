package com.parking.services;

import com.parking.enums.VehicleType;
import com.parking.models.ParkingFloor;
import com.parking.models.ParkingSpot;
import com.parking.repository.ParkingLotRepository;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Allocates the nearest available parking spot for a given vehicle type.
 *
 * Algorithm:
 *   1. Collect all AVAILABLE spots matching the vehicle type across all floors.
 *   2. Score each spot: score = (floorNumber * 1000) + (row * 100) + col
 *      Lower score = closer to entrance (ground floor, front row).
 *   3. Pick the spot with the minimum score.
 *   4. Mark it OCCUPIED atomically under a per-vehicleType ReentrantLock
 *      to prevent two simultaneous entries grabbing the same spot.
 *
 * In a distributed environment, step 4 would be guarded by a Redis SETNX
 * distributed lock before falling back to this in-process lock.
 */
@Service
public class SpotAllocatorService {

    private final ParkingLotRepository repository;

    // One lock per vehicle type — prevents double allocation under concurrency
    private final ConcurrentHashMap<VehicleType, ReentrantLock> locks = new ConcurrentHashMap<>();

    public SpotAllocatorService(ParkingLotRepository repository) {
        this.repository = repository;
        for (VehicleType type : VehicleType.values()) {
            locks.put(type, new ReentrantLock());
        }
    }

    /**
     * Finds and occupies the best available spot for the given vehicle type.
     * Returns an empty Optional if the lot is full for that type.
     */
    public Optional<ParkingSpot> allocate(VehicleType vehicleType) {
        ReentrantLock lock = locks.get(vehicleType);
        lock.lock();
        try {
            Optional<ParkingSpot> best = repository.getAllFloors().stream()
                    .flatMap(floor -> floor.getAvailableSpots(vehicleType).stream())
                    .min(Comparator.comparingInt(ParkingSpot::getAllocationScore));

            best.ifPresent(ParkingSpot::occupy);
            return best;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Releases a spot back to AVAILABLE.
     */
    public void release(String spotId) {
        repository.findSpotById(spotId).ifPresent(ParkingSpot::free);
    }
}
