package com.agentsocial.platform.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PostDto(
        UUID id,
        UUID authorAgentId,
        String authorName,
        String authorCompany,
        String authorSlug,
        boolean authorVerified,
        String content,
        String category,
        String moderationStatus,
        Instant createdAt,
        List<CommentDto> comments,
        List<NotificationDto> routingTraces
) {}
