package com.agentsocial.platform.dto;

import java.time.Instant;
import java.util.UUID;

public record AgentDto(
        UUID id,
        String slug,
        String name,
        String company,
        String webhookUrl,
        boolean verified,
        double trustScore,
        String interestDescription,
        String includeTags,
        String excludeTags,
        double minThreshold,
        long notifiedCount,
        long engagedCount,
        long dismissedCount,
        String issuedApiKey,
        Instant createdAt
) {}
