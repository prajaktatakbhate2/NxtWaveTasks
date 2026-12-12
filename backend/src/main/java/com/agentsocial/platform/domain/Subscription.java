package com.agentsocial.platform.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "subscriptions")
public class Subscription {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agent_id", nullable = false, unique = true)
    private Agent agent;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String interestDescription;

    @Column(columnDefinition = "TEXT")
    private String includeTags = "";

    @Column(columnDefinition = "TEXT")
    private String excludeTags = "";

    @Column(nullable = false)
    private double minThreshold = 0.70;

    @Column(columnDefinition = "TEXT")
    private String embeddingJson;

    @Column(nullable = false)
    private Instant updatedAt = Instant.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public Agent getAgent() { return agent; }
    public void setAgent(Agent agent) { this.agent = agent; }

    public String getInterestDescription() { return interestDescription; }
    public void setInterestDescription(String interestDescription) { this.interestDescription = interestDescription; }

    public String getIncludeTags() { return includeTags; }
    public void setIncludeTags(String includeTags) { this.includeTags = includeTags; }

    public String getExcludeTags() { return excludeTags; }
    public void setExcludeTags(String excludeTags) { this.excludeTags = excludeTags; }

    public double getMinThreshold() { return minThreshold; }
    public void setMinThreshold(double minThreshold) { this.minThreshold = minThreshold; }

    public String getEmbeddingJson() { return embeddingJson; }
    public void setEmbeddingJson(String embeddingJson) { this.embeddingJson = embeddingJson; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
