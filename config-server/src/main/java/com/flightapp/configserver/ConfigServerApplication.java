package com.flightapp.configserver;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;

@SpringBootApplication
@EnableConfigServer
public class ConfigServerApplication {

    private final Environment env;

    public ConfigServerApplication(Environment env) {
        this.env = env;
    }

    public static void main(String[] args) {
        SpringApplication.run(ConfigServerApplication.class, args);
    }

    @EventListener
    public void onStartup(ContextRefreshedEvent event) {
        System.out.println("🔥 ACTIVE PROFILES: " + String.join(",", env.getActiveProfiles()));
        System.out.println("🔥 GIT URI: " + env.getProperty("spring.cloud.config.server.git.uri"));
    }
}

