package com.resolveiq.service;

import java.time.LocalDateTime;
import java.util.*;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

import com.resolveiq.dto.TicketResponse;
import com.resolveiq.entity.Ticket;
import com.resolveiq.entity.TicketAssignment;
import com.resolveiq.entity.User;
import com.resolveiq.enums.TicketPriority;
import com.resolveiq.enums.TicketStatus;
import com.resolveiq.exception.ResourceNotFoundException;
import com.resolveiq.exception.TicketNotFoundException;
import com.resolveiq.repository.AiAnalysisRepository;
import com.resolveiq.repository.TicketAssignmentRepository;
import com.resolveiq.repository.TicketCommentRepository;
import com.resolveiq.repository.TicketHistoryRepository;
import com.resolveiq.repository.TicketRepository;
import com.resolveiq.repository.UserRepository;

@Service
public class TicketService {

    private static final Logger log = LoggerFactory.getLogger(TicketService.class);

    private final TicketRepository ticketRepository;
    private final TicketAssignmentRepository assignmentRepository;
    private final TicketCommentRepository commentRepository;
    private final TicketHistoryRepository historyRepository;
    private final AiAnalysisRepository aiAnalysisRepository;
    private final UserRepository userRepository;
    private final TicketHistoryService historyService;
    private final TicketAccessService ticketAccessService;
    private final AiTicketAnalysisService aiTicketAnalysisService;
    private final AiTicketAnalysisAsyncService aiTicketAnalysisAsyncService;
    private final SystemSettingService systemSettingService;

    public TicketService(
            TicketRepository ticketRepository,
            TicketAssignmentRepository assignmentRepository,
            TicketCommentRepository commentRepository,
            TicketHistoryRepository historyRepository,
            AiAnalysisRepository aiAnalysisRepository,
            UserRepository userRepository,
            TicketHistoryService historyService,
            TicketAccessService ticketAccessService,
            AiTicketAnalysisService aiTicketAnalysisService,
            AiTicketAnalysisAsyncService aiTicketAnalysisAsyncService,
            SystemSettingService systemSettingService) {

        this.ticketRepository = ticketRepository;
        this.assignmentRepository = assignmentRepository;
        this.commentRepository = commentRepository;
        this.historyRepository = historyRepository;
        this.aiAnalysisRepository = aiAnalysisRepository;
        this.userRepository = userRepository;
        this.historyService = historyService;
        this.ticketAccessService = ticketAccessService;
        this.aiTicketAnalysisService = aiTicketAnalysisService;
        this.aiTicketAnalysisAsyncService = aiTicketAnalysisAsyncService;
        this.systemSettingService = systemSettingService;
    }

    public TicketResponse convertToResponse(Ticket ticket) {
        TicketAssignment latest = ticketAccessService.getLatestAssignment(ticket.getId());
        return convertToResponse(ticket, latest);
    }

