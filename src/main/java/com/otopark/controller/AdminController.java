package com.otopark.controller;

import com.otopark.model.ParkingSlot;
import com.otopark.model.Tariff;
import com.otopark.model.Ticket;
import com.otopark.service.ParkingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final ParkingService parkingService;

    public AdminController(ParkingService parkingService) {
        this.parkingService = parkingService;
    }

    @GetMapping("/tickets")
    public List<Ticket> getAllTickets() {
        return parkingService.getAllTickets();
    }

    @PostMapping("/update-tariff")
    public Map<String, Object> updateTariff(@RequestParam Long id, @RequestParam double rate) {
        try {
            Tariff tariff = parkingService.updateTariff(id, rate);
            return Map.of("status", "success", "message", "Tarife güncellendi", "tariff", tariff);
        } catch (Exception e) {
            return Map.of("status", "error", "message", e.getMessage());
        }
    }

    @PostMapping("/add-slot")
    public Map<String, Object> addSlot(@RequestParam String slotId) {
        try {
            ParkingSlot slot = parkingService.addSlot(slotId);
            return Map.of("status", "success", "message", "Park yeri eklendi", "slot", slot);
        } catch (Exception e) {
            return Map.of("status", "error", "message", e.getMessage());
        }
    }

    @DeleteMapping("/delete-slot")
    public Map<String, Object> deleteSlot(@RequestParam String slotId) {
        try {
            parkingService.deleteSlot(slotId);
            return Map.of("status", "success", "message", "Park yeri silindi");
        } catch (Exception e) {
            return Map.of("status", "error", "message", e.getMessage());
        }
    }

    @PostMapping("/confirm-payment")
    public Map<String, Object> confirmPayment(@RequestParam Long ticketId) {
        try {
            parkingService.confirmPayment(ticketId);
            return Map.of("status", "success", "message", "Ödeme onaylandı. Araç çıkış yapabilir.");
        } catch (Exception e) {
            return Map.of("status", "error", "message", e.getMessage());
        }
    }

    @GetMapping("/pending-payments")
    public List<Ticket> getPendingPayments() {
        return parkingService.getAllTickets().stream()
                .filter(t -> "PAYMENT_PENDING".equals(t.getStatus()))
                .toList();
    }
}
