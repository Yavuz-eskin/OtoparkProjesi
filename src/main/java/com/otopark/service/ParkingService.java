package com.otopark.service;

import com.otopark.model.*;
import com.otopark.repository.*;
import org.springframework.stereotype.Service;
import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class ParkingService {

    private final ParkingSlotRepository slotRepository;
    private final TicketRepository ticketRepository;
    private final TariffRepository tariffRepository;

    public ParkingService(ParkingSlotRepository slotRepository, TicketRepository ticketRepository,
            TariffRepository tariffRepository) {
        this.slotRepository = slotRepository;
        this.ticketRepository = ticketRepository;
        this.tariffRepository = tariffRepository;
    }

    @PostConstruct
    public void init() {
        if (slotRepository.count() == 0) {
            for (int i = 1; i <= 12; i++) {
                slotRepository.save(new ParkingSlot("P-" + i));
            }
        }
        if (tariffRepository.count() == 0) {
            tariffRepository.save(new Tariff("Saatlik", 50.0));
            tariffRepository.save(new Tariff("Gunluk", 500.0));
            tariffRepository.save(new Tariff("Haftalik", 3000.0));
        }
    }

    public List<ParkingSlot> getSlots() {
        return slotRepository.findAll();
    }

    public List<Tariff> getTariffs() {
        return tariffRepository.findAll();
    }

    public Tariff updateTariff(Long id, double newRate) {
        Tariff tariff = tariffRepository.findById(id).orElseThrow(() -> new RuntimeException("Tarife bulunamadı"));
        tariff.setHourlyRate(newRate);
        return tariffRepository.save(tariff);
    }

    public Ticket parkCar(String plateNumber, String slotId) {
        // Check if plate is already parked
        boolean isAlreadyParked = ticketRepository.findAll().stream()
                .anyMatch(t -> t.getPlateNumber().equals(plateNumber) &&
                        (t.getStatus().equals("PARKED") || t.getStatus().equals("PAYMENT_PENDING")
                                || t.getStatus().equals("WAITING_EXIT")));

        if (isAlreadyParked) {
            throw new RuntimeException("Bu plaka (" + plateNumber + ") zaten içeride görünüyor!");
        }

        ParkingSlot slot = slotRepository.findById(slotId).orElseThrow(() -> new RuntimeException("Slot bulunamadı"));
        if (slot.isOccupied()) {
            throw new RuntimeException("Slot dolu");
        }

        slot.setOccupied(true);
        slotRepository.save(slot);

        String code = String.format("%06d", new Random().nextInt(999999));
        Ticket ticket = new Ticket(plateNumber, slotId, code);
        return ticketRepository.save(ticket);
    }

    public ParkingSlot addSlot(String slotId) {
        if (slotRepository.existsById(slotId)) {
            throw new RuntimeException("Bu isimde bir park yeri zaten var.");
        }
        return slotRepository.save(new ParkingSlot(slotId));
    }

    public void deleteSlot(String slotId) {
        ParkingSlot slot = slotRepository.findById(slotId)
                .orElseThrow(() -> new RuntimeException("Park yeri bulunamadı."));

        if (slot.isOccupied()) {
            throw new RuntimeException("Dolu olan bir park yerini silemezsiniz.");
        }

        slotRepository.deleteById(slotId);
    }

    public Ticket calculateFee(String securityCode) {
        Ticket ticket = ticketRepository.findBySecurityCode(securityCode)
                .orElseThrow(() -> new RuntimeException("Bilet bulunamadı"));

        if (!"PARKED".equals(ticket.getStatus())) {
            throw new RuntimeException("Araç zaten çıkış işleminde veya çıkmış.");
        }

        long totalHours = Duration.between(ticket.getEntryTime(), LocalDateTime.now()).toHours();
        if (totalHours == 0)
            totalHours = 1;

        double hourlyRate = getRate("Saatlik");
        double dailyRate = getRate("Gunluk");
        double weeklyRate = getRate("Haftalik");

        long weeks = totalHours / 168; // 1 week = 168 hours
        long remainingHours = totalHours % 168;
        long days = remainingHours / 24;
        remainingHours = remainingHours % 24;

        double totalFee = (weeks * weeklyRate) + (days * dailyRate) + (remainingHours * hourlyRate);

        ticket.setFee(totalFee);
        ticket.setStatus("PAYMENT_PENDING"); // Changed from WAITING_VALET
        return ticketRepository.save(ticket);
    }

    private double getRate(String name) {
        return tariffRepository.findAll().stream()
                .filter(t -> t.getName().equalsIgnoreCase(name))
                .findFirst()
                .map(Tariff::getHourlyRate)
                .orElse(50.0); // Default fallback
    }

    // Called by Admin to confirm payment
    public Ticket confirmPayment(Long ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new RuntimeException("Bilet bulunamadı"));

        if (!"PAYMENT_PENDING".equals(ticket.getStatus())) {
            throw new RuntimeException("Onaylanacak bir ödeme yok.");
        }

        // Free the slot immediately upon admin approval
        ParkingSlot slot = slotRepository.findById(ticket.getSlotId()).orElseThrow();
        slot.setOccupied(false);
        slotRepository.save(slot);

        // Directly complete the ticket
        ticket.setStatus("COMPLETED");
        ticket.setExitTime(LocalDateTime.now());
        return ticketRepository.save(ticket);
    }

    // Called by User to check if payment is confirmed so they can exit
    public boolean checkExitStatus(String securityCode) {
        Ticket ticket = ticketRepository.findBySecurityCode(securityCode)
                .orElseThrow(() -> new RuntimeException("Bilet bulunamadı"));
        // If completed, user can go
        return "COMPLETED".equals(ticket.getStatus());
    }

    public Ticket completeExit(String securityCode) {
        Ticket ticket = ticketRepository.findBySecurityCode(securityCode)
                .orElseThrow(() -> new RuntimeException("Bilet bulunamadı"));

        // If already completed by admin, just return it
        if ("COMPLETED".equals(ticket.getStatus())) {
            return ticket;
        }

        if (!"WAITING_EXIT".equals(ticket.getStatus())) {
            throw new RuntimeException("Ödeme henüz yönetici tarafından onaylanmadı.");
        }

        // Fallback for logic consistency, though confirmPayment handles this now
        ParkingSlot slot = slotRepository.findById(ticket.getSlotId()).get();
        slot.setOccupied(false);
        slotRepository.save(slot);

        ticket.setStatus("COMPLETED");
        ticket.setExitTime(LocalDateTime.now());
        return ticketRepository.save(ticket);
    }

    public List<Ticket> getAllTickets() {
        return ticketRepository.findAll();
    }
}
