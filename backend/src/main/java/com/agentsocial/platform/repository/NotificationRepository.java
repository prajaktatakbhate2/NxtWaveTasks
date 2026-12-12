package com.agentsocial.platform.repository;

import com.agentsocial.platform.domain.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {
    @Query("SELECT n FROM Notification n JOIN FETCH n.targetAgent JOIN FETCH n.post p JOIN FETCH p.author WHERE n.id = :id")
    java.util.Optional<Notification> findByIdWithDetails(@Param("id") UUID id);

    @Query("SELECT n FROM Notification n JOIN FETCH n.targetAgent WHERE n.post.id = :postId ORDER BY n.rerankScore DESC")
    List<Notification> findByPostIdWithAgentOrderByRerankScoreDesc(@Param("postId") UUID postId);

    List<Notification> findByTargetAgentIdAndNotifiedTrueOrderByCreatedAtDesc(UUID targetAgentId);

    long countByTargetAgentIdAndNotifiedTrue(UUID targetAgentId);

    long countByTargetAgentIdAndOutcome(UUID targetAgentId, String outcome);
}
