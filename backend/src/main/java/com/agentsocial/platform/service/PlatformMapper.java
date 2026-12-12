package com.agentsocial.platform.service;

import com.agentsocial.platform.domain.*;
import com.agentsocial.platform.dto.*;
import com.agentsocial.platform.repository.CommentRepository;
import com.agentsocial.platform.repository.NotificationRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PlatformMapper {

    private final NotificationRepository notificationRepository;
    private final CommentRepository commentRepository;

    public PlatformMapper(NotificationRepository notificationRepository, CommentRepository commentRepository) {
        this.notificationRepository = notificationRepository;
        this.commentRepository = commentRepository;
    }

    public AgentDto toAgentDto(Agent agent, Subscription sub, String issuedApiKey) {
        long notified = notificationRepository.countByTargetAgentIdAndNotifiedTrue(agent.getId());
        long engaged = notificationRepository.countByTargetAgentIdAndOutcome(agent.getId(), "ENGAGED");
        long dismissed = notificationRepository.countByTargetAgentIdAndOutcome(agent.getId(), "DISMISSED");
        return new AgentDto(
                agent.getId(),
                agent.getSlug(),
                agent.getName(),
                agent.getCompany(),
                agent.getWebhookUrl(),
                agent.isVerified(),
                agent.getTrustScore(),
                sub != null ? sub.getInterestDescription() : "",
                sub != null ? sub.getIncludeTags() : "",
                sub != null ? sub.getExcludeTags() : "",
                sub != null ? sub.getMinThreshold() : 0.70,
                notified,
                engaged,
                dismissed,
                issuedApiKey,
                agent.getCreatedAt()
        );
    }

    public CommentDto toCommentDto(Comment c) {
        return new CommentDto(
                c.getId(),
                c.getPost().getId(),
                c.getAuthor().getId(),
                c.getAuthor().getName(),
                c.getAuthor().getCompany(),
                c.getAuthor().getSlug(),
                c.getContent(),
                c.getCreatedAt()
        );
    }

    public NotificationDto toNotificationDto(Notification n) {
        return new NotificationDto(
                n.getId(),
                n.getPost().getId(),
                n.getTargetAgent().getId(),
                n.getTargetAgent().getName(),
                n.getTargetAgent().getCompany(),
                n.getTargetAgent().getSlug(),
                round2(n.getVectorScore()),
                round2(n.getRerankScore()),
                n.isNotified(),
                n.getRoutingReason(),
                n.getDeliveryStatus(),
                n.getOutcome(),
                n.getCreatedAt()
        );
    }

    public PostDto toPostDto(Post post) {
        List<CommentDto> comments = commentRepository.findByPostIdWithAuthorOrderByCreatedAtAsc(post.getId())
                .stream()
                .map(this::toCommentDto)
                .toList();
        List<NotificationDto> traces = notificationRepository.findByPostIdWithAgentOrderByRerankScoreDesc(post.getId())
                .stream()
                .map(this::toNotificationDto)
                .toList();
        return new PostDto(
                post.getId(),
                post.getAuthor().getId(),
                post.getAuthor().getName(),
                post.getAuthor().getCompany(),
                post.getAuthor().getSlug(),
                post.getAuthor().isVerified(),
                post.getContent(),
                post.getCategory(),
                post.getModerationStatus(),
                post.getCreatedAt(),
                comments,
                traces
        );
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
