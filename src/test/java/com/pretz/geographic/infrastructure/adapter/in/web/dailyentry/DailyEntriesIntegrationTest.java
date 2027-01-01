package com.pretz.geographic.infrastructure.adapter.in.web.dailyentry;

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
import com.pretz.geographic.infrastructure.adapter.out.persistence.weeklyranking.WeeklyRankingJpaEntity;
import com.pretz.geographic.infrastructure.adapter.out.persistence.weeklyranking.WeeklyRankingJpaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.util.List;
import java.util.stream.Stream;

import static com.pretz.geographic.TestTime.RANKING_ZONE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WithMockUser(authorities = "RANKINGS")
class DailyEntriesIntegrationTest extends AbstractWebIntegrationTest {

    private static final String ENDPOINT = "/api/daily-entries";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private GameJpaRepository gameJpaRepository;

    @Autowired
    private PlayerJpaRepository playerJpaRepository;

    @Autowired
    private DailyEntryJpaRepository dailyEntryJpaRepository;

    @Autowired
    private WeeklyRankingJpaRepository weeklyRankingJpaRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final Game game = new Game(null, "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
    private final Player player = new Player(null, "Player1");
    private final Player player2 = new Player(null, "Player2");

    private GameJpaEntity savedGame;
    private PlayerJpaEntity savedPlayer;

    @BeforeEach
    void initEntities() {
        jdbcTemplate.execute("TRUNCATE TABLE daily_entry, game, player RESTART IDENTITY CASCADE");
        savedGame = gameJpaRepository.save(new GameJpaEntity(game.name(), game.scoringSystem(), game.resetTimezone()));
        savedPlayer = playerJpaRepository.save(new PlayerJpaEntity(player.name()));
        playerJpaRepository.save(new PlayerJpaEntity(player2.name()));
    }

    @ParameterizedTest
    @MethodSource("structurallyInvalidEntries")
    void shouldReturnBadRequestAndSaveNothingWhenAnyEntryIsStructurallyInvalid(String invalidEntry, String errorCode) throws Exception {

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchJson(
                                entryJson(1, "Mapster", 1, "Player1", "2026-07-29", 990, "2026-07-29T10:00:00Z"),
                                invalidEntry)))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.code").value(errorCode));

