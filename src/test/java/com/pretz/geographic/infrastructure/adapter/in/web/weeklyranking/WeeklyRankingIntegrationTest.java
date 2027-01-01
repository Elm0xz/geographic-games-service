package com.pretz.geographic.infrastructure.adapter.in.web.weeklyranking;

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
import org.junit.jupiter.params.provider.CsvSource;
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
import static java.time.ZoneOffset.UTC;
import static org.assertj.core.api.Assertions.assertThat;

@WithMockUser(authorities = "RANKINGS")
public class WeeklyRankingIntegrationTest extends AbstractWebIntegrationTest {

    private static final String ENDPOINT = "/api/weekly-ranking";

    // Week 2 of 2025: Mon 2025-01-06 to Sun 2025-01-12
    private static final String PAST_YEAR = "2025";
    private static final String PAST_WEEK = "2";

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
    private final Player player1 = new Player(null, "Andrzej");
    private final Player player2 = new Player(null, "Ferdynand");

    @BeforeEach
    void initEntities() {
        jdbcTemplate.execute("TRUNCATE TABLE weekly_ranking, daily_entry, game, player RESTART IDENTITY CASCADE");
        var savedGames = gameJpaRepository.saveAll(List.of(
                new GameJpaEntity(game1.name(), game1.scoringSystem(), game1.resetTimezone())));
        var savedPlayers = playerJpaRepository.saveAll(List.of(
                new PlayerJpaEntity(player1.name()),
                new PlayerJpaEntity(player2.name())));
        var date1 = LocalDate.of(2025, 1, 6);
        var date2 = LocalDate.of(2025, 1, 7);
        dailyEntryJpaRepository.saveAll(List.of(
                new DailyEntryJpaEntity(savedGames.getFirst(), savedPlayers.getFirst(), date1, 900, date1.atStartOfDay().toInstant(UTC)),
                new DailyEntryJpaEntity(savedGames.getFirst(), savedPlayers.get(1), date1, 850, date1.atStartOfDay().toInstant(UTC)),
                new DailyEntryJpaEntity(savedGames.getFirst(), savedPlayers.getFirst(), date2, 920, date2.atStartOfDay().toInstant(UTC)),
                new DailyEntryJpaEntity(savedGames.getFirst(), savedPlayers.get(1), date2, 870, date2.atStartOfDay().toInstant(UTC))
        ));
    }

    @Test
    void shouldReturnOkWithCorrectBodyForValidWeeklyRankingRequest() {

        assertThat(mockMvc.get().uri(ENDPOINT)
                .param("year", PAST_YEAR)
                .param("week", PAST_WEEK))
                .hasStatusOk()
                .bodyJson()
                .isEqualTo("""
                        {
                          "week": { "year": 2025, "week": 2 },
                          "weeklyRankings": [
                            {
                              "game": { "id": 1, "name": "Mapster" },
                              "playerResults": [
                                { "player": { "id": 1, "name": "Andrzej" },   "wins": 2, "points": 1820.0 },
                                { "player": { "id": 2, "name": "Ferdynand" }, "wins": 0, "points": 1720.0 }
                              ]
                            }
                          ]
                        }
                        """);
    }

    @Test
    void shouldNotCalculateRankingOfInactiveGame() {
        //given
        jdbcTemplate.update("UPDATE game SET active = false WHERE name = ?", game1.name());

        //when, then
        assertThat(mockMvc.get().uri(ENDPOINT)
                .param("year", PAST_YEAR)
                .param("week", PAST_WEEK))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.weeklyRankings").asArray().isEmpty();
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM weekly_ranking", Integer.class)).isZero();
    }

    @Test
    void shouldReturnBadRequestWithRetryTimeOnCurrentWeek() {

        assertThat(mockMvc.get().uri(ENDPOINT)
                .param("year", "2026")
                .param("week", "33"))
                .hasFailed()
                .hasStatus(400)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).isEqualTo("INVALID_DATE"))
                .hasPathSatisfying("$.message", message -> assertThat(message).isEqualTo(
                        "Week 2026-W33 is not yet allowed to be closed, please try again from 2026-08-17T08:00+02:00"));
    }

    @ParameterizedTest
    @CsvSource({
            "2026, 34, 2026-W34",
            "2027, 1, 2027-W01"
    })
    void shouldReturnBadRequestOnFutureWeek(String year, String week, String expectedWeek) {

        assertThat(mockMvc.get().uri(ENDPOINT)
                .param("year", year)
                .param("week", week))
                .hasFailed()
                .hasStatus(400)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).isEqualTo("INVALID_DATE"))
                .hasPathSatisfying("$.message", message -> assertThat(message).isEqualTo(
                        "Week " + expectedWeek + " is not yet allowed to be closed"));
    }

    @ParameterizedTest
    @CsvSource({
            "2025, 54",
            "2025, -1"
    })
    void shouldReturnBadRequestOnNonExistentWeek(String year, String week) {

        assertThat(mockMvc.get().uri(ENDPOINT)
                .param("year", year)
                .param("week", week))
                .hasFailed()
                .hasStatus(400)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).isEqualTo("INVALID_DATE"))
                .hasPathSatisfying("$.message", message -> assertThat(message).isEqualTo("Invalid week number: " + week));
    }

    @ParameterizedTest
    @MethodSource("malformedRequests")
    void shouldReturnBadRequestForMalformedParameters(String year, String week) {

        assertThat(mockMvc.get().uri(ENDPOINT)
                .param("year", year)
                .param("week", week))
                .hasFailed()
                .hasStatus(400)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).isEqualTo("MALFORMED_REQUEST"));
    }

    @Test
    void shouldReturnBadRequestWhenYearParameterIsMissing() {

        assertThat(mockMvc.get().uri(ENDPOINT)
                .param("week", PAST_WEEK))
                .hasFailed()
                .hasStatus(400)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).isEqualTo("MALFORMED_REQUEST"));
    }

    @Test
    void shouldReturnBadRequestWhenWeekParameterIsMissing() {

        assertThat(mockMvc.get().uri(ENDPOINT)
                .param("year", PAST_YEAR))
                .hasFailed()
                .hasStatus(400)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).isEqualTo("MALFORMED_REQUEST"));
    }

    public static Stream<Arguments> malformedRequests() {
        return Stream.of(
                Arguments.of("not-a-year", "1"),
                Arguments.of("2025", "not-a-week")
        );
    }
}