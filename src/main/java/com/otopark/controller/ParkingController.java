package com.otopark.controller;

import com.otopark.model.ParkingSlot;
import com.otopark.model.Ticket;
import com.otopark.model.Tariff;
import com.otopark.service.ParkingService;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/parking")
public class ParkingController {

    private final ParkingService parkingService;

    public ParkingController(ParkingService parkingService) {
        this.parkingService = parkingService;
    }

    @GetMapping("/slots")
    public List<ParkingSlot> getSlots() {
        return parkingService.getSlots();
    }

    @GetMapping("/tariffs")
    public List<Tariff> getTariffs() {
        return parkingService.getTariffs();
    }

    @PostMapping("/park")
    public Map<String, Object> parkCar(@RequestParam String plate, @RequestParam String slotId) {
        try {
            Ticket ticket = parkingService.parkCar(plate, slotId);
            return Map.of("status", "success", "securityCode", ticket.getSecurityCode(), "slot", ticket.getSlotId());
        } catch (Exception e) {
            return Map.of("status", "error", "message", e.getMessage());
        }
    }

    @PostMapping("/request-pickup")
    public Map<String, Object> requestPickup(@RequestParam String code) {
        try {
            Ticket ticket = parkingService.calculateFee(code);
            long hours = Duration.between(ticket.getEntryTime(), LocalDateTime.now()).toHours();
            if (hours == 0)
                hours = 1;

            return Map.of("status", "success", "fee", ticket.getFee() + " TL", "duration", hours + " Saat");
        } catch (Exception e) {
            return Map.of("status", "error", "message", e.getMessage());
        }
    }

    @PostMapping("/complete-exit")
    public Map<String, Object> completeExit(@RequestParam String code) {
        try {
            parkingService.completeExit(code);
            return Map.of("status", "success", "message", "Araç teslim edildi.");
        } catch (Exception e) {
            return Map.of("status", "error", "message", e.getMessage());
        }
    }
}
