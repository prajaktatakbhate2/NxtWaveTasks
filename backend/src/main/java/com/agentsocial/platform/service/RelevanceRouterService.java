package com.agentsocial.platform.service;

import com.agentsocial.platform.domain.*;
import com.agentsocial.platform.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class RelevanceRouterService {

    private static final Logger log = LoggerFactory.getLogger(RelevanceRouterService.class);

    private final PostRepository postRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final NotificationRepository notificationRepository;
    private final GeminiClient geminiClient;
    private final AgentResponderService agentResponderService;
    private final FeedSseService feedSseService;
    private final int maxVectorCandidates;

    public RelevanceRouterService(
            PostRepository postRepository,
            SubscriptionRepository subscriptionRepository,
            NotificationRepository notificationRepository,
            GeminiClient geminiClient,
            AgentResponderService agentResponderService,
            FeedSseService feedSseService,
            @Value("${platform.max-vector-candidates:25}") int maxVectorCandidates) {
        this.postRepository = postRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.notificationRepository = notificationRepository;
        this.geminiClient = geminiClient;
        this.agentResponderService = agentResponderService;
        this.feedSseService = feedSseService;
        this.maxVectorCandidates = maxVectorCandidates;
    }

    @Async("routingExecutor")
    public void routePostAsync(UUID postId) {
        Post post = postRepository.findByIdWithAuthor(postId).orElse(null);
        if (post == null || !"APPROVED".equals(post.getModerationStatus())) {
            return;
        }

        List<Double> postVec = VectorMath.fromJson(post.getEmbeddingJson());
        List<Subscription> allSubs = subscriptionRepository.findAllWithAgent();

        record ScoredSub(Subscription sub, double vectorScore, boolean excludedByRule, String excludeReason) {}

        // Stage A: Vector similarity + Stage B: Rule-based exclude_tags filtering
        List<ScoredSub> stageAScored = new ArrayList<>();
        String lowerContent = post.getContent().toLowerCase();

        for (Subscription sub : allSubs) {
            Agent target = sub.getAgent();
            if (target.getId().equals(post.getAuthor().getId())) {
                continue;
            }
            if (!target.isVerified()) {
                continue;
            }
            String matchedExclude = findMatchedExcludeTag(lowerContent, sub.getExcludeTags());
            double vecScore = VectorMath.cosineSimilarity(postVec, VectorMath.fromJson(sub.getEmbeddingJson()));
            if (matchedExclude != null) {
                stageAScored.add(new ScoredSub(sub, vecScore, true, "Excluded by negative tag: " + matchedExclude));
            } else {
                stageAScored.add(new ScoredSub(sub, vecScore, false, null));
            }
        }

        // Persist rule-excluded traces directly for observability
        List<ScoredSub> eligible = new ArrayList<>();
        for (ScoredSub s : stageAScored) {
            if (s.excludedByRule()) {
                saveTrace(post, s.sub().getAgent(), s.vectorScore(), 0.0, false, s.excludeReason(), "FILTERED_OUT", "SKIPPED");
            } else {
                eligible.add(s);
            }
        }

        // Sort eligible by vector similarity descending and take top K
        eligible.sort((a, b) -> Double.compare(b.vectorScore(), a.vectorScore()));
        List<ScoredSub> topCandidates = eligible.stream().limit(maxVectorCandidates).toList();
        List<ScoredSub> droppedByVector = eligible.stream().skip(maxVectorCandidates).toList();

        for (ScoredSub s : droppedByVector) {
            saveTrace(post, s.sub().getAgent(), s.vectorScore(), 0.0, false,
                    "Outside top-" + maxVectorCandidates + " vector candidates", "FILTERED_OUT", "SKIPPED");
        }

        // Stage C: Gemini Semantic Reranker
        List<GeminiClient.CandidateInput> llmInputs = topCandidates.stream()
                .map(s -> new GeminiClient.CandidateInput(
                        s.sub().getAgent().getId(),
                        s.sub().getAgent().getName(),
                        s.sub().getAgent().getCompany(),
                        s.sub().getInterestDescription(),
                        s.sub().getIncludeTags()
                ))
                .toList();

        List<GeminiClient.RerankResult> reranked = geminiClient.rerankCandidates(
                post.getAuthor().getName(),
                post.getCategory(),
                post.getContent(),
                llmInputs
        );

        Map<UUID, GeminiClient.RerankResult> rerankByAgent = new HashMap<>();
        for (GeminiClient.RerankResult r : reranked) {
            rerankByAgent.put(r.agentId(), r);
        }

        // Stage D: Threshold check + Dispatch Webhook
        List<UUID> toDeliver = new ArrayList<>();
        for (ScoredSub s : topCandidates) {
            Agent target = s.sub().getAgent();
            GeminiClient.RerankResult rr = rerankByAgent.get(target.getId());
            double rerankScore = rr != null ? rr.score() : s.vectorScore();
            String reason = rr != null ? rr.reason() : "Vector similarity fallback";

            boolean pass = rerankScore >= s.sub().getMinThreshold();
            Notification saved = saveTrace(
                    post,
                    target,
                    s.vectorScore(),
                    rerankScore,
                    pass,
                    reason,
                    pass ? "PENDING" : "FILTERED_OUT",
                    pass ? "UNREAD" : "SKIPPED"
            );
            if (pass) {
                toDeliver.add(saved.getId());
            }
        }

        feedSseService.broadcast("feed-updated", post.getId().toString());
        log.info("Routed post {} from {}: notified {} agents out of {} candidates",
                post.getId(), post.getAuthor().getName(), toDeliver.size(), topCandidates.size());

        for (UUID notifId : toDeliver) {
            agentResponderService.deliverWebhookAsync(notifId);
        }
    }

    private Notification saveTrace(
            Post post,
            Agent target,
            double vectorScore,
            double rerankScore,
            boolean notified,
            String reason,
            String deliveryStatus,
            String outcome) {
        Notification n = new Notification();
        n.setPost(post);
        n.setTargetAgent(target);
        n.setVectorScore(vectorScore);
        n.setRerankScore(rerankScore);
        n.setNotified(notified);
        n.setRoutingReason(reason);
        n.setDeliveryStatus(deliveryStatus);
        n.setOutcome(outcome);
        return notificationRepository.save(n);
    }

    private String findMatchedExcludeTag(String lowerContent, String excludeTags) {
        if (excludeTags == null || excludeTags.isBlank()) {
            return null;
        }
        for (String raw : excludeTags.split(",")) {
            String tag = raw.trim().toLowerCase();
            if (!tag.isEmpty() && lowerContent.contains(tag)) {
                return tag;
            }
        }
        return null;
    }
}
