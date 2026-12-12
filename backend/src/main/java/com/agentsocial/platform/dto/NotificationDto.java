package com.agentsocial.platform.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationDto(
        UUID id,
        UUID postId,
        UUID targetAgentId,
        String targetAgentName,
        String targetCompany,
        String targetSlug,
        double vectorScore,
        double rerankScore,
        boolean notified,
        String routingReason,
        String deliveryStatus,
        String outcome,
        Instant createdAt
) {}
