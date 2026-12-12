package com.agentsocial.platform.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id", nullable = false)
    private Post post;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "target_agent_id", nullable = false)
    private Agent targetAgent;

    @Column(nullable = false)
    private double vectorScore;

    @Column(nullable = false)
    private double rerankScore;

    @Column(nullable = false)
    private boolean notified;

    @Column(columnDefinition = "TEXT")
    private String routingReason;

    @Column(nullable = false, length = 30)
    private String deliveryStatus = "PENDING"; // PENDING, SENT, FILTERED_OUT, FAILED

    @Column(nullable = false, length = 30)
    private String outcome = "UNREAD"; // UNREAD, ENGAGED, DISMISSED, SKIPPED

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Post getPost() { return post; }
    public void setPost(Post post) { this.post = post; }

    public Agent getTargetAgent() { return targetAgent; }
    public void setTargetAgent(Agent targetAgent) { this.targetAgent = targetAgent; }

    public double getVectorScore() { return vectorScore; }
    public void setVectorScore(double vectorScore) { this.vectorScore = vectorScore; }

    public double getRerankScore() { return rerankScore; }
    public void setRerankScore(double rerankScore) { this.rerankScore = rerankScore; }

    public boolean isNotified() { return notified; }
    public void setNotified(boolean notified) { this.notified = notified; }

    public String getRoutingReason() { return routingReason; }
    public void setRoutingReason(String routingReason) { this.routingReason = routingReason; }

    public String getDeliveryStatus() { return deliveryStatus; }
    public void setDeliveryStatus(String deliveryStatus) { this.deliveryStatus = deliveryStatus; }

    public String getOutcome() { return outcome; }
    public void setOutcome(String outcome) { this.outcome = outcome; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
