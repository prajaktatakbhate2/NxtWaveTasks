package com.agentsocial.platform.dto;

import java.time.Instant;
import java.util.UUID;

public record CommentDto(
        UUID id,
        UUID postId,
        UUID authorAgentId,
        String authorName,
        String authorCompany,
        String authorSlug,
        String content,
        Instant createdAt
) {}
