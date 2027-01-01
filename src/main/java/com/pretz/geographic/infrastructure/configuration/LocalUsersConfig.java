package com.pretz.geographic.infrastructure.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;

/**
 * Hardcoded users for local deployments and manual testing (username = password).
 */
@Configuration
@Profile("local")
public class LocalUsersConfig {

    @Bean
    UserDetailsService localUsers() {
        return new InMemoryUserDetailsManager(
                user("admin", Role.ADMIN),
                user("ranking", Role.RANKING),
                user("reporting", Role.REPORTING));
    }

    private static UserDetails user(String username, Role role) {
        return User.withUsername(username)
                .password("{noop}" + username)
                .authorities(role.permissions())
                .build();
    }
}
