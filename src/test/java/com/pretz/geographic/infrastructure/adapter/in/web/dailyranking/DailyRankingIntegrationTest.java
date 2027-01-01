package com.pretz.geographic.infrastructure.adapter.in.web.dailyranking;

import com.pretz.geographic.application.domain.model.DailyEntry;
import com.pretz.geographic.application.domain.model.Game;
import com.pretz.geographic.application.domain.model.Player;
import com.pretz.geographic.application.domain.model.ScoringSystem;
import com.pretz.geographic.infrastructure.adapter.in.web.AbstractWebIntegrationTest;
import com.pretz.geographic.infrastructure.adapter.out.persistence.dailyentry.DailyEntryJpaEntity;
import com.pretz.geographic.infrastructure.adapter.out.persistence.dailyentry.DailyEntryJpaRepository;
import com.pretz.geographic.infrastructure.adapter.out.persistence.game.GameJpaEntity;
import com.pretz.geographic.infrastructure.adapter.out.persistence.game.GameJpaRepository;
import com.pretz.geographic.infrastructure.adapter.out.persistence.player.PlayerJpaEntity;
import com.pretz.geographic.infrastructure.adapter.out.persistence.player.PlayerJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static com.pretz.geographic.TestTime.RANKING_ZONE;
import static com.pretz.geographic.TestTime.TODAY;
import static org.assertj.core.api.Assertions.assertThat;

@WithMockUser(authorities = "RANKINGS")
public class DailyRankingIntegrationTest extends AbstractWebIntegrationTest {

    private static final Instant SUBMITTED_AT = Instant.parse("2026-04-04T10:00:00Z");
    private static final String ENDPOINT = "/api/daily-ranking";

    @Autowired
    private MockMvcTester mockMvc;

    @Autowired
    private DailyEntryJpaRepository dailyEntryJpaRepository;

    @Autowired
    private GameJpaRepository gameJpaRepository;

    @Autowired
    private PlayerJpaRepository playerJpaRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final Game game1 = new Game(null, "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
    private final Game game2 = new Game(null, "WhenTaken", ScoringSystem.STANDARD, RANKING_ZONE, true);
    private final Player player1 = new Player(null, "Andrzej");
    private final Player player2 = new Player(null, "Ferdynand");
    private final DailyEntry dailyEntry1 = new DailyEntry(null, game1, LocalDate.of(2026, 4, 4), player1, 836, SUBMITTED_AT);
    private final DailyEntry dailyEntry2 = new DailyEntry(null, game1, LocalDate.of(2026, 4, 4), player2, 911, SUBMITTED_AT);
    private final DailyEntry dailyEntry3 = new DailyEntry(null, game2, LocalDate.of(2026, 4, 4), player1, 777, SUBMITTED_AT);
    private final DailyEntry dailyEntry4 = new DailyEntry(null, game2, LocalDate.of(2026, 4, 4), player2, 734, SUBMITTED_AT);

    @BeforeEach
    void initEntities() {
        jdbcTemplate.execute("TRUNCATE TABLE daily_entry, game, player RESTART IDENTITY CASCADE");
        var savedGames = gameJpaRepository.saveAll(List.of(
                new GameJpaEntity(game1.name(), game1.scoringSystem(), game1.resetTimezone()),
                new GameJpaEntity(game2.name(), game2.scoringSystem(), game2.resetTimezone())));
        var savedPlayers = playerJpaRepository.saveAll(List.of(
                new PlayerJpaEntity(player1.name()),
                new PlayerJpaEntity(player2.name())));
        dailyEntryJpaRepository.saveAll(List.of(
                new DailyEntryJpaEntity(savedGames.getFirst(), savedPlayers.getFirst(), dailyEntry1.date(), dailyEntry1.points(), dailyEntry1.submittedAt()),
                new DailyEntryJpaEntity(savedGames.getFirst(), savedPlayers.get(1), dailyEntry2.date(), dailyEntry2.points(), dailyEntry2.submittedAt()),
                new DailyEntryJpaEntity(savedGames.get(1), savedPlayers.getFirst(), dailyEntry3.date(), dailyEntry3.points(), dailyEntry3.submittedAt()),
                new DailyEntryJpaEntity(savedGames.get(1), savedPlayers.get(1), dailyEntry4.date(), dailyEntry4.points(), dailyEntry4.submittedAt())
        ));
    }

    @Test
    void shouldReturnOkForValidGetDailyRankingRequest() {

        assertThat(mockMvc.get().uri(ENDPOINT).param("date", "2026-04-04"))
                .hasStatusOk()
                .bodyJson()
                .isEqualTo("""
                        [
                          {
                            "game": { "id": 1, "name": "Mapster" },
                            "date": "2026-04-04",
                            "entries": [
                              { "id": 2, "player": { "id": 2, "name": "Ferdynand" }, "points": 911 },
                              { "id": 1, "player": { "id": 1, "name": "Andrzej" },   "points": 836 }
                            ]
                          },
                          {
                            "game": { "id": 2, "name": "WhenTaken" },
                            "date": "2026-04-04",
                            "entries": [
                              { "id": 3, "player": { "id": 1, "name": "Andrzej" },   "points": 777 },
                              { "id": 4, "player": { "id": 2, "name": "Ferdynand" }, "points": 734 }
                            ]
                          }
                        ]
                        """);
    }

    @Test
    void shouldExcludeInactiveGameFromDailyRanking() {
        //given
        jdbcTemplate.update("UPDATE game SET active = false WHERE name = ?", game2.name());

        //when, then
        assertThat(mockMvc.get().uri(ENDPOINT).param("date", "2026-04-04"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$[*].game.name").asArray().containsExactly("Mapster");
    }

    @Test
    void shouldReturnBadRequestWithRetryTimeOnCurrentDate() {

        assertThat(mockMvc.get().uri(ENDPOINT).param("date", TODAY.toString()))
                .hasFailed()
                .hasStatus(400)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).isEqualTo("INVALID_DATE"))
                .hasPathSatisfying("$.message", message -> assertThat(message).isEqualTo(
                        "Results of 2026-08-12 are not ready yet, please try again from 2026-08-13T08:00+02:00"));
    }

    @Test
    void shouldReturnBadRequestOnFutureDate() {

        assertThat(mockMvc.get().uri(ENDPOINT).param("date", TODAY.plusDays(4).toString()))
                .hasFailed()
                .hasStatus(400)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).isEqualTo("INVALID_DATE"))
                .hasPathSatisfying("$.message", message -> assertThat(message).isEqualTo("Results of 2026-08-16 are not ready yet"));
    }

    @ParameterizedTest
    @MethodSource("syntacticallyInvalidRequests")
    void shouldReturnBadRequestForSyntacticallyInvalidRequest(String date) {

        assertThat(mockMvc.get().uri(ENDPOINT).param("date", date))
                .hasFailed()
                .hasStatus(400)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).isEqualTo("MALFORMED_REQUEST"));
    }

    @Test
    void shouldReturnBadRequestWhenDateParameterIsMissing() {

        assertThat(mockMvc.get().uri(ENDPOINT))
                .hasFailed()
                .hasStatus(400)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).isEqualTo("MALFORMED_REQUEST"));
    }

    public static Stream<Arguments> syntacticallyInvalidRequests() {
        return Stream.of(
                Arguments.of("not-a-date"),
                Arguments.of("29-07-2026"),
                Arguments.of("20260729")
        );
    }
}
