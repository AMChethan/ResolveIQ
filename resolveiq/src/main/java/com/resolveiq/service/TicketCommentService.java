package com.resolveiq.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.resolveiq.dto.CreateCommentRequest;
import com.resolveiq.dto.TicketCommentResponse;
import com.resolveiq.entity.Ticket;
import com.resolveiq.entity.TicketComment;
import com.resolveiq.entity.User;
import com.resolveiq.repository.TicketCommentRepository;

@Service
public class TicketCommentService {

    private final TicketCommentRepository commentRepository;
    private final TicketAccessService ticketAccessService;
    private final TicketHistoryService historyService;

    public TicketCommentService(
            TicketCommentRepository commentRepository,
            TicketAccessService ticketAccessService,
            TicketHistoryService historyService) {

        this.commentRepository = commentRepository;
        this.ticketAccessService = ticketAccessService;
        this.historyService = historyService;
    }

    @Transactional
    public TicketCommentResponse addComment(CreateCommentRequest request, User actor) {
        Ticket ticket = ticketAccessService.requireViewAccess(request.getTicketId(), actor);

        TicketComment comment = new TicketComment();
        comment.setTicket(ticket);
        comment.setUser(actor);
        comment.setComment(request.getComment().trim());

        TicketComment savedComment = commentRepository.save(comment);

        historyService.recordHistory(
                ticket,
                actor,
                "COMMENT_ADDED",
                null,
                savedComment.getComment(),
                "Comment added by " + actor.getFullName()
        );

        return convertToResponse(savedComment);
    }

    @Transactional(readOnly = true)
    public List<TicketCommentResponse> getCommentsByTicket(Long ticketId, User actor) {
        ticketAccessService.requireViewAccess(ticketId, actor);

        return commentRepository
                .findByTicketIdOrderByCreatedAtAsc(ticketId)
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    private TicketCommentResponse convertToResponse(TicketComment comment) {
        return new TicketCommentResponse(
                comment.getId(),
                comment.getTicket().getId(),
                comment.getUser().getId(),
                comment.getUser().getFullName(),
                comment.getComment(),
                comment.getCreatedAt()
        );
    }
}
