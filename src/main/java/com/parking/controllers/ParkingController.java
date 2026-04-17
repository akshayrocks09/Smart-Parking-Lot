package com.parking.controllers;

import com.parking.enums.VehicleType;
import com.parking.models.ParkingTicket;
import com.parking.services.ParkingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * REST API for the Smart Parking Lot system.
 *
 * Endpoints:
 *   POST /api/park/entry       - vehicle check-in
 *   POST /api/park/exit        - vehicle check-out + fee calculation
 *   GET  /api/spots/availability - real-time spot counts per vehicle type
 */
@RestController
@RequestMapping("/api")
public class ParkingController {

    private final ParkingService parkingService;

    public ParkingController(ParkingService parkingService) {
        this.parkingService = parkingService;
    }

    /**
     * Check-in a vehicle.
     *
     * Request body:
     * {
     *   "licensePlate": "MP09AB1234",
     *   "vehicleType": "CAR"        // MOTORCYCLE | CAR | BUS
     * }
     */
    @PostMapping("/park/entry")
    public ResponseEntity<?> entry(@RequestBody Map<String, String> body) {
        try {
            String licensePlate = body.get("licensePlate");
            VehicleType type    = VehicleType.valueOf(body.get("vehicleType").toUpperCase());

            ParkingTicket ticket = parkingService.checkIn(licensePlate, type);

            return ResponseEntity.ok(Map.of(
                "ticketId",     ticket.getTicketId(),
                "licensePlate", ticket.getLicensePlate(),
                "spotId",       ticket.getSpotId(),
                "entryTime",    ticket.getEntryTime().toString(),
                "status",       ticket.getStatus().name()
            ));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", "Invalid vehicleType. Use MOTORCYCLE, CAR or BUS."));
        }
    }

    /**
     * Check-out a vehicle and get the fee.
     *
     * Request body:
     * {
     *   "licensePlate": "MP09AB1234"
     * }
     */
    @PostMapping("/park/exit")
    public ResponseEntity<?> exit(@RequestBody Map<String, String> body) {
        try {
            String licensePlate = body.get("licensePlate");
            ParkingTicket ticket = parkingService.checkOut(licensePlate);

            return ResponseEntity.ok(Map.of(
                "ticketId",     ticket.getTicketId(),
                "licensePlate", ticket.getLicensePlate(),
                "entryTime",    ticket.getEntryTime().toString(),
                "exitTime",     ticket.getExitTime().toString(),
                "feeAmount",    ticket.getFeeAmount(),
                "status",       ticket.getStatus().name()
            ));
        } catch (IllegalStateException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * Get real-time availability counts per vehicle type.
     *
     * Response:
     * {
     *   "MOTORCYCLE": 12,
     *   "CAR": 5,
     *   "BUS": 2
     * }
     */
    @GetMapping("/spots/availability")
    public ResponseEntity<Map<String, Long>> availability() {
        return ResponseEntity.ok(parkingService.getAvailability());
    }
}
