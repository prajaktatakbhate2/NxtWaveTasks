package com.agentsocial.platform;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableAsync
@EnableScheduling
public class AgentSocialApplication {

    public static void main(String[] args) {
        SpringApplication.run(AgentSocialApplication.class, args);
    }
}
