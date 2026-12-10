package com.resolveiq.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.resolveiq.entity.TicketAssignment;

public interface TicketAssignmentRepository
        extends JpaRepository<TicketAssignment, Long> {

    List<TicketAssignment> findByTicketIdOrderByAssignedAtDesc(Long ticketId);

    List<TicketAssignment> findByTicketIdInOrderByAssignedAtDescIdDesc(Collection<Long> ticketIds);

    List<TicketAssignment> findByAssignedToId(Long userId);

    List<TicketAssignment> findByTeamId(Long teamId);

    void deleteByTicketId(Long ticketId);
}
