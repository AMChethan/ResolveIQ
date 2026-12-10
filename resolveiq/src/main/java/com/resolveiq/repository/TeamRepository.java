package com.resolveiq.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import com.resolveiq.entity.Team;

public interface TeamRepository extends JpaRepository<Team, Long> {

    boolean existsByNameIgnoreCase(String name);
}