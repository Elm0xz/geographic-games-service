package com.pretz.geographic.infrastructure.configuration;

import org.springframework.security.core.GrantedAuthority;

/**
 * Permissions checked by the endpoint rules. They are granted to users through a {@link Role}.
 */
public enum Permission implements GrantedAuthority {

    /** Reading reports. */
    REPORTS,
    /** Submitting daily entries and reading rankings together with the games and players they refer to. */
    RANKINGS,
    /** Creating games and players, deactivating games. */
    SETUP;

    @Override
    public String getAuthority() {
        return name();
    }
}
