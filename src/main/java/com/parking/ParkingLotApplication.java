package com.parking;

import com.parking.enums.VehicleType;
import com.parking.models.ParkingFloor;
import com.parking.models.ParkingSpot;
import com.parking.repository.ParkingLotRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

/**
 * Entry point for the Smart Parking Lot application.
 *
 * On startup, initializes an in-memory parking lot with:
 *   - 3 floors
 *   - Each floor has spots for MOTORCYCLE, CAR, and BUS
 *
 * In production, this data would be loaded from PostgreSQL.
 *
 * Once running, hit the REST API:
 *   POST http://localhost:8080/api/park/entry
 *   POST http://localhost:8080/api/park/exit
 *   GET  http://localhost:8080/api/spots/availability
 */
@SpringBootApplication
public class ParkingLotApplication {

    public static void main(String[] args) {
        SpringApplication.run(ParkingLotApplication.class, args);
    }

    @Bean
    CommandLineRunner initLot(ParkingLotRepository repository) {
        return args -> {
            // 3 floors, each with:
            //   10 motorcycle spots (rows 1-2, cols 1-5)
            //    8 car spots        (rows 3-4, cols 1-4)
            //    2 bus spots        (row  5,   cols 1-2)
            for (int f = 1; f <= 3; f++) {
                ParkingFloor floor = new ParkingFloor(f, "Floor " + f);

                // Motorcycle spots
                for (int r = 1; r <= 2; r++)
                    for (int c = 1; c <= 5; c++)
                        floor.addSpot(new ParkingSpot(floor.getFloorId(), f, VehicleType.MOTORCYCLE, r, c));

                // Car spots
                for (int r = 3; r <= 4; r++)
                    for (int c = 1; c <= 4; c++)
                        floor.addSpot(new ParkingSpot(floor.getFloorId(), f, VehicleType.CAR, r, c));

                // Bus spots
                for (int c = 1; c <= 2; c++)
                    floor.addSpot(new ParkingSpot(floor.getFloorId(), f, VehicleType.BUS, 5, c));

                repository.addFloor(floor);
            }

            System.out.println("==============================================");
            System.out.println("  Smart Parking Lot — system initialized");
            System.out.println("  3 floors | 30 motorcycle | 24 car | 6 bus");
            System.out.println("  API running at http://localhost:8080/api");
            System.out.println("==============================================");
        };
    }
}
