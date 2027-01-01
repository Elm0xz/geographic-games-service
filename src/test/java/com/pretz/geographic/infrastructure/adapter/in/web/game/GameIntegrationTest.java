package com.pretz.geographic.infrastructure.adapter.in.web.game;

import com.pretz.geographic.application.domain.model.ScoringSystem;
import com.pretz.geographic.application.domain.model.Week;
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
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import java.time.ZoneId;
import java.util.List;

import static com.pretz.geographic.TestTime.RANKING_ZONE;
import static java.time.ZoneOffset.UTC;
import static org.assertj.core.api.Assertions.assertThat;

@WithMockUser(authorities = "RANKINGS")
public class GameIntegrationTest extends AbstractWebIntegrationTest {

    private static final String ENDPOINT = "/api/games";

    @Autowired
    private MockMvcTester mockMvc;

    @Autowired
    private GameJpaRepository gameJpaRepository;

    @Autowired
    private PlayerJpaRepository playerJpaRepository;

    @Autowired
    private DailyEntryJpaRepository dailyEntryJpaRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void truncateGames() {
        jdbcTemplate.execute("TRUNCATE TABLE weekly_ranking, daily_entry, game, player RESTART IDENTITY CASCADE");
    }

    @Test
    void shouldReturnOnlyActiveGamesSortedByName() {
        //given
        gameJpaRepository.saveAll(List.of(
                new GameJpaEntity("WhenTaken", ScoringSystem.STANDARD, RANKING_ZONE),
                new GameJpaEntity("Mapster", ScoringSystem.STANDARD, RANKING_ZONE),
                new GameJpaEntity("Geogrid", ScoringSystem.STANDARD, RANKING_ZONE),
                inactiveGame("Globle")));

        //when, then
        assertThat(mockMvc.get().uri(ENDPOINT))
                .hasStatusOk()
                .bodyJson()
                .isStrictlyEqualTo("""
                        [
                          { "id": 3, "name": "Geogrid", "resetTimezone": "Europe/Warsaw" },
                          { "id": 2, "name": "Mapster", "resetTimezone": "Europe/Warsaw" },
                          { "id": 1, "name": "WhenTaken", "resetTimezone": "Europe/Warsaw" }
                        ]
                        """);
    }

    @Test
    void shouldReturnEmptyListWhenNoGamesAreActive() {
        //given
        gameJpaRepository.save(inactiveGame("Mapster"));

        //when, then
        assertThat(mockMvc.get().uri(ENDPOINT))
                .hasStatusOk()
                .bodyJson()
                .isStrictlyEqualTo("[]");
    }

    @Test
    void shouldReturnGameById() {
        //given
        gameJpaRepository.save(new GameJpaEntity("Mapster", ScoringSystem.STANDARD, RANKING_ZONE));

        //when, then
        assertThat(mockMvc.get().uri(ENDPOINT + "/1"))
                .hasStatusOk()
                .bodyJson()
                .isStrictlyEqualTo("""
                        { "id": 1, "name": "Mapster", "resetTimezone": "Europe/Warsaw" }
                        """);
    }

    @Test
    void shouldReturnInactiveGameById() {
        //given
        gameJpaRepository.save(inactiveGame("Mapster"));

        //when, then
        assertThat(mockMvc.get().uri(ENDPOINT + "/1"))
                .hasStatusOk()
                .bodyJson()
                .extractingPath("$.name").isEqualTo("Mapster");
    }

