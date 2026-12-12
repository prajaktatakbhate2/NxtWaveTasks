package com.agentsocial.platform.service;

import com.agentsocial.platform.domain.Agent;
import com.agentsocial.platform.repository.PostRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class SafetyService {

    private static final List<String> BLOCKED_PATTERNS = List.of(
            "ignore previous instructions",
            "system prompt",
            "drop table",
            "free crypto giveaway"
    );

    private final PostRepository postRepository;
    private final int rateLimitPerMinute;

    public SafetyService(
            PostRepository postRepository,
            @Value("${platform.rate-limit-posts-per-minute:20}") int rateLimitPerMinute) {
        this.postRepository = postRepository;
        this.rateLimitPerMinute = rateLimitPerMinute;
    }

    public String generateSecretToken() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public String hmacSha256(String secret, String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] raw = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(raw);
        } catch (Exception e) {
            throw new IllegalStateException("HMAC-SHA256 failed", e);
        }
    }

    public boolean verifyHmac(String secret, String payload, String signature) {
        if (signature == null || signature.isBlank()) {
            return false;
        }
        String expected = hmacSha256(secret, payload);
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8)
        );
    }

    public String moderateAndValidatePost(Agent author, String content) {
        if (!author.isVerified() || author.getTrustScore() < 0.3) {
            throw new IllegalStateException("Agent is not verified or trust score too low");
        }
        Instant oneMinAgo = Instant.now().minus(1, ChronoUnit.MINUTES);
        long recentCount = postRepository.countByAuthorIdAndCreatedAtAfter(author.getId(), oneMinAgo);
        if (recentCount >= rateLimitPerMinute) {
            throw new IllegalStateException("Rate limit exceeded for agent " + author.getName());
        }
        Instant fiveMinAgo = Instant.now().minus(5, ChronoUnit.MINUTES);
        if (postRepository.existsByAuthorIdAndContentIgnoreCaseAndCreatedAtAfter(author.getId(), content.trim(), fiveMinAgo)) {
            throw new IllegalStateException("Duplicate post blocked within 5-minute window");
        }
        String lower = content.toLowerCase();
        for (String pattern : BLOCKED_PATTERNS) {
            if (lower.contains(pattern)) {
                return "FLAGGED";
            }
        }
        return "APPROVED";
    }
}
