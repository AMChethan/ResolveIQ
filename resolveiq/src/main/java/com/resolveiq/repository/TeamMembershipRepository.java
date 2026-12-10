package com.resolveiq.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.resolveiq.entity.TeamMembership;

public interface TeamMembershipRepository
        extends JpaRepository<TeamMembership, Long> {

    boolean existsByUserIdAndTeamId(Long userId, Long teamId);

    List<TeamMembership> findByTeamId(Long teamId);

    List<TeamMembership> findByUserId(Long userId);
}