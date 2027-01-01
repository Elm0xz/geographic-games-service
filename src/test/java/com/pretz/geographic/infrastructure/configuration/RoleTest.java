package com.pretz.geographic.infrastructure.configuration;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Set;
import java.util.stream.Stream;

import static com.pretz.geographic.infrastructure.configuration.Permission.RANKINGS;
import static com.pretz.geographic.infrastructure.configuration.Permission.REPORTS;
import static com.pretz.geographic.infrastructure.configuration.Permission.SETUP;
import static org.assertj.core.api.Assertions.assertThat;

class RoleTest {

    static Stream<Arguments> rolesWithPermissions() {
        return Stream.of(
                Arguments.of(Role.REPORTING, Set.of(REPORTS)),
                Arguments.of(Role.RANKING, Set.of(RANKINGS)),
                Arguments.of(Role.ADMIN, Set.of(REPORTS, RANKINGS, SETUP)));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("rolesWithPermissions")
    void shouldGrantOnlyPermissionsOfRole(Role role, Set<Permission> expected) {

        assertThat(role.permissions()).isEqualTo(expected);
    }
}
