package com.otopark.repository;

import com.otopark.model.Ticket;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface TicketRepository extends JpaRepository<Ticket, Long> {
    Optional<Ticket> findBySecurityCode(String securityCode);

    List<Ticket> findByStatus(String status);
}
