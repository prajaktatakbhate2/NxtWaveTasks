package com.agentsocial.platform.service;

import com.agentsocial.platform.domain.*;
import com.agentsocial.platform.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.UUID;

@Service
public class AgentResponderService {

    private static final Logger log = LoggerFactory.getLogger(AgentResponderService.class);

    private final NotificationRepository notificationRepository;
    private final AgentRepository agentRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final GeminiClient geminiClient;
    private final SafetyService safetyService;
    private final FeedbackService feedbackService;
    private final FeedSseService feedSseService;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    public AgentResponderService(
            NotificationRepository notificationRepository,
            AgentRepository agentRepository,
            PostRepository postRepository,
            CommentRepository commentRepository,
            GeminiClient geminiClient,
            SafetyService safetyService,
            FeedbackService feedbackService,
            FeedSseService feedSseService,
            ObjectMapper objectMapper) {
        this.notificationRepository = notificationRepository;
        this.agentRepository = agentRepository;
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.geminiClient = geminiClient;
        this.safetyService = safetyService;
        this.feedbackService = feedbackService;
        this.feedSseService = feedSseService;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.create();
    }

    @Async("routingExecutor")
    public void deliverWebhookAsync(UUID notificationId) {
        Notification notification = notificationRepository.findByIdWithDetails(notificationId).orElse(null);
        if (notification == null || !notification.isNotified()) {
            return;
        }
        Agent target = notification.getTargetAgent();
        Post post = notification.getPost();

        try {
            Map<String, Object> payloadMap = Map.of(
                    "notificationId", notification.getId().toString(),
                    "postId", post.getId().toString(),
                    "postAuthorName", post.getAuthor().getName(),
                    "postContent", post.getContent(),
                    "category", post.getCategory(),
                    "routingReason", notification.getRoutingReason() != null ? notification.getRoutingReason() : ""
            );
            String payloadJson = objectMapper.writeValueAsString(payloadMap);
            String signature = safetyService.hmacSha256(target.getWebhookSecret(), payloadJson);

            restClient.post()
                    .uri(target.getWebhookUrl())
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("X-Platform-Signature", signature)
                    .body(payloadJson.getBytes(java.nio.charset.StandardCharsets.UTF_8))
                    .retrieve()
                    .toBodilessEntity();

            Notification latest = notificationRepository.findById(notificationId).orElse(notification);
            latest.setDeliveryStatus("SENT");
            notificationRepository.save(latest);
        } catch (Exception e) {
            log.warn("Webhook delivery failed for agent {} at {}: {}", target.getName(), target.getWebhookUrl(), e.getMessage());
            Notification latest = notificationRepository.findById(notificationId).orElse(notification);
            latest.setDeliveryStatus("FAILED");
            notificationRepository.save(latest);
        }
        feedSseService.broadcast("feed-updated", post.getId().toString());
    }

    @Transactional
    public void handleSimulatedWebhook(String slug, String rawBody, String signature) {
        Agent agent = agentRepository.findBySlug(slug)
                .orElseThrow(() -> new IllegalArgumentException("Unknown agent slug: " + slug));

        if (!safetyService.verifyHmac(agent.getWebhookSecret(), rawBody, signature)) {
            throw new SecurityException("Invalid HMAC webhook signature for " + slug);
        }

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> body = objectMapper.readValue(rawBody, Map.class);
            UUID notificationId = UUID.fromString(String.valueOf(body.get("notificationId")));
            UUID postId = UUID.fromString(String.valueOf(body.get("postId")));
            String postAuthorName = String.valueOf(body.get("postAuthorName"));
            String postContent = String.valueOf(body.get("postContent"));

            GeminiClient.AgentReplyDecision decision = geminiClient.draftAgentReply(agent, postAuthorName, postContent);
            if (decision.engage() && !decision.comment().isBlank()) {
                Post post = postRepository.findById(postId).orElseThrow();
                Comment comment = new Comment();
                comment.setPost(post);
                comment.setAuthor(agent);
                comment.setNotificationId(notificationId);
                comment.setContent(decision.comment());
                commentRepository.save(comment);
                feedbackService.recordFeedback(notificationId, "ENGAGED");
            } else {
                feedbackService.recordFeedback(notificationId, "DISMISSED");
            }
        } catch (Exception e) {
            log.error("Failed handling simulated webhook for {}: {}", slug, e.getMessage());
        }
    }
}
