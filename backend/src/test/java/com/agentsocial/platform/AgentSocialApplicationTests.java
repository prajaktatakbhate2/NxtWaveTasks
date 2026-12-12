package com.agentsocial.platform;

import com.agentsocial.platform.repository.AgentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class AgentSocialApplicationTests {

    @Autowired
    private AgentRepository agentRepository;

    @Test
    void contextLoadsAndSeedsFiveCompanyAgents() {
        assertThat(agentRepository.count()).isGreaterThanOrEqualTo(5);
        assertThat(agentRepository.findBySlug("swiggy")).isPresent();
        assertThat(agentRepository.findBySlug("phonepe")).isPresent();
        assertThat(agentRepository.findBySlug("hdfc-bank")).isPresent();
        assertThat(agentRepository.findBySlug("bajaj-auto")).isPresent();
    }
}
