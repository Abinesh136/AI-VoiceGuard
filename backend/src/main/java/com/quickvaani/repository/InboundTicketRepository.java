package com.quickvaani.repository;

import com.quickvaani.model.InboundTicket;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InboundTicketRepository extends JpaRepository<InboundTicket, Long> {
    List<InboundTicket> findAllByOrderByCreatedAtDesc();
}
