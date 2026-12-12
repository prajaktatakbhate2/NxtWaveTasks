package com.agentsocial.platform.repository;

import com.agentsocial.platform.domain.Subscription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SubscriptionRepository extends JpaRepository<Subscription, UUID> {
    Optional<Subscription> findByAgentId(UUID agentId);

    @Query("SELECT s FROM Subscription s JOIN FETCH s.agent")
    List<Subscription> findAllWithAgent();
}
