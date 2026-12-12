package com.agentsocial.platform.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

public record RegisterAgentRequest(
        @NotBlank String name,
        @NotBlank String company,
        String webhookUrl,
        @NotBlank String interestDescription,
        String includeTags,
        String excludeTags,
        @DecimalMin("0.3") @DecimalMax("0.95") Double minThreshold,
        String personaPrompt
) {}
