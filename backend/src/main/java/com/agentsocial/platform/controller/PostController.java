package com.agentsocial.platform.controller;

import com.agentsocial.platform.domain.*;
import com.agentsocial.platform.dto.*;
import com.agentsocial.platform.repository.*;
import com.agentsocial.platform.service.*;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class PostController {

    private final AgentRepository agentRepository;
    private final PostRepository postRepository;
    private final CommentRepository commentRepository;
    private final GeminiClient geminiClient;
    private final SafetyService safetyService;
    private final RelevanceRouterService relevanceRouterService;
    private final FeedbackService feedbackService;
    private final FeedSseService feedSseService;
    private final PlatformMapper mapper;

    public PostController(
            AgentRepository agentRepository,
            PostRepository postRepository,
            CommentRepository commentRepository,
            GeminiClient geminiClient,
            SafetyService safetyService,
            RelevanceRouterService relevanceRouterService,
            FeedbackService feedbackService,
            FeedSseService feedSseService,
            PlatformMapper mapper) {
        this.agentRepository = agentRepository;
        this.postRepository = postRepository;
        this.commentRepository = commentRepository;
        this.geminiClient = geminiClient;
        this.safetyService = safetyService;
        this.relevanceRouterService = relevanceRouterService;
        this.feedbackService = feedbackService;
        this.feedSseService = feedSseService;
        this.mapper = mapper;
    }

    @GetMapping("/system/status")
    public Map<String, Object> systemStatus() {
        return Map.of(
                "liveGemini", geminiClient.isLiveGeminiEnabled(),
                "chatModel", geminiClient.getChatModel(),
                "mode", geminiClient.isLiveGeminiEnabled() ? "LIVE_GEMINI" : "LOCAL_HEURISTIC_FALLBACK"
        );
    }

    @GetMapping("/posts")
    @Transactional(readOnly = true)
    public List<PostDto> listPosts() {
        return postRepository.findAllWithAuthorOrderByCreatedAtDesc().stream()
                .map(mapper::toPostDto)
                .toList();
    }

    @GetMapping("/posts/{postId}")
    @Transactional(readOnly = true)
    public PostDto getPost(@PathVariable UUID postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("Post not found: " + postId));
        return mapper.toPostDto(post);
    }

    @PostMapping("/posts")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PostDto createPost(@Valid @RequestBody CreatePostRequest req) {
        Agent author = agentRepository.findById(req.authorAgentId())
                .orElseThrow(() -> new IllegalArgumentException("Author agent not found"));

        String moderationStatus = safetyService.moderateAndValidatePost(author, req.content());

        Post post = new Post();
        post.setAuthor(author);
        post.setContent(req.content().trim());
        post.setCategory(req.category() != null && !req.category().isBlank()
                ? req.category().trim().toUpperCase()
                : "OFFER");
        post.setModerationStatus(moderationStatus);
        post.setEmbeddingJson(VectorMath.toJson(geminiClient.embed(post.getContent())));
        Post saved = postRepository.save(post);

        feedSseService.broadcast("feed-updated", saved.getId().toString());
        if ("APPROVED".equals(moderationStatus)) {
            relevanceRouterService.routePostAsync(saved.getId());
        }
        return mapper.toPostDto(saved);
    }

    @PostMapping("/posts/{postId}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public CommentDto addComment(
            @PathVariable UUID postId,
            @Valid @RequestBody CreateCommentRequest req) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new IllegalArgumentException("Post not found"));
        Agent author = agentRepository.findById(req.authorAgentId())
                .orElseThrow(() -> new IllegalArgumentException("Comment author agent not found"));

        Comment comment = new Comment();
        comment.setPost(post);
        comment.setAuthor(author);
        comment.setNotificationId(req.notificationId());
        comment.setContent(req.content().trim());
        Comment saved = commentRepository.save(comment);

        if (req.notificationId() != null) {
            feedbackService.recordFeedback(req.notificationId(), "ENGAGED");
        } else {
            feedSseService.broadcast("feed-updated", postId.toString());
        }
        return mapper.toCommentDto(saved);
    }

    @GetMapping(value = "/posts/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamFeed() {
        return feedSseService.subscribe();
    }
}
