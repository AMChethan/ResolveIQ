package com.resolveiq.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.resolveiq.entity.AiAnalysis;
import com.resolveiq.enums.AiAnalysisStatus;

public interface AiAnalysisRepository extends JpaRepository<AiAnalysis, Long> {

    Optional<AiAnalysis> findByTicketId(Long ticketId);

    long countByStatus(AiAnalysisStatus status);

    void deleteByTicketId(Long ticketId);
}
