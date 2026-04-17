package com.parking.services;

import com.parking.enums.VehicleType;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.EnumMap;
import java.util.Map;

/**
 * Calculates parking fees based on vehicle type and duration of stay.
 *
 * Fee formula:
 *   fee = baseRate + max(0, ceilHours - 1) * hourlyRate
 *
 * Where ceilHours = ceiling(durationInSeconds / 3600)
 * Fractional hours are always rounded up (e.g. 1h 5m = 2 billable hours).
 *
 * Rate table (in-memory; would come from a rate_config DB table in production):
 *   MOTORCYCLE : base ₹20,  hourly ₹10
 *   CAR        : base ₹40,  hourly ₹20
 *   BUS        : base ₹100, hourly ₹50
 */
@Service
public class FeeCalculatorService {

    private record RateCard(double baseRate, double hourlyRate) {}

    private final Map<VehicleType, RateCard> rateConfig = new EnumMap<>(VehicleType.class);

    public FeeCalculatorService() {
        rateConfig.put(VehicleType.MOTORCYCLE, new RateCard(20.0,  10.0));
        rateConfig.put(VehicleType.CAR,        new RateCard(40.0,  20.0));
        rateConfig.put(VehicleType.BUS,        new RateCard(100.0, 50.0));
    }

    /**
     * Calculates fee for a parking session.
     *
     * @param vehicleType  type of the vehicle
     * @param entryTime    when the vehicle entered
     * @param exitTime     when the vehicle is exiting
     * @return             total fee in rupees
     */
    public double calculate(VehicleType vehicleType, LocalDateTime entryTime, LocalDateTime exitTime) {
        RateCard rate = rateConfig.get(vehicleType);
        long seconds  = Duration.between(entryTime, exitTime).getSeconds();

        // Minimum 1 hour billing; ceiling on fractional hours
        long billableHours = Math.max(1, (long) Math.ceil(seconds / 3600.0));

        return rate.baseRate() + (billableHours - 1) * rate.hourlyRate();
    }

    public Map<VehicleType, RateCard> getRateConfig() {
        return rateConfig;
    }
}
