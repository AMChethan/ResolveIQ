package com.resolveiq.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.resolveiq.entity.TicketHistory;

public interface TicketHistoryRepository
        extends JpaRepository<TicketHistory, Long> {

    List<TicketHistory> findByTicketIdOrderByCreatedAtDesc(Long ticketId);

    void deleteByTicketId(Long ticketId);
}