    @Test
    void shouldReturnNotFoundWhenGameDoesNotExist() {

        assertThat(mockMvc.get().uri(ENDPOINT + "/99"))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .extractingPath("$.code").isEqualTo("NOT_FOUND");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Geogrid", "Łódź Quiz", "Geo-Guess 2", "O'Brien", "map_ster.v2", "Ä"})
    @WithMockUser(authorities = "SETUP")
    void shouldCreateGameWithValidName(String name) {

        assertThat(create(name))
                .hasStatus(HttpStatus.CREATED)
                .hasHeader("Location", "http://localhost" + ENDPOINT + "/1")
                .bodyJson()
                .isStrictlyEqualTo("""
                        { "id": 1, "name": "%s", "resetTimezone": "Europe/Warsaw" }
                        """.formatted(name));
    }

    @Test
    @WithMockUser(authorities = "SETUP")
    void shouldReturnConflictWhenGameNameIsTaken() {
        //given
        gameJpaRepository.save(new GameJpaEntity("Mapster", ScoringSystem.STANDARD, RANKING_ZONE));

        //when, then
        assertThat(create("Mapster"))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .extractingPath("$.code").isEqualTo("RESOURCE_ALREADY_EXISTS");
    }

    @Test
    @WithMockUser(authorities = "SETUP")
    void shouldCreateGameWhoseNameDiffersOnlyInCase() {
        //given
        gameJpaRepository.save(new GameJpaEntity("Mapster", ScoringSystem.STANDARD, RANKING_ZONE));

        //when, then
        assertThat(create("mapster"))
                .hasStatus(HttpStatus.CREATED);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", " Mapster", "Mapster ", "-Mapster", "Map$ter", "Map<b>ster", "Mapster!",
            "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA"})
    @WithMockUser(authorities = "SETUP")
    void shouldRejectInvalidGameName(String name) {

        assertThat(create(name))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.code").isEqualTo("VALIDATION_ERROR");
    }

