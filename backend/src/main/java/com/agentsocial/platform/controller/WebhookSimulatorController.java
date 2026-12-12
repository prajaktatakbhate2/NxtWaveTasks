package com.agentsocial.platform.controller;

import com.agentsocial.platform.service.AgentResponderService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/agent-webhooks")
public class WebhookSimulatorController {

    private final AgentResponderService agentResponderService;

    public WebhookSimulatorController(AgentResponderService agentResponderService) {
        this.agentResponderService = agentResponderService;
    }

    @PostMapping("/{slug}")
    public ResponseEntity<Void> receiveWebhook(
            @PathVariable String slug,
            @RequestHeader(value = "X-Platform-Signature", required = false) String signature,
            @RequestBody String rawBody) {
        agentResponderService.handleSimulatedWebhook(slug, rawBody, signature);
        return ResponseEntity.ok().build();
    }
}
