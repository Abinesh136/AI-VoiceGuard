package com.voiceguard.config;

import java.util.List;
import java.util.UUID;

import jakarta.servlet.DispatcherType;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Spring Security configuration enforcing HTTP Basic Auth, CORS, and
 * role-based access control for ADMIN and ANALYST roles.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

    private final VoiceGuardProperties properties;

    public SecurityConfig(VoiceGuardProperties properties) {
        this.properties = properties;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ASYNC, DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/actuator/health", "/actuator/info", "/api/system/health", "/api/stream/**", "/error").permitAll()
                .requestMatchers("/api/simulation/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/calls/import/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.PUT, "/api/calls/**").hasRole("ADMIN")
                .requestMatchers("/api/auth/me").hasAnyRole("ADMIN", "ANALYST")
                .requestMatchers("/api/**").hasAnyRole("ADMIN", "ANALYST")
                .anyRequest().authenticated()
            )
            .httpBasic(Customizer.withDefaults());

        return http.build();
    }

    @Bean
    public UserDetailsService userDetailsService(PasswordEncoder passwordEncoder) {
        VoiceGuardProperties.Security sec = properties.getSecurity();

        String adminPass = resolvePassword("ADMIN", sec.getAdminUsername(), sec.getAdminPassword());
        String analystPass = resolvePassword("ANALYST", sec.getAnalystUsername(), sec.getAnalystPassword());

        UserDetails admin = User.builder()
                .username(sec.getAdminUsername())
                .password(passwordEncoder.encode(adminPass))
                .roles("ADMIN", "ANALYST")
                .build();

        UserDetails analyst = User.builder()
                .username(sec.getAnalystUsername())
                .password(passwordEncoder.encode(analystPass))
                .roles("ANALYST")
                .build();

        return new InMemoryUserDetailsManager(admin, analyst);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(properties.getSecurity().getCorsAllowedOrigins());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-Requested-With"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    private String resolvePassword(String role, String username, String configuredPassword) {
        if (configuredPassword != null && !configuredPassword.isBlank()) {
            return configuredPassword;
        }
        String generated = UUID.randomUUID().toString();
        log.warn("No {}_PASSWORD env var configured for user '{}'. Generated temporary runtime password: {}",
                role, username, generated);
        return generated;
    }
}
