package com.resolveiq.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.resolveiq.entity.Ticket;
import com.resolveiq.enums.TicketPriority;
import com.resolveiq.enums.TicketStatus;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

    // General search
    Page<Ticket> findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
            String title,
            String description,
            Pageable pageable
    );

    // Employee: tickets created by that employee
    Page<Ticket> findByCreatedById(Long userId, Pageable pageable);

    // Employee: search only their own tickets
    Page<Ticket> findByCreatedByIdAndTitleContainingIgnoreCaseOrCreatedByIdAndDescriptionContainingIgnoreCase(
            Long userId1,
            String title,
            Long userId2,
            String description,
            Pageable pageable
    );

    // Admin filtered query
    @Query("""
        SELECT t FROM Ticket t
        WHERE (:status IS NULL OR t.status = :status)
          AND (:priority IS NULL OR t.priority = :priority)
          AND (:keyword IS NULL OR :keyword = ''
               OR LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(COALESCE(t.category, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """)
    Page<Ticket> findFilteredForAdmin(
            @Param("status") TicketStatus status,
            @Param("priority") TicketPriority priority,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    // Employee filtered query
    @Query("""
        SELECT t FROM Ticket t
        WHERE t.createdBy.id = :userId
          AND (:status IS NULL OR t.status = :status)
          AND (:priority IS NULL OR t.priority = :priority)
          AND (:keyword IS NULL OR :keyword = ''
               OR LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(COALESCE(t.category, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
        """)
    Page<Ticket> findFilteredForEmployee(
            @Param("userId") Long userId,
            @Param("status") TicketStatus status,
            @Param("priority") TicketPriority priority,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    // Support engineer: tickets with their latest assignment
    @Query("""
        SELECT DISTINCT t
        FROM Ticket t
        WHERE EXISTS (
            SELECT ta.id
            FROM TicketAssignment ta
            WHERE ta.ticket = t
              AND ta.assignedTo.id = :userId
              AND ta.assignedAt = (
                  SELECT MAX(ta2.assignedAt)
                  FROM TicketAssignment ta2
                  WHERE ta2.ticket = t
              )
        )
        """)
    Page<Ticket> findLatestAssignedTickets(
            @Param("userId") Long userId,
            Pageable pageable
    );

    // Support engineer: search only their latest assigned tickets
    @Query("""
        SELECT DISTINCT t
        FROM Ticket t
        WHERE (
            LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
            OR LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
        )
        AND EXISTS (
            SELECT ta.id
            FROM TicketAssignment ta
            WHERE ta.ticket = t
              AND ta.assignedTo.id = :userId
              AND ta.assignedAt = (
                  SELECT MAX(ta2.assignedAt)
                  FROM TicketAssignment ta2
                  WHERE ta2.ticket = t
              )
        )
        """)
    Page<Ticket> searchLatestAssignedTickets(
            @Param("userId") Long userId,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    // Support engineer filtered query
    @Query("""
        SELECT DISTINCT t
        FROM Ticket t
        WHERE (:status IS NULL OR t.status = :status)
          AND (:priority IS NULL OR t.priority = :priority)
          AND (:keyword IS NULL OR :keyword = ''
               OR LOWER(t.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(t.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(COALESCE(t.category, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
          AND EXISTS (
            SELECT ta.id
            FROM TicketAssignment ta
            WHERE ta.ticket = t
              AND ta.assignedTo.id = :userId
              AND ta.assignedAt = (
                  SELECT MAX(ta2.assignedAt)
                  FROM TicketAssignment ta2
                  WHERE ta2.ticket = t
              )
        )
        """)
    Page<Ticket> findFilteredForEngineer(
            @Param("userId") Long userId,
            @Param("status") TicketStatus status,
            @Param("priority") TicketPriority priority,
            @Param("keyword") String keyword,
            Pageable pageable
    );

    // Dashboard metrics
    long countByStatus(TicketStatus status);

    long countByPriority(TicketPriority priority);

    long countByCreatedById(Long userId);

    long countByCreatedByIdAndStatus(Long userId, TicketStatus status);

    @Query("""
        SELECT COUNT(t) FROM Ticket t
        WHERE NOT EXISTS (
            SELECT ta.id FROM TicketAssignment ta WHERE ta.ticket = t
        )
        """)
    long countUnassignedTickets();

    @Query("""
        SELECT t FROM Ticket t
        WHERE t.id <> :excludeTicketId
        ORDER BY t.createdAt DESC
        """)
    List<Ticket> findRecentOtherTickets(@Param("excludeTicketId") Long excludeTicketId, Pageable pageable);
}