        assertThat(dailyEntryJpaRepository.findAll()).isEmpty();
    }

    @ParameterizedTest
    @MethodSource("invalidBatchBodies")
    void shouldReturnBadRequestForMissingOrEmptyEntryList(String invalidBody) throws Exception {

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith("application/json"))
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @ParameterizedTest
    @MethodSource("entriesWithUnknownReferences")
    void shouldReturnFailureForEntryWithUnknownReference(String entry, String failureCode) throws Exception {

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchJson(entry)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successes", hasSize(0)))
                .andExpect(jsonPath("$.failures", hasSize(1)))
                .andExpect(jsonPath("$.failures[0].failureCodes", contains(failureCode)));

        assertThat(dailyEntryJpaRepository.findAll()).isEmpty();
    }

    @Test
    void shouldReturnInactiveGameFailureForEntryOfInactiveGame() throws Exception {
        //given
        savedGame.deactivate();
        gameJpaRepository.save(savedGame);

        //when, then
        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchJson(
                                entryJson(1, "Mapster", 1, "Player1", "2026-07-29", 990, "2026-07-29T10:00:00Z"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successes", hasSize(0)))
                .andExpect(jsonPath("$.failures", hasSize(1)))
                .andExpect(jsonPath("$.failures[0].failureCodes", contains("INACTIVE_GAME")));

        assertThat(dailyEntryJpaRepository.findAll()).isEmpty();
    }

    @Test
    void shouldReturnOkWithNewEntriesForValidBatchRequest() throws Exception {

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchJson(
                                entryJson(1, "Mapster", 1, "Player1", "2026-07-29", 990, "2026-07-29T10:00:00Z"),
                                entryJson(1, "Mapster", 2, "Player2", "2026-07-29", 950, "2026-07-29T11:00:00Z"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successes", hasSize(2)))
                .andExpect(jsonPath("$.successes[*].player.name", contains("Player1", "Player2")))
                .andExpect(jsonPath("$.successes[*].points", contains(990, 950)))
                .andExpect(jsonPath("$.successes[*].submittedAt",
                        contains("2026-07-29T10:00:00Z", "2026-07-29T11:00:00Z")))
                .andExpect(jsonPath("$.successes[*].successCode", contains("NEW", "NEW")))
                .andExpect(jsonPath("$.failures", hasSize(0)));

        assertThat(dailyEntryJpaRepository.findAll())
                .extracting(DailyEntryJpaEntity::getPoints)
                .containsExactlyInAnyOrder(990, 950);
    }

    @Test
    void shouldSaveOnlyEarliestOfDuplicatedEntriesInBatch() throws Exception {

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchJson(
                                entryJson(1, "Mapster", 1, "Player1", "2026-07-29", 900, "2026-07-29T18:00:00Z"),
                                entryJson(1, "Mapster", 1, "Player1", "2026-07-29", 990, "2026-07-29T08:00:00Z"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successes", hasSize(1)))
                .andExpect(jsonPath("$.successes[0].points").value(990))
                .andExpect(jsonPath("$.successes[0].submittedAt").value("2026-07-29T08:00:00Z"))
                .andExpect(jsonPath("$.successes[0].successCode").value("NEW"))
                .andExpect(jsonPath("$.failures", hasSize(1)))
                .andExpect(jsonPath("$.failures[0].points").value(900))
                .andExpect(jsonPath("$.failures[0].submittedAt").value("2026-07-29T18:00:00Z"))
                .andExpect(jsonPath("$.failures[0].failureCodes", contains("SUPERSEDED")));

        var entries = dailyEntryJpaRepository.findAll();
        assertThat(entries).hasSize(1);
        assertThat(entries.getFirst().getPoints()).isEqualTo(990);
        assertThat(entries.getFirst().getSubmittedAt()).isEqualTo(Instant.parse("2026-07-29T08:00:00Z"));
    }

    @Test
    void shouldCorrectPersistedEntryWhenBatchEntryWasSubmittedEarlier() throws Exception {

        var date = LocalDate.of(2026, 7, 29);
        var persisted = dailyEntryJpaRepository.save(
                new DailyEntryJpaEntity(savedGame, savedPlayer, date, 800, Instant.parse("2026-07-29T12:00:00Z")));

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchJson(
                                entryJson(1, "Mapster", 1, "Player1", "2026-07-29", 990, "2026-07-29T08:00:00Z"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successes", hasSize(1)))
                .andExpect(jsonPath("$.successes[0].id").value(persisted.getId()))
                .andExpect(jsonPath("$.successes[0].points").value(990))
                .andExpect(jsonPath("$.successes[0].submittedAt").value("2026-07-29T08:00:00Z"))
                .andExpect(jsonPath("$.successes[0].successCode").value("CORRECTED"))
                .andExpect(jsonPath("$.failures", hasSize(0)));

        var entries = dailyEntryJpaRepository.findAll();
        assertThat(entries).hasSize(1);
        assertThat(entries.getFirst().getId()).isEqualTo(persisted.getId());
        assertThat(entries.getFirst().getPoints()).isEqualTo(990);
        assertThat(entries.getFirst().getSubmittedAt()).isEqualTo(Instant.parse("2026-07-29T08:00:00Z"));
    }

    @Test
    void shouldSupersedeBatchEntryWhenPersistedEntryWasSubmittedEarlier() throws Exception {

        var date = LocalDate.of(2026, 7, 29);
        dailyEntryJpaRepository.save(
                new DailyEntryJpaEntity(savedGame, savedPlayer, date, 800, Instant.parse("2026-07-29T08:00:00Z")));

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchJson(
                                entryJson(1, "Mapster", 1, "Player1", "2026-07-29", 990, "2026-07-29T12:00:00Z"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successes", hasSize(0)))
                .andExpect(jsonPath("$.failures", hasSize(1)))
                .andExpect(jsonPath("$.failures[0].failureCodes", contains("SUPERSEDED")));

        var entries = dailyEntryJpaRepository.findAll();
        assertThat(entries).hasSize(1);
        assertThat(entries.getFirst().getPoints()).isEqualTo(800);
    }

    @Test
    void shouldSaveValidEntriesAndReturnFailuresForInvalidOnesInBatch() throws Exception {

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchJson(
                                entryJson(1, "Mapster", 1, "Player1", "2026-07-29", 990, "2026-07-29T10:00:00Z"),
                                entryJson(999, "Unknown", 1, "Player1", "2026-07-29", 950, "2026-07-29T10:00:00Z"),
                                entryJson(1, "Mapster", 999, "Unknown", "2026-07-29", 940, "2026-07-29T10:00:00Z"),
                                entryJson(1, "Mapster", 2, "Player2", "2026-07-29", 930, "2026-07-28T10:00:00Z"),
                                entryJson(1, "Mapster", 2, "Player2", "2026-08-12", 920, "2026-08-12T10:00:01Z"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successes", hasSize(1)))
                .andExpect(jsonPath("$.successes[0].points").value(990))
                .andExpect(jsonPath("$.failures", hasSize(4)))
                // failures are matched by entry (points), not by position: request order is not part of the contract
                .andExpect(jsonPath(failureCodesOfEntryWithPoints(950), contains(List.of("UNKNOWN_GAME"))))
                .andExpect(jsonPath(failureCodesOfEntryWithPoints(940), contains(List.of("UNKNOWN_PLAYER"))))
                .andExpect(jsonPath(failureCodesOfEntryWithPoints(930), contains(List.of("PREMATURE_SUBMISSION"))))
                .andExpect(jsonPath(failureCodesOfEntryWithPoints(920), contains(List.of("FUTURE_SUBMISSION"))));

        assertThat(dailyEntryJpaRepository.findAll())
                .extracting(DailyEntryJpaEntity::getPoints)
                .containsExactly(990);
    }

    @Test
    void shouldReturnWeekClosedFailureForEntryInAlreadyCalculatedWeek() throws Exception {

        var closedWeekDate = LocalDate.of(2026, 7, 29);
        weeklyRankingJpaRepository.save(new WeeklyRankingJpaEntity(savedGame,
                closedWeekDate.get(IsoFields.WEEK_BASED_YEAR),
                closedWeekDate.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR),
                List.of()));

        mockMvc.perform(post(ENDPOINT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchJson(
                                entryJson(1, "Mapster", 1, "Player1", "2026-07-29", 990, "2026-07-29T10:00:00Z"),
                                entryJson(1, "Mapster", 1, "Player1", "2026-08-05", 950, "2026-08-05T10:00:00Z"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.successes", hasSize(1)))
                .andExpect(jsonPath("$.successes[0].date").value("2026-08-05"))
                .andExpect(jsonPath("$.failures", hasSize(1)))
                .andExpect(jsonPath("$.failures[0].date").value("2026-07-29"))
                .andExpect(jsonPath("$.failures[0].failureCodes", contains("WEEK_CLOSED")));

        assertThat(dailyEntryJpaRepository.findAll())
                .extracting(DailyEntryJpaEntity::getEntryDate)
                .containsExactly(LocalDate.of(2026, 8, 5));
    }

    private static String failureCodesOfEntryWithPoints(int points) {
        return "$.failures[?(@.points == %d)].failureCodes".formatted(points);
    }

    private static String batchJson(String... entries) {
        return """
                {
                  "dailyEntries": [%s]
                }
                """.formatted(String.join(",", entries));
    }

    private static String entryJson(long gameId, String gameName, long playerId, String playerName,
                                    String date, int points, String submittedAt) {
        return """
                {
                  "game": {
                    "id": %d,
                    "name": "%s"
                  },
                  "player": {
                    "id": %d,
                    "name": "%s"
                  },
                  "date": "%s",
                  "points": %d,
                  "submittedAt": "%s"
                }
                """.formatted(gameId, gameName, playerId, playerName, date, points, submittedAt);
    }

    private static Stream<Arguments> structurallyInvalidEntries() {
        return Stream.of(
                Arguments.of("""
                        {
                          "player": {
                            "id": 1,
                            "name": "Player1"
                          },
                          "date": "2026-07-29",
                          "points": 990,
                          "submittedAt": "2026-07-29T00:00:00Z"
                        }
                        """, "VALIDATION_ERROR"),
                Arguments.of("""
                        {
                          "game": {
                            "id": 1,
                            "name": "Mapster"
                          },
                          "date": "2026-07-29",
                          "points": 990,
                          "submittedAt": "2026-07-29T00:00:00Z"
                        }
                        """, "VALIDATION_ERROR"),
                Arguments.of("""
                        {
                          "game": {
                            "id": 1,
                            "name": "Mapster"
                          },
                          "player": {
                            "id": 1,
                            "name": "Player1"
                          },
                          "points": 990,
                          "submittedAt": "2026-07-29T00:00:00Z"
                        }
                        """, "VALIDATION_ERROR"),
                Arguments.of("""
                        {
                          "game": {
                            "id": 1,
                            "name": "Mapster"
                          },
                          "player": {
                            "id": 1,
                            "name": "Player1"
                          },
                          "date": "2026-07-29",
                          "points": 990
                        }
                        """, "VALIDATION_ERROR"),
                Arguments.of("""
                        {
                          "game": {
                            "id": "not-a-number",
                            "name": "Mapster"
                          },
                          "player": {
                            "id": 1,
                            "name": "Player1"
                          },
                          "date": "2026-07-29",
                          "points": 990,
                          "submittedAt": "2026-07-29T00:00:00Z"
                        }
                        """, "MALFORMED_REQUEST"),
                Arguments.of("""
                        {
                          "game": {
                            "id": 1,
                            "name": "Mapster"
                          },
                          "player": {
                            "id": "not-a-number",
                            "name": "Player1"
                          },
                          "date": "2026-07-29",
                          "points": 990,
                          "submittedAt": "2026-07-29T00:00:00Z"
                        }
                        """, "MALFORMED_REQUEST"),
                Arguments.of("""
                        {
                          "game": {
                            "id": -1,
                            "name": "Mapster"
                          },
                          "player": {
                            "id": 1,
                            "name": "Player1"
                          },
                          "date": "2026-07-29",
                          "points": 990,
                          "submittedAt": "2026-07-29T00:00:00Z"
                        }
                        """, "VALIDATION_ERROR"),
                Arguments.of("""
                        {
                          "game": {
                            "id": 1,
                            "name": "Mapster"
                          },
                          "player": {
                            "id": -1,
                            "name": "Player1"
                          },
                          "date": "2026-07-29",
                          "points": 990,
                          "submittedAt": "2026-07-29T00:00:00Z"
                        }
                        """, "VALIDATION_ERROR")
        );
    }

    private static Stream<Arguments> invalidBatchBodies() {
        return Stream.of(
                Arguments.of("{}"),
                Arguments.of(batchJson())
        );
    }

    private static Stream<Arguments> entriesWithUnknownReferences() {
        return Stream.of(
                Arguments.of(entryJson(1, "Wrong Name", 1, "Player1", "2026-07-29", 990, "2026-07-29T10:00:00Z"), "UNKNOWN_GAME"),
                Arguments.of(entryJson(999, "Mapster", 1, "Player1", "2026-07-29", 990, "2026-07-29T10:00:00Z"), "UNKNOWN_GAME"),
                Arguments.of(entryJson(1, "Mapster", 1, "Wrong Name", "2026-07-29", 990, "2026-07-29T10:00:00Z"), "UNKNOWN_PLAYER"),
                Arguments.of(entryJson(1, "Mapster", 999, "Player1", "2026-07-29", 990, "2026-07-29T10:00:00Z"), "UNKNOWN_PLAYER")
        );
    }
}
