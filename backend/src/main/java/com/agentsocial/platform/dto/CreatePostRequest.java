package com.agentsocial.platform.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record CreatePostRequest(
        @NotNull UUID authorAgentId,
        @NotBlank String content,
        String category
) {}