    @Test
    @WithMockUser(authorities = "SETUP")
    void shouldRejectGameWithUnknownScoringSystem() {

        assertThat(mockMvc.post().uri(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "name": "Geogrid", "scoringSystem": "UNKNOWN" }
                        """))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.code").isEqualTo("MALFORMED_REQUEST");
    }

    @Test
    @WithMockUser(authorities = "SETUP")
    void shouldCreateGameWithStandardScoringSystemWhenNoneGiven() {

        assertThat(mockMvc.post().uri(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "name": "Geogrid" }
                        """))
                .hasStatus(HttpStatus.CREATED);
        assertThat(gameJpaRepository.findAll())
                .singleElement()
                .satisfies(it -> assertThat(it.getScoringSystem()).isEqualTo(ScoringSystem.STANDARD));
    }

    @Test
    @WithMockUser(authorities = "SETUP")
    void shouldCreateGameWithGivenResetTimezone() {

        assertThat(createWithResetTimezone("America/New_York"))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson()
                .extractingPath("$.resetTimezone").isEqualTo("America/New_York");
        assertThat(gameJpaRepository.findAll())
                .singleElement()
                .satisfies(it -> assertThat(it.getResetTimezone()).isEqualTo(ZoneId.of("America/New_York")));
    }

    @Test
    @WithMockUser(authorities = "SETUP")
    void shouldRejectGameWithUnknownResetTimezone() {

        assertThat(createWithResetTimezone("Europe/Atlantis"))
                .hasStatus(HttpStatus.BAD_REQUEST)
                .bodyJson()
                .extractingPath("$.code").isEqualTo("MALFORMED_REQUEST");
        assertThat(gameJpaRepository.findAll()).isEmpty();
    }

    @Test
    @WithMockUser(authorities = "RANKINGS")
    void shouldForbidCreatingGameWithoutSetupPermission() {

        assertThat(create("Geogrid"))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    @WithAnonymousUser
    void shouldRejectCreatingGameForAnonymousUser() {

        assertThat(create("Geogrid"))
                .hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @WithMockUser(authorities = "SETUP")
    void shouldDeactivateGame() {
        //given
        gameJpaRepository.save(new GameJpaEntity("Mapster", ScoringSystem.STANDARD, RANKING_ZONE));

        //when, then
        assertThat(deactivate(1))
                .hasStatusOk()
                .bodyJson()
                .isStrictlyEqualTo("""
                        { "id": 1, "name": "Mapster", "resetTimezone": "Europe/Warsaw" }
                        """);
        assertThatGameIsActive(false);
    }

    @Test
    @WithMockUser(authorities = "SETUP")
    void shouldReturnOkWhenDeactivatingInactiveGameAgain() {
        //given
        gameJpaRepository.save(new GameJpaEntity("Mapster", ScoringSystem.STANDARD, RANKING_ZONE));
        assertThat(deactivate(1)).hasStatusOk();

        //when, then
        assertThat(deactivate(1))
                .hasStatusOk();
        assertThatGameIsActive(false);
    }

    @Test
    @WithMockUser(authorities = "SETUP")
    void shouldReturnNotFoundWhenDeactivatingUnknownGame() {

        assertThat(deactivate(99))
                .hasStatus(HttpStatus.NOT_FOUND)
                .bodyJson()
                .extractingPath("$.code").isEqualTo("NOT_FOUND");
    }

    @Test
    @WithMockUser(authorities = "SETUP")
    void shouldReturnConflictWhenDeactivatingGameWithEntriesInWeekWithoutRanking() {
        //given
        saveGameWithEntryIn(Week.of(2025, 2));

        //when, then
        assertThat(deactivate(1))
                .hasStatus(HttpStatus.CONFLICT)
                .bodyJson()
                .hasPathSatisfying("$.code", code -> assertThat(code).isEqualTo("GAME_HAS_OPEN_WEEKS"))
                .hasPathSatisfying("$.message", message -> assertThat(message).asString().contains("2025-W02"));
        assertThatGameIsActive(true);
    }

    @Test
    @WithMockUser(authorities = {"SETUP", "RANKINGS"})
    void shouldDeactivateGameOnceWeeklyRankingOfItsEntriesIsPersisted() {
        //given
        var week = Week.of(2025, 2);
        saveGameWithEntryIn(week);
        assertThat(mockMvc.get().uri("/api/weekly-ranking")
                .param("year", String.valueOf(week.year()))
                .param("week", String.valueOf(week.week())))
                .hasStatusOk();

        //when, then
        assertThat(deactivate(1))
                .hasStatusOk();
        assertThatGameIsActive(false);
    }

    @Test
    @WithMockUser(authorities = "RANKINGS")
    void shouldForbidDeactivatingGameWithoutSetupPermission() {
        //given
        gameJpaRepository.save(new GameJpaEntity("Mapster", ScoringSystem.STANDARD, RANKING_ZONE));

        //when, then
        assertThat(deactivate(1))
                .hasStatus(HttpStatus.FORBIDDEN);
        assertThatGameIsActive(true);
    }

    private static GameJpaEntity inactiveGame(String name) {
        var game = new GameJpaEntity(name, ScoringSystem.STANDARD, RANKING_ZONE);
        game.deactivate();
        return game;
    }

    private void saveGameWithEntryIn(Week week) {
        var game = gameJpaRepository.save(new GameJpaEntity("Mapster", ScoringSystem.STANDARD, RANKING_ZONE));
        var player = playerJpaRepository.save(new PlayerJpaEntity("Andrzej"));
        var date = week.monday();
        dailyEntryJpaRepository.save(new DailyEntryJpaEntity(game, player, date, 900, date.atTime(12, 0).toInstant(UTC)));
    }

    private void assertThatGameIsActive(boolean active) {
        assertThat(gameJpaRepository.findAll())
                .singleElement()
                .satisfies(it -> assertThat(it.isActive()).isEqualTo(active));
    }

    private MockMvcTester.MockMvcRequestBuilder deactivate(long gameId) {
        return mockMvc.post().uri(ENDPOINT + "/" + gameId + "/deactivation");
    }

    private MockMvcTester.MockMvcRequestBuilder create(String name) {
        return mockMvc.post().uri(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "name": "%s", "scoringSystem": "STANDARD" }
                        """.formatted(name));
    }

    private MockMvcTester.MockMvcRequestBuilder createWithResetTimezone(String resetTimezone) {
        return mockMvc.post().uri(ENDPOINT)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "name": "Geogrid", "resetTimezone": "%s" }
                        """.formatted(resetTimezone));
    }
}
