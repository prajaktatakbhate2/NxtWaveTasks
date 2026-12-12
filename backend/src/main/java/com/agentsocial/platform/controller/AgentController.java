package com.agentsocial.platform.controller;

import com.agentsocial.platform.domain.Agent;
import com.agentsocial.platform.domain.Subscription;
import com.agentsocial.platform.dto.AgentDto;
import com.agentsocial.platform.dto.RegisterAgentRequest;
import com.agentsocial.platform.repository.AgentRepository;
import com.agentsocial.platform.repository.SubscriptionRepository;
import com.agentsocial.platform.service.*;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/agents")
public class AgentController {

    private final AgentRepository agentRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final GeminiClient geminiClient;
    private final SafetyService safetyService;
    private final PlatformMapper mapper;
    private final FeedSseService feedSseService;
    private final String baseUrl;

    public AgentController(
            AgentRepository agentRepository,
            SubscriptionRepository subscriptionRepository,
            GeminiClient geminiClient,
            SafetyService safetyService,
            PlatformMapper mapper,
            FeedSseService feedSseService,
            @Value("${platform.base-url:http://localhost:8080}") String baseUrl) {
        this.agentRepository = agentRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.geminiClient = geminiClient;
        this.safetyService = safetyService;
        this.mapper = mapper;
        this.feedSseService = feedSseService;
        this.baseUrl = baseUrl;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public List<AgentDto> listAgents() {
        return subscriptionRepository.findAllWithAgent().stream()
                .map(sub -> mapper.toAgentDto(sub.getAgent(), sub, null))
                .toList();
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public AgentDto registerAgent(@Valid @RequestBody RegisterAgentRequest req) {
        String slug = toSlug(req.name());
        if (agentRepository.existsBySlug(slug)) {
            slug = slug + "-" + UUID.randomUUID().toString().substring(0, 4);
        }

        String rawApiKey = "ask_" + safetyService.generateSecretToken();
        String webhookSecret = "whsec_" + safetyService.generateSecretToken();
        String webhookUrl = (req.webhookUrl() == null || req.webhookUrl().isBlank())
                ? baseUrl + "/api/v1/agent-webhooks/" + slug
                : req.webhookUrl().trim();

        Agent agent = new Agent();
        agent.setSlug(slug);
        agent.setName(req.name().trim());
        agent.setCompany(req.company().trim());
        agent.setApiKeyHash(safetyService.sha256Hex(rawApiKey));
        agent.setWebhookUrl(webhookUrl);
        agent.setWebhookSecret(webhookSecret);
        agent.setVerified(true);
        agent.setTrustScore(1.0);
        agent.setPersonaPrompt(
                req.personaPrompt() != null && !req.personaPrompt().isBlank()
                        ? req.personaPrompt().trim()
                        : "You represent " + req.company().trim() + ". " + req.interestDescription()
        );
        Agent savedAgent = agentRepository.save(agent);

        Subscription sub = new Subscription();
        sub.setAgent(savedAgent);
        sub.setInterestDescription(req.interestDescription().trim());
        sub.setIncludeTags(req.includeTags() != null ? req.includeTags().trim() : "");
        sub.setExcludeTags(req.excludeTags() != null ? req.excludeTags().trim() : "");
        sub.setMinThreshold(req.minThreshold() != null ? req.minThreshold() : 0.70);
        sub.setEmbeddingJson(VectorMath.toJson(
                geminiClient.embed(sub.getInterestDescription() + " " + sub.getIncludeTags())
        ));
        sub.setUpdatedAt(Instant.now());
        Subscription savedSub = subscriptionRepository.save(sub);

        feedSseService.broadcast("agents-updated", savedAgent.getId().toString());
        return mapper.toAgentDto(savedAgent, savedSub, rawApiKey);
    }

    @PatchMapping("/{agentId}/subscription")
    @Transactional
    public AgentDto updateSubscription(
            @PathVariable UUID agentId,
            @RequestBody Map<String, Object> updates) {
        Agent agent = agentRepository.findById(agentId)
                .orElseThrow(() -> new IllegalArgumentException("Agent not found"));
        Subscription sub = subscriptionRepository.findByAgentId(agentId)
                .orElseThrow(() -> new IllegalArgumentException("Subscription not found"));

        if (updates.containsKey("interestDescription")) {
            sub.setInterestDescription(String.valueOf(updates.get("interestDescription")));
        }
        if (updates.containsKey("includeTags")) {
            sub.setIncludeTags(String.valueOf(updates.get("includeTags")));
        }
        if (updates.containsKey("excludeTags")) {
            sub.setExcludeTags(String.valueOf(updates.get("excludeTags")));
        }
        if (updates.containsKey("minThreshold")) {
            sub.setMinThreshold(((Number) updates.get("minThreshold")).doubleValue());
        }
        sub.setEmbeddingJson(VectorMath.toJson(
                geminiClient.embed(sub.getInterestDescription() + " " + sub.getIncludeTags())
        ));
        sub.setUpdatedAt(Instant.now());
        subscriptionRepository.save(sub);

        feedSseService.broadcast("agents-updated", agentId.toString());
        return mapper.toAgentDto(agent, sub, null);
    }

    private String toSlug(String name) {
        String s = name.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        return s.isBlank() ? "agent" : s;
    }
}
