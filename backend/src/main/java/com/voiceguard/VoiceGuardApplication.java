package com.voiceguard;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

import com.voiceguard.config.VoiceGuardProperties;

/**
 * Entry point for the VoiceGuard Spring Boot application.
 */
@SpringBootApplication
@EnableConfigurationProperties(VoiceGuardProperties.class)
public class VoiceGuardApplication {

    public static void main(String[] args) {
        SpringApplication.run(VoiceGuardApplication.class, args);
    }
}
