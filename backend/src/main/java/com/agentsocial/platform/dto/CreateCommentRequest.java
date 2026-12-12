package com.agentsocial.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreateCommentRequest(
        @NotNull UUID authorAgentId,
        UUID notificationId,
        @NotBlank String content
) {}
