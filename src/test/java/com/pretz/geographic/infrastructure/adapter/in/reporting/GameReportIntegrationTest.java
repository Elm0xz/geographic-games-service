package com.pretz.geographic.infrastructure.adapter.in.reporting;

import com.pretz.geographic.application.domain.model.ScoringSystem;
import com.pretz.geographic.infrastructure.adapter.in.web.AbstractWebIntegrationTest;
import com.pretz.geographic.infrastructure.adapter.out.persistence.game.GameJpaEntity;
import com.pretz.geographic.infrastructure.adapter.out.persistence.game.GameJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.util.List;

import static com.pretz.geographic.TestTime.RANKING_ZONE;
import static org.assertj.core.api.Assertions.assertThat;

@WithMockUser(authorities = "REPORTS")
public class GameReportIntegrationTest extends AbstractWebIntegrationTest {

    private static final String ENDPOINT = "/api/reports/games";

    @Autowired
    private MockMvcTester mockMvc;

    @Autowired
    private GameJpaRepository gameJpaRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void truncateGames() {
        jdbcTemplate.execute("TRUNCATE TABLE game RESTART IDENTITY CASCADE");
    }

    @Test
    void shouldReturnActiveAndInactiveGamesSortedByName() {
        //given
        var inactiveMapster = new GameJpaEntity("Mapster", ScoringSystem.STANDARD, RANKING_ZONE);
        inactiveMapster.deactivate();
        gameJpaRepository.saveAll(List.of(
                new GameJpaEntity("WhenTaken", ScoringSystem.STANDARD, RANKING_ZONE),
                inactiveMapster,
                new GameJpaEntity("Geogrid", ScoringSystem.STANDARD, RANKING_ZONE)));

        //when, then
        assertThat(mockMvc.get().uri(ENDPOINT))
                .hasStatusOk()
                .bodyJson()
                .isStrictlyEqualTo("""
                        [
                          { "id": 3, "name": "Geogrid", "active": true },
                          { "id": 2, "name": "Mapster", "active": false },
                          { "id": 1, "name": "WhenTaken", "active": true }
                        ]
                        """);
    }

    @Test
    void shouldReturnEmptyListWhenNoGamesExist() {

        assertThat(mockMvc.get().uri(ENDPOINT))
                .hasStatusOk()
                .bodyJson()
                .isStrictlyEqualTo("[]");
    }
}
