package com.resolveiq.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.resolveiq.dto.TicketHistoryResponse;
import com.resolveiq.entity.Ticket;
import com.resolveiq.entity.TicketHistory;
import com.resolveiq.entity.User;
import com.resolveiq.repository.TicketHistoryRepository;

@Service
public class TicketHistoryService {

    private final TicketHistoryRepository historyRepository;
    private final TicketAccessService ticketAccessService;

    public TicketHistoryService(
            TicketHistoryRepository historyRepository,
            TicketAccessService ticketAccessService) {

        this.historyRepository = historyRepository;
        this.ticketAccessService = ticketAccessService;
    }

    @Transactional
    public void recordHistory(
            Ticket ticket,
            User performedBy,
            String action,
            String oldValue,
            String newValue,
            String details) {

        TicketHistory history = new TicketHistory();

        history.setTicket(ticket);
        history.setPerformedBy(performedBy);
        history.setAction(action);
        history.setOldValue(oldValue);
        history.setNewValue(newValue);
        history.setDetails(details);

        historyRepository.save(history);
    }

    @Transactional(readOnly = true)
    public List<TicketHistoryResponse> getTicketHistory(Long ticketId, User actor) {
        ticketAccessService.requireViewAccess(ticketId, actor);

        return historyRepository
                .findByTicketIdOrderByCreatedAtDesc(ticketId)
                .stream()
                .map(history -> new TicketHistoryResponse(
                        history.getId(),
                        history.getTicket().getId(),
                        history.getPerformedBy().getId(),
                        history.getPerformedBy().getFullName(),
                        history.getAction(),
                        history.getOldValue(),
                        history.getNewValue(),
                        history.getDetails(),
                        history.getCreatedAt()
                ))
                .toList();
    }
}
