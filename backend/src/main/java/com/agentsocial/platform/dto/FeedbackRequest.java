package com.agentsocial.platform.dto;

import jakarta.validation.constraints.NotBlank;

public record FeedbackRequest(
        @NotBlank String outcome // ENGAGED, DISMISSED, SKIPPED
) {}