    public TicketResponse convertToResponse(Ticket ticket, TicketAssignment latest) {
        User creator = ticket.getCreatedBy();
        return new TicketResponse(
                ticket.getId(),
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getPriority(),
                ticket.getCategory(),
                ticket.getResolutionNotes(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                ticket.getResolvedAt(),
                creator != null ? creator.getId() : null,
                creator != null ? creator.getFullName() : null,
                creator != null ? creator.getEmail() : null,
                latest != null ? latest.getAssignedTo().getId() : null,
                latest != null ? latest.getAssignedTo().getFullName() : null,
                latest != null ? latest.getTeam().getId() : null,
                latest != null ? latest.getTeam().getName() : null
        );
    }

    public List<TicketResponse> convertList(List<Ticket> tickets) {
        if (tickets.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, TicketAssignment> latestByTicket = loadLatestAssignments(
                tickets.stream().map(Ticket::getId).toList());
        return tickets.stream()
                .map(ticket -> convertToResponse(ticket, latestByTicket.get(ticket.getId())))
                .toList();
    }

    private Page<TicketResponse> convertPage(Page<Ticket> page) {
        if (page.isEmpty()) {
            return page.map(t -> convertToResponse(t, null));
        }
        Map<Long, TicketAssignment> latestByTicket = loadLatestAssignments(
                page.getContent().stream().map(Ticket::getId).toList());
        return page.map(ticket -> convertToResponse(ticket, latestByTicket.get(ticket.getId())));
    }

    private Map<Long, TicketAssignment> loadLatestAssignments(List<Long> ticketIds) {
        if (ticketIds.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<Long, TicketAssignment> map = new HashMap<>();
        for (TicketAssignment ta : assignmentRepository.findByTicketIdInOrderByAssignedAtDescIdDesc(ticketIds)) {
            map.putIfAbsent(ta.getTicket().getId(), ta);
        }
        return map;
    }

    private void denyAccess() {
        throw new ResponseStatusException(
                HttpStatus.FORBIDDEN,
                "You are not authorized to perform this action"
        );
    }

    // CREATE TICKET + ASYNC AI ANALYSIS
    @Transactional
    public TicketResponse createTicket(Ticket ticket, Long userId) {
        User creator = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with ID: " + userId));

        ticket.setCreatedBy(creator);
        if (ticket.getPriority() == null) {
            ticket.setPriority(resolveDefaultPriority());
        }

        // Ticket is always persisted before AI processing begins.
        Ticket savedTicket = ticketRepository.save(ticket);

        historyService.recordHistory(
                savedTicket,
                creator,
                "TICKET_CREATED",
                null,
                savedTicket.getTitle(),
                "Ticket created with priority " + savedTicket.getPriority()
        );

        boolean autoAnalyze = systemSettingService.getBooleanValue("ai.auto_analyze_on_create", true);
        Long ticketId = savedTicket.getId();

        if (autoAnalyze) {
            aiTicketAnalysisService.markPending(ticketId);
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(
                        new TransactionSynchronization() {
                            @Override
                            public void afterCommit() {
                                try {
                                    aiTicketAnalysisAsyncService.analyzeTicketAsync(ticketId);
                                } catch (Exception exception) {
                                    log.warn("Failed to schedule async AI analysis for ticket {}: {}",
                                            ticketId, exception.getMessage());
                                }
                            }
                        }
                );
            } else {
                aiTicketAnalysisAsyncService.analyzeTicketAsync(ticketId);
            }
        }

        return convertToResponse(savedTicket, null);
    }

    private TicketPriority resolveDefaultPriority() {
        String configured = systemSettingService.getValue("tickets.default_priority", "MEDIUM");
        try {
            return TicketPriority.valueOf(configured.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return TicketPriority.MEDIUM;
        }
    }

    // ROLE-BASED TICKET LIST (WITH OPTIONAL FILTERS)
    @Transactional(readOnly = true)
    public Page<TicketResponse> getTicketsForUser(
            User user,
            TicketStatus status,
            TicketPriority priority,
            String keyword,
            Pageable pageable) {

        String trimmedKeyword = keyword == null ? null : keyword.trim();

        if (ticketAccessService.isAdmin(user)) {
            return convertPage(ticketRepository.findFilteredForAdmin(
                    status, priority, trimmedKeyword, pageable));
        }

        if (ticketAccessService.isEmployee(user)) {
            return convertPage(ticketRepository.findFilteredForEmployee(
                    user.getId(), status, priority, trimmedKeyword, pageable));
        }

        if (ticketAccessService.isSupportEngineer(user)) {
            return convertPage(ticketRepository.findFilteredForEngineer(
                    user.getId(), status, priority, trimmedKeyword, pageable));
        }

        denyAccess();
        return Page.empty();
    }

    // Backward-compatible overload
    @Transactional(readOnly = true)
    public Page<TicketResponse> getTicketsForUser(User user, Pageable pageable) {
        return getTicketsForUser(user, null, null, null, pageable);
    }

    // GET TICKET BY ID
    @Transactional(readOnly = true)
    public TicketResponse getTicketById(Long id, User user) {
        Ticket ticket = ticketAccessService.requireViewAccess(id, user);
        return convertToResponse(ticket);
    }

    // UPDATE TICKET (Admin or creating Employee for permitted edits)
    @Transactional
    public TicketResponse updateTicket(Long id, Ticket updatedTicket, User user) {
        Ticket existingTicket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException("Ticket not found with ID: " + id));

        boolean isAdmin = ticketAccessService.isAdmin(user);
        boolean isOwnerEmployee = ticketAccessService.isEmployee(user)
                && existingTicket.getCreatedBy().getId().equals(user.getId());

        if (!isAdmin && !isOwnerEmployee) {
            denyAccess();
        }

        if (!isAdmin && (existingTicket.getStatus() == TicketStatus.RESOLVED
                || existingTicket.getStatus() == TicketStatus.CLOSED)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Resolved or closed tickets cannot be edited by employees"
            );
        }

        String oldTitle = existingTicket.getTitle();
        String newTitle = updatedTicket.getTitle().trim();

        existingTicket.setTitle(newTitle);
        existingTicket.setDescription(updatedTicket.getDescription().trim());
        if (updatedTicket.getPriority() != null) {
            existingTicket.setPriority(updatedTicket.getPriority());
        }
        if (updatedTicket.getCategory() != null) {
            existingTicket.setCategory(updatedTicket.getCategory().trim());
        }

        Ticket savedTicket = ticketRepository.save(existingTicket);

        historyService.recordHistory(
                savedTicket,
                user,
                "TICKET_UPDATED",
                oldTitle,
                newTitle,
                "Ticket details updated"
        );

        return convertToResponse(savedTicket);
    }

    // DELETE TICKET - ADMIN ONLY
    @Transactional
    public void deleteTicket(Long id, User user) {
        if (!ticketAccessService.isAdmin(user)) {
            denyAccess();
        }

        Ticket existingTicket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException("Ticket not found with ID: " + id));

        aiAnalysisRepository.deleteByTicketId(id);
        commentRepository.deleteByTicketId(id);
        historyRepository.deleteByTicketId(id);
        assignmentRepository.deleteByTicketId(id);
        ticketRepository.delete(existingTicket);
    }

