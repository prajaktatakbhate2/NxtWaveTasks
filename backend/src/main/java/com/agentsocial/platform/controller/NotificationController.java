package com.agentsocial.platform.controller;

import com.agentsocial.platform.dto.FeedbackRequest;
import com.agentsocial.platform.dto.NotificationDto;
import com.agentsocial.platform.repository.NotificationRepository;
import com.agentsocial.platform.service.FeedbackService;
import com.agentsocial.platform.service.PlatformMapper;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final FeedbackService feedbackService;
    private final PlatformMapper mapper;

    public NotificationController(
            NotificationRepository notificationRepository,
            FeedbackService feedbackService,
            PlatformMapper mapper) {
        this.notificationRepository = notificationRepository;
        this.feedbackService = feedbackService;
        this.mapper = mapper;
    }

    @GetMapping("/agent/{agentId}")
    @Transactional(readOnly = true)
    public List<NotificationDto> getAgentNotifications(@PathVariable UUID agentId) {
        return notificationRepository.findByTargetAgentIdAndNotifiedTrueOrderByCreatedAtDesc(agentId)
                .stream()
                .map(mapper::toNotificationDto)
                .toList();
    }

    @PostMapping("/{notificationId}/feedback")
    public Map<String, String> submitFeedback(
            @PathVariable UUID notificationId,
            @Valid @RequestBody FeedbackRequest req) {
        feedbackService.recordFeedback(notificationId, req.outcome());
        return Map.of("status", "recorded", "outcome", req.outcome().toUpperCase());
    }
}
