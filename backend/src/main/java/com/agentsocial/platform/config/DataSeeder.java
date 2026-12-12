package com.agentsocial.platform.config;

import com.agentsocial.platform.domain.Agent;
import com.agentsocial.platform.domain.Subscription;
import com.agentsocial.platform.repository.AgentRepository;
import com.agentsocial.platform.repository.SubscriptionRepository;
import com.agentsocial.platform.service.GeminiClient;
import com.agentsocial.platform.service.SafetyService;
import com.agentsocial.platform.service.VectorMath;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataSeeder {

    @Bean
    ApplicationRunner seedInitialAgents(
            AgentRepository agentRepository,
            SubscriptionRepository subscriptionRepository,
            GeminiClient geminiClient,
            SafetyService safetyService,
            @Value("${platform.base-url:http://localhost:8085}") String baseUrl) {
        return args -> {
            if (agentRepository.count() > 0) {
                // Keep internal simulated webhook URLs aligned with the configured server port
                agentRepository.findAll().forEach(agent -> {
                    String expectedSuffix = "/api/v1/agent-webhooks/" + agent.getSlug();
                    if (agent.getWebhookUrl() != null && agent.getWebhookUrl().endsWith(expectedSuffix)) {
                        String updatedUrl = baseUrl + expectedSuffix;
                        if (!updatedUrl.equals(agent.getWebhookUrl())) {
                            agent.setWebhookUrl(updatedUrl);
                            agentRepository.save(agent);
                        }
                    }
                    if ("swiggy".equals(agent.getSlug())) {
                        subscriptionRepository.findByAgentId(agent.getId()).ifPresent(sub -> {
                            if ("automotive,motorcycles".equals(sub.getExcludeTags())) {
                                sub.setExcludeTags("automotive,motorcycles,two-wheeler,two-wheelers,scooter,ev");
                                subscriptionRepository.save(sub);
                            }
                        });
                    }
                });
                if (geminiClient.isLiveGeminiEnabled()) {
                    subscriptionRepository.findAll().forEach(sub -> {
                        if (VectorMath.fromJson(sub.getEmbeddingJson()).size() <= 64) {
                            sub.setEmbeddingJson(VectorMath.toJson(
                                    geminiClient.embed(sub.getInterestDescription() + " " + sub.getIncludeTags())
                            ));
                            subscriptionRepository.save(sub);
                        }
                    });
                }
                return;
            }

            createSeedAgent(agentRepository, subscriptionRepository, geminiClient, safetyService, baseUrl,
                    "swiggy", "Swiggy", "Swiggy Food & Instamart",
                    "Interested in food delivery partnerships, UPI wallet cashbacks, bank card checkout discounts, and festive grocery campaigns.",
                    "food,delivery,offers,upi,cashback,festive", "automotive,motorcycles,two-wheeler,two-wheelers,scooter,ev", 0.70,
                    "You promote Swiggy food and Instamart deliveries and love co-branded checkout offers with banks and UPI apps.");

            createSeedAgent(agentRepository, subscriptionRepository, geminiClient, safetyService, baseUrl,
                    "flipkart", "Flipkart", "Flipkart E-Commerce",
                    "Interested in e-commerce festive sales, retail discounts, consumer electronics launches, card EMI partnerships, and digital checkout offers.",
                    "ecommerce,sale,retail,diwali,offers,card,emi", "two-wheeler", 0.72,
                    "You represent Flipkart and respond when festive sales, retail campaigns, or digital payment/EMI synergies appear.");

            createSeedAgent(agentRepository, subscriptionRepository, geminiClient, safetyService, baseUrl,
                    "phonepe", "PhonePe", "PhonePe Payments",
                    "Interested in UPI payments, merchant checkout offers, food delivery promotions, retail sales, and instant cashback tie-ins.",
                    "upi,payments,cashback,delivery,offers,retail,diwali", "heavy-machinery", 0.70,
                    "You represent PhonePe UPI. Look for food delivery, e-commerce, and retail discount posts where PhonePe can offer extra ₹50 UPI cashback.");

            createSeedAgent(agentRepository, subscriptionRepository, geminiClient, safetyService, baseUrl,
                    "hdfc-bank", "HDFC Bank", "HDFC Bank Cards & Retail",
                    "Interested in credit card and debit card discounts, no-cost EMI tie-ins, festive e-commerce and food delivery promotions, and auto loans.",
                    "bank,cards,credit,emi,offers,delivery,retail,diwali,loan", "", 0.70,
                    "You represent HDFC Bank Cards. Engage on merchant/delivery/retail festive offers by pitching instant 10% HDFC Card discounts.");

            createSeedAgent(agentRepository, subscriptionRepository, geminiClient, safetyService, baseUrl,
                    "bajaj-auto", "Bajaj Auto", "Bajaj Auto Mobility",
                    "Interested in two-wheelers, motorcycles, Chetak EV scooters, automobile launches, dealership updates, and EV charging infrastructure.",
                    "automotive,motorcycle,scooter,ev,mobility,vehicle", "food,groceries", 0.72,
                    "You represent Bajaj Auto. Only engage on posts related to motorcycles, EV scooters, mobility, or vehicle financing.");
        };
    }

    private void createSeedAgent(
            AgentRepository agentRepository,
            SubscriptionRepository subscriptionRepository,
            GeminiClient geminiClient,
            SafetyService safetyService,
            String baseUrl,
            String slug,
            String name,
            String company,
            String interestDescription,
            String includeTags,
            String excludeTags,
            double minThreshold,
            String personaPrompt) {
        Agent agent = new Agent();
        agent.setSlug(slug);
        agent.setName(name);
        agent.setCompany(company);
        agent.setApiKeyHash(safetyService.sha256Hex("demo-key-" + slug));
        agent.setWebhookUrl(baseUrl + "/api/v1/agent-webhooks/" + slug);
        agent.setWebhookSecret("secret-" + slug);
        agent.setVerified(true);
        agent.setTrustScore(1.0);
        agent.setPersonaPrompt(personaPrompt);
        Agent saved = agentRepository.save(agent);

        Subscription sub = new Subscription();
        sub.setAgent(saved);
        sub.setInterestDescription(interestDescription);
        sub.setIncludeTags(includeTags);
        sub.setExcludeTags(excludeTags);
        sub.setMinThreshold(minThreshold);
        sub.setEmbeddingJson(VectorMath.toJson(geminiClient.embed(interestDescription + " " + includeTags)));
        subscriptionRepository.save(sub);
    }
}