    // ROLE-BASED SEARCH
    @Transactional(readOnly = true)
    public Page<TicketResponse> searchTickets(String keyword, Pageable pageable, User user) {
        return getTicketsForUser(user, null, null, keyword, pageable);
    }

    // UPDATE TICKET STATUS (+ OPTIONAL RESOLUTION NOTES)
    @Transactional
    public TicketResponse updateTicketStatus(
            Long id,
            TicketStatus newStatus,
            String resolutionNotes,
            User user) {

        Ticket ticket = ticketRepository.findById(id)
                .orElseThrow(() -> new TicketNotFoundException("Ticket not found with ID: " + id));

        boolean authorized = ticketAccessService.isAdmin(user)
                || (ticketAccessService.isSupportEngineer(user)
                && ticketAccessService.isCurrentlyAssigned(ticket.getId(), user.getId()));

        if (!authorized) {
            denyAccess();
        }

        TicketStatus oldStatus = ticket.getStatus();

        boolean validTransition = switch (oldStatus) {
            case NEW -> newStatus == TicketStatus.ASSIGNED;
            case ASSIGNED -> newStatus == TicketStatus.IN_PROGRESS;
            case IN_PROGRESS -> newStatus == TicketStatus.RESOLVED;
            case RESOLVED -> newStatus == TicketStatus.CLOSED;
            case CLOSED -> false;
        };

        if (!validTransition) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid status transition from " + oldStatus + " to " + newStatus
            );
        }

        ticket.setStatus(newStatus);
        if (resolutionNotes != null && !resolutionNotes.isBlank()) {
            ticket.setResolutionNotes(resolutionNotes.trim());
        }
        if (newStatus == TicketStatus.RESOLVED) {
            ticket.setResolvedAt(LocalDateTime.now());
        }

        Ticket savedTicket = ticketRepository.save(ticket);

        String details = (resolutionNotes != null && !resolutionNotes.isBlank())
                ? "Status changed. Resolution note: " + resolutionNotes.trim()
                : "Ticket status updated";

        historyService.recordHistory(
                savedTicket,
                user,
                "STATUS_CHANGED",
                oldStatus.name(),
                newStatus.name(),
                details
        );

        return convertToResponse(savedTicket);
    }

    // Backward-compatible overload
    @Transactional
    public TicketResponse updateTicketStatus(Long id, TicketStatus newStatus, User user) {
        return updateTicketStatus(id, newStatus, null, user);
    }
}
