package com.pretz.geographic.infrastructure.configuration;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

import static com.pretz.geographic.infrastructure.configuration.Permission.RANKINGS;
import static com.pretz.geographic.infrastructure.configuration.Permission.REPORTS;
import static com.pretz.geographic.infrastructure.configuration.Permission.SETUP;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;

/**
 * Central authorization rules. Endpoints require a {@link Permission}, which users get through their {@link Role}.
 * Users are authenticated with HTTP Basic for now.
 */
//TODO replace HTTP Basic with OAuth2 resource server (JWT) once the identity provider is chosen
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .httpBasic(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(POST, "/api/games", "/api/games/*/deactivation", "/api/players")
                        .hasAuthority(SETUP.getAuthority())
                        .requestMatchers(GET, "/api/reports/**").hasAuthority(REPORTS.getAuthority())
                        .requestMatchers(POST, "/api/daily-entries").hasAuthority(RANKINGS.getAuthority())
                        .requestMatchers(GET, "/api/**").hasAuthority(RANKINGS.getAuthority())
                        .anyRequest().denyAll())
                .build();
    }
}
