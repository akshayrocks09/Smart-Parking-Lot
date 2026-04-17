package com.parking.models;

import com.parking.enums.TicketStatus;

import java.time.LocalDateTime;
import java.util.UUID;

public class ParkingTicket {

    private final String ticketId;
    private final String spotId;
    private final String vehicleId;
    private final String licensePlate;
    private final LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private double feeAmount;
    private TicketStatus status;

    public ParkingTicket(String spotId, String vehicleId, String licensePlate) {
        this.ticketId     = UUID.randomUUID().toString();
        this.spotId       = spotId;
        this.vehicleId    = vehicleId;
        this.licensePlate = licensePlate;
        this.entryTime    = LocalDateTime.now();
        this.status       = TicketStatus.ACTIVE;
        this.feeAmount    = 0.0;
    }

    public void complete(double fee) {
        this.exitTime  = LocalDateTime.now();
        this.feeAmount = fee;
        this.status    = TicketStatus.COMPLETED;
    }

    public void cancel() {
        this.exitTime = LocalDateTime.now();
        this.status   = TicketStatus.CANCELLED;
    }

    public String getTicketId()        { return ticketId; }
    public String getSpotId()          { return spotId; }
    public String getVehicleId()       { return vehicleId; }
    public String getLicensePlate()    { return licensePlate; }
    public LocalDateTime getEntryTime(){ return entryTime; }
    public LocalDateTime getExitTime() { return exitTime; }
    public double getFeeAmount()       { return feeAmount; }
    public TicketStatus getStatus()    { return status; }

    @Override
    public String toString() {
        return "ParkingTicket{ticketId='" + ticketId +
               "', plate='" + licensePlate +
               "', entry=" + entryTime +
               ", fee=" + feeAmount +
               ", status=" + status + "}";
    }
}
