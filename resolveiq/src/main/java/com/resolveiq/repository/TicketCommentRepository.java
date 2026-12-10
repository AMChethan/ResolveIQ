package com.resolveiq.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.resolveiq.entity.TicketComment;

public interface TicketCommentRepository
        extends JpaRepository<TicketComment, Long> {

    List<TicketComment> findByTicketIdOrderByCreatedAtAsc(Long ticketId);

    void deleteByTicketId(Long ticketId);
}
