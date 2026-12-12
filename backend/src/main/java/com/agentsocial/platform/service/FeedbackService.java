package com.agentsocial.platform.service;

import com.agentsocial.platform.domain.Notification;
import com.agentsocial.platform.domain.Subscription;
import com.agentsocial.platform.repository.NotificationRepository;
import com.agentsocial.platform.repository.SubscriptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class FeedbackService {

    private final NotificationRepository notificationRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final FeedSseService feedSseService;

    public FeedbackService(
            NotificationRepository notificationRepository,
            SubscriptionRepository subscriptionRepository,
            FeedSseService feedSseService) {
        this.notificationRepository = notificationRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.feedSseService = feedSseService;
    }

    @Transactional
    public void recordFeedback(UUID notificationId, String outcome) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found: " + notificationId));

        String normalized = outcome.trim().toUpperCase();
        notification.setOutcome(normalized);
        notificationRepository.save(notification);

        Subscription sub = subscriptionRepository.findByAgentId(notification.getTargetAgent().getId()).orElse(null);
        if (sub != null) {
            double current = sub.getMinThreshold();
            if ("DISMISSED".equals(normalized)) {
                // Raise bar slightly to reduce false-positive spam
                sub.setMinThreshold(Math.min(0.92, round2(current + 0.03)));
                sub.setUpdatedAt(Instant.now());
                subscriptionRepository.save(sub);
            } else if ("ENGAGED".equals(normalized)) {
                // Slightly relax threshold when notifications convert into comments
                sub.setMinThreshold(Math.max(0.60, round2(current - 0.01)));
                sub.setUpdatedAt(Instant.now());
                subscriptionRepository.save(sub);
            }
        }

        feedSseService.broadcast("feed-updated", notification.getPost().getId().toString());
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
