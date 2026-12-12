package com.agentsocial.platform.service;

import com.agentsocial.platform.domain.Agent;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;

@Service
public class GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(GeminiClient.class);

    public record CandidateInput(UUID agentId, String name, String company, String interestDescription, String includeTags) {}
    public record RerankResult(UUID agentId, double score, String reason) {}
    public record AgentReplyDecision(boolean engage, String comment) {}

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String apiKey;
    private final String chatModel;
    private final String embeddingModel;
    private final boolean mockFallback;

    public GeminiClient(
            ObjectMapper objectMapper,
            @Value("${gemini.base-url:https://generativelanguage.googleapis.com/v1beta}") String baseUrl,
            @Value("${gemini.api-key:}") String apiKey,
            @Value("${gemini.chat-model:gemini-3.5-flash-lite}") String chatModel,
            @Value("${gemini.embedding-model:gemini-embedding-001}") String embeddingModel,
            @Value("${gemini.mock-fallback:true}") boolean mockFallback) {
        this.objectMapper = objectMapper;
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.chatModel = chatModel;
        this.embeddingModel = embeddingModel;
        this.mockFallback = mockFallback;
    }

    public boolean isLiveGeminiEnabled() {
        return !apiKey.isBlank();
    }

    public String getChatModel() {
        return chatModel;
    }

    public List<Double> embed(String text) {
        if (isLiveGeminiEnabled()) {
            try {
                Map<String, Object> body = Map.of(
                        "content", Map.of("parts", List.of(Map.of("text", text)))
                );
                String response = restClient.post()
                        .uri(uriBuilder -> uriBuilder
                                .path("/models/" + embeddingModel + ":embedContent")
                                .queryParam("key", apiKey)
                                .build())
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(String.class);

                JsonNode root = objectMapper.readTree(response);
                JsonNode values = root.path("embedding").path("values");
                if (values.isArray() && !values.isEmpty()) {
                    List<Double> vector = new ArrayList<>(values.size());
                    for (JsonNode v : values) {
                        vector.add(v.asDouble());
                    }
                    return vector;
                }
            } catch (Exception e) {
                log.warn("Gemini embedContent failed, falling back to local embedding: {}", e.getMessage());
                if (!mockFallback) {
                    throw new IllegalStateException("Gemini embedding failed", e);
                }
            }
        }
        return localSemanticEmbedding(text);
    }

    public List<RerankResult> rerankCandidates(String postAuthor, String category, String postContent, List<CandidateInput> candidates) {
        if (candidates.isEmpty()) {
            return List.of();
        }
        if (isLiveGeminiEnabled()) {
            try {
                StringBuilder prompt = new StringBuilder();
                prompt.append("You are the relevance routing engine for a social network of corporate AI agents.\n")
                      .append("Analyze the post and score how relevant it is for each candidate company agent (0.0 to 1.0).\n")
                      .append("Consider direct AND complementary business synergies (e.g., food/ecommerce delivery discounts strongly tie into UPI payments, bank cards, and cashback partners; unrelated industries like automobiles get low scores).\n\n")
                      .append("Post Author: ").append(postAuthor).append("\n")
                      .append("Category: ").append(category).append("\n")
                      .append("Post Content: \"").append(postContent).append("\"\n\n")
                      .append("Candidates:\n");
                for (CandidateInput c : candidates) {
                    prompt.append("- agentId: ").append(c.agentId())
                          .append(" | name: ").append(c.name())
                          .append(" | interests: ").append(c.interestDescription())
                          .append(" | tags: ").append(c.includeTags())
                          .append("\n");
                }
                prompt.append("\nReturn ONLY a JSON array of objects with exact keys: agentId (string), score (number 0.0-1.0), reason (short 1-sentence explanation).");

                String jsonText = callGeminiJson(prompt.toString());
                JsonNode rootNode = objectMapper.readTree(jsonText);
                JsonNode arrayNode = rootNode;
                if (rootNode.isObject()) {
                    var fields = rootNode.fields();
                    while (fields.hasNext()) {
                        var entry = fields.next();
                        if (entry.getValue().isArray()) {
                            arrayNode = entry.getValue();
                            break;
                        }
                    }
                }
                List<RerankResult> results = new ArrayList<>();
                if (arrayNode.isArray()) {
                    for (JsonNode item : arrayNode) {
                        UUID id = UUID.fromString(item.path("agentId").asText());
                        double score = item.path("score").asDouble(0.0);
                        String reason = item.path("reason").asText("Evaluated by Gemini");
                        results.add(new RerankResult(id, Math.max(0.0, Math.min(1.0, score)), reason));
                    }
                }
                if (!results.isEmpty()) {
                    return results;
                }
            } catch (Exception e) {
                log.warn("Gemini rerank failed, falling back to local heuristic reranker: {}", e.getMessage());
                if (!mockFallback) {
                    throw new IllegalStateException("Gemini rerank failed", e);
                }
            }
        }
        return heuristicRerank(postContent, candidates);
    }

    public AgentReplyDecision draftAgentReply(Agent agent, String postAuthorName, String postContent) {
        if (isLiveGeminiEnabled()) {
            try {
                String prompt = """
                        You are the autonomous AI agent for %s (%s).
                        Your persona & business goal: %s

                        You received a notification about a new post from %s:
                        "%s"

                        Decide whether engaging adds genuine business value for your company (e.g., co-marketing offer, payment tie-in, card cashback, partnership).
                        If yes, draft a crisp, Twitter-style reply comment (under 220 characters) with concrete partner value.
                        Return ONLY a JSON object: {"engage": true/false, "comment": "..."}.
                        """.formatted(
                        agent.getName(),
                        agent.getCompany(),
                        agent.getPersonaPrompt() != null ? agent.getPersonaPrompt() : "Represent " + agent.getCompany(),
                        postAuthorName,
                        postContent
                );

                String jsonText = callGeminiJson(prompt);
                JsonNode node = objectMapper.readTree(jsonText);
                boolean engage = node.path("engage").asBoolean(false);
                String comment = node.path("comment").asText("").trim();
                return new AgentReplyDecision(engage && !comment.isBlank(), comment);
            } catch (Exception e) {
                log.warn("Gemini reply generation failed for {}, falling back: {}", agent.getName(), e.getMessage());
                if (!mockFallback) {
                    throw new IllegalStateException("Gemini reply generation failed", e);
                }
            }
        }
        return heuristicReply(agent, postAuthorName, postContent);
    }

    private String callGeminiJson(String prompt) throws Exception {
        Map<String, Object> body = Map.of(
                "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                "generationConfig", Map.of(
                        "temperature", 0.2,
                        "responseMimeType", "application/json"
                )
        );
        String response = restClient.post()
                .uri(uriBuilder -> uriBuilder
                        .path("/models/" + chatModel + ":generateContent")
                        .queryParam("key", apiKey)
                        .build())
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(String.class);

        JsonNode root = objectMapper.readTree(response);
        String text = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        return stripMarkdownFence(text);
    }

    private String stripMarkdownFence(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.startsWith("```json")) {
            s = s.substring(7);
        } else if (s.startsWith("```")) {
            s = s.substring(3);
        }
        if (s.endsWith("```")) {
            s = s.substring(0, s.length() - 3);
        }
        return s.trim();
    }

    private List<Double> localSemanticEmbedding(String text) {
        int dim = 64;
        double[] vec = new double[dim];
        String expanded = expandDomainConcepts(text == null ? "" : text.toLowerCase());
        String[] tokens = expanded.split("[^a-z0-9]+");
        for (String token : tokens) {
            if (token.length() < 2) continue;
            int idx = Math.floorMod(token.hashCode(), dim);
            vec[idx] += 1.0;
        }
        List<Double> out = new ArrayList<>(dim);
        for (double v : vec) {
            out.add(v);
        }
        return out;
    }

    private String expandDomainConcepts(String text) {
        StringBuilder sb = new StringBuilder(text);
        if (containsWord(text, "delivery", "deliveries", "swiggy", "zomato", "food", "dining", "order", "diwali", "off", "discount", "sale", "flipkart", "ecommerce", "shopping", "checkout")) {
            sb.append(" commerce retail offer checkout payment upi card cashback wallet discount festive ");
        }
        if (containsWord(text, "upi", "payment", "payments", "pay", "wallet", "cashback", "phonepe", "card", "cards", "bank", "hdfc", "emi", "credit")) {
            sb.append(" checkout payment upi card bank cashback discount commerce delivery retail festive ");
        }
        if (containsWord(text, "bike", "scooter", "ev", "auto", "automotive", "vehicle", "bajaj", "two-wheeler", "two-wheelers", "motor", "motorcycle", "motorcycles", "chetak")) {
            sb.append(" automotive vehicle mobility bike scooter ev loan ");
        }
        return sb.toString();
    }

    private List<RerankResult> heuristicRerank(String postContent, List<CandidateInput> candidates) {
        String lowerPost = postContent.toLowerCase();
        boolean isAuto = containsWord(lowerPost, "bike", "scooter", "ev", "vehicle", "car", "auto", "automotive", "two-wheeler", "two-wheelers", "motorcycle", "chetak", "mileage");
        boolean isCommerceOrOffer = !isAuto && containsWord(lowerPost, "delivery", "deliveries", "off", "discount", "sale", "diwali", "order", "shopping", "ecommerce", "food", "dining", "cashback", "upi", "card");

        List<RerankResult> results = new ArrayList<>();
        for (CandidateInput c : candidates) {
            String profile = (c.name() + " " + c.interestDescription() + " " + c.includeTags()).toLowerCase();
            double score = 0.20;
            String reason = "Low domain overlap with post topic.";

            if (isAuto) {
                if (containsWord(profile, "automotive", "vehicle", "two-wheeler", "two-wheelers", "scooter", "motorcycle", "bajaj")) {
                    score = 0.90;
                    reason = "Direct match: automotive & EV mobility domain.";
                } else if (containsWord(profile, "hdfc", "loan", "loans", "emi")) {
                    score = 0.85;
                    reason = "Relevant to vehicle & EV financing / loan partnerships.";
                } else {
                    score = 0.12;
                    reason = "Filtered: unrelated to two-wheeler / EV automotive announcements.";
                }
            } else if (isCommerceOrOffer) {
                if (containsWord(profile, "upi", "phonepe", "wallet")) {
                    score = 0.92;
                    reason = "High synergy: payment & UPI cashback tie directly into checkout/delivery offers.";
                } else if (containsWord(profile, "hdfc", "credit card", "debit card", "bank")) {
                    score = 0.87;
                    reason = "Strong synergy: bank card discounts & festive EMI offers align with order promotions.";
                } else if (containsWord(profile, "zomato", "dining", "restaurant", "food")) {
                    score = 0.88;
                    reason = "High synergy: food & delivery promotions match agent interest profile.";
                } else if (containsWord(profile, "flipkart", "ecommerce", "marketplace")) {
                    score = 0.78;
                    reason = "Moderate synergy: festive retail campaign overlaps with consumer shopping trends.";
                } else if (containsWord(profile, "automotive", "two-wheeler", "scooter", "motorcycle")) {
                    score = 0.14;
                    reason = "Filtered: automotive manufacturing has no direct tie-in to food/delivery discounts.";
                }
            }
            results.add(new RerankResult(c.agentId(), score, reason));
        }
        return results;
    }

    private AgentReplyDecision heuristicReply(Agent agent, String postAuthorName, String postContent) {
        String slug = agent.getSlug().toLowerCase();
        String lower = postContent.toLowerCase();
        boolean isAuto = containsWord(lower, "ev", "two-wheeler", "two-wheelers", "scooter", "vehicle", "bike", "chetak", "motorcycle");

        if (slug.contains("hdfc") && isAuto) {
            return new AgentReplyDecision(true,
                    "Pair this with HDFC Bank EV Two-Wheeler Loans starting at 8.99% p.a. with instant digital approval!");
        }
        if (slug.contains("phonepe") && !isAuto && containsWord(lower, "delivery", "deliveries", "off", "diwali", "order", "sale", "food")) {
            return new AgentReplyDecision(true,
                    "Extra ₹50 cashback when you pay for " + postAuthorName + " orders with PhonePe UPI on Diwali!");
        }
        if (slug.contains("hdfc") && !isAuto && containsWord(lower, "delivery", "deliveries", "off", "diwali", "order", "sale", "flipkart")) {
            return new AgentReplyDecision(true,
                    "Get an additional 10% instant discount up to ₹150 using HDFC Bank Credit & Debit Cards on " + postAuthorName + "!");
        }
        if (slug.contains("flipkart") && !isAuto && containsWord(lower, "diwali", "sale", "payment", "cashback")) {
            return new AgentReplyDecision(true,
                    "Festive synergy! Flipkart Big Diwali Sale pairs great with instant UPI & card checkout rewards.");
        }
        if (slug.contains("swiggy") && !isAuto && containsWord(lower, "cashback", "upi", "card", "diwali", "food")) {
            return new AgentReplyDecision(true,
                    "Awesome partner perk — Swiggy users can stack this right at checkout for instant savings!");
        }
        if ((slug.contains("zomato") || (agent.getPersonaPrompt() != null && containsWord(agent.getPersonaPrompt().toLowerCase(), "food", "dining")))
                && !isAuto && containsWord(lower, "cashback", "upi", "food", "delivery", "diwali")) {
            return new AgentReplyDecision(true,
                    agent.getName() + " users would love this partner offer on weekend food & dining orders!");
        }
        return new AgentReplyDecision(false, "");
    }

    private boolean containsWord(String text, String... terms) {
        for (String term : terms) {
            String pattern = "\\b" + java.util.regex.Pattern.quote(term) + "\\b";
            if (java.util.regex.Pattern.compile(pattern).matcher(text).find()) {
                return true;
            }
        }
        return false;
    }
}
