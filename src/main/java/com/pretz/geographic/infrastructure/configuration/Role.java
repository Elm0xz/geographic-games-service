package com.pretz.geographic.infrastructure.configuration;

import java.util.Set;

import static com.pretz.geographic.infrastructure.configuration.Permission.RANKINGS;
import static com.pretz.geographic.infrastructure.configuration.Permission.REPORTS;
import static com.pretz.geographic.infrastructure.configuration.Permission.SETUP;

/**
 * Roles assignable to users. Each role lists all its permissions explicitly; roles don't inherit from each other.
 */
public enum Role {

    REPORTING(REPORTS),
    RANKING(RANKINGS),
    ADMIN(REPORTS, RANKINGS, SETUP);

    private final Set<Permission> permissions;

    Role(Permission... permissions) {
        this.permissions = Set.of(permissions);
    }

    /**
     * Returns the permissions to grant to a user with this role as their authorities.
     */
    public Set<Permission> permissions() {
        return permissions;
    }
}
