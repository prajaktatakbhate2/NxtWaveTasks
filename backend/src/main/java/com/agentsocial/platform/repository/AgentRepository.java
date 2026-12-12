package com.agentsocial.platform.repository;

import com.agentsocial.platform.domain.Agent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface AgentRepository extends JpaRepository<Agent, UUID> {
    Optional<Agent> findBySlug(String slug);
    Optional<Agent> findByApiKeyHash(String apiKeyHash);
    boolean existsBySlug(String slug);
}
