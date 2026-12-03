package com.pretz.geographic.application.domain.service;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

import com.pretz.geographic.application.domain.model.DailyEntry;
import com.pretz.geographic.application.domain.model.DailyEntryId;
import com.pretz.geographic.application.domain.model.Game;
import com.pretz.geographic.application.domain.model.GameId;
import com.pretz.geographic.application.domain.model.GameWeek;
import com.pretz.geographic.application.domain.model.Player;
import com.pretz.geographic.application.domain.model.PlayerId;
import com.pretz.geographic.application.domain.model.ScoringSystem;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryContextualChainValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryContextualValidationManager;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryReferenceChainValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryReferenceValidationManager;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryFutureSubmissionValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryGameValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryInactiveGameValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryPlayerValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryResetTimeValidator;
import com.pretz.geographic.application.domain.validation.dailyentry.DailyEntryWeekClosureValidator;
import com.pretz.geographic.application.port.in.dailyentry.AddDailyEntryCommand;
import com.pretz.geographic.application.port.in.dailyentry.result.AddDailyEntriesResult;
import com.pretz.geographic.application.port.in.dailyentry.result.AddDailyEntryFailure;
import com.pretz.geographic.application.port.in.dailyentry.result.AddDailyEntrySuccess;
import com.pretz.geographic.application.port.out.LoadDailyEntriesPort;
import com.pretz.geographic.application.port.out.LoadGamePort;
import com.pretz.geographic.application.port.out.LoadPlayerPort;
import com.pretz.geographic.application.port.out.LoadWeeklyRankingPort;
import com.pretz.geographic.application.port.out.SaveDailyEntryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import static com.pretz.geographic.TestTime.CLOCK;
import static com.pretz.geographic.TestTime.NOW;
import static com.pretz.geographic.TestTime.RANKING_ZONE;
import static com.pretz.geographic.TestTime.TODAY;
import static java.time.ZoneOffset.UTC;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DailyEntriesServiceTest {

    @Mock
    private SaveDailyEntryPort saveDailyEntryPort;

    @Mock
    private LoadGamePort loadGamePort;

    @Mock
    private LoadPlayerPort loadPlayerPort;

    @Mock
    private LoadWeeklyRankingPort loadWeeklyRankingPort;

    @Mock
    private LoadDailyEntriesPort loadDailyEntriesPort;

    private DailyEntriesService dailyEntriesService;

    @BeforeEach
    void setUp() {
        dailyEntriesService = new DailyEntriesService(
                saveDailyEntryPort,
                new DailyEntryReferenceValidationManager(loadGamePort, loadPlayerPort,
                        new DailyEntryReferenceChainValidator(
                                List.of(new DailyEntryFutureSubmissionValidator(CLOCK), new DailyEntryGameValidator(),
                                        new DailyEntryInactiveGameValidator(), new DailyEntryPlayerValidator())
                        )),
                new DailyEntryContextualValidationManager(loadWeeklyRankingPort,
                        new DailyEntryContextualChainValidator(
                                List.of(new DailyEntryResetTimeValidator(), new DailyEntryWeekClosureValidator()))),
                new DailyEntryDuplicatesResolver(loadDailyEntriesPort)
        );
    }

    //TODO [GEOG-12] should not allow duplicate players names?

    @Test
    void shouldAddAllValidEntriesInBatchAsNewEntries() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Player player1 = new Player(new PlayerId(1L), "Player1");
        Player player2 = new Player(new PlayerId(2L), "Player2");
        LocalDate date = TODAY.minusDays(10);

        AddDailyEntryCommand command1 = command(1L, "Mapster", 1L, "Player1", date, 950);
        AddDailyEntryCommand command2 = command(1L, "Mapster", 2L, "Player2", date, 900);

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player1, player2));
        stubLookups();
        stubSaveAll();

        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(command1, command2));

        //then
        assertThat(result.failureList()).isEmpty();
        assertThat(result.successList()).hasSize(2);
        assertThat(result.successList())
                .extracting(AddDailyEntrySuccess::successCode)
                .containsExactly(AddDailyEntrySuccess.DailyEntrySuccess.NEW, AddDailyEntrySuccess.DailyEntrySuccess.NEW);
        assertThat(result.successList())
                .extracting(it -> it.entry().dailyEntryId())
                .containsExactly(new DailyEntryId(1L), new DailyEntryId(2L));
    }

    @Test
    void shouldReturnUnknownGameFailureWhenGameIdNotFoundInBatch() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Player player = new Player(new PlayerId(1L), "Player1");
        LocalDate date = TODAY.minusDays(10);
        AddDailyEntryCommand command = command(99L, "UnknownGame", 1L, "Player1", date, 950);

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        stubLookups();

        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(command));

        //then
        assertThat(result.successList()).isEmpty();
        assertThat(result.failureList()).hasSize(1);
        assertThat(result.failureList().get(0).failedCommand()).isEqualTo(command);
        assertThat(result.failureList().get(0).reasons()).containsExactly(AddDailyEntryFailure.Reason.UNKNOWN_GAME);

        verify(saveDailyEntryPort).saveAll(List.of());
    }

    @Test
    void shouldReturnUnknownGameFailureWhenGameNameDoesNotMatchPersistedOneInBatch() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Player player = new Player(new PlayerId(1L), "Player1");
        LocalDate date = TODAY.minusDays(10);
        AddDailyEntryCommand command = command(1L, "WrongGameName", 1L, "Player1", date, 950);

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        stubLookups();

        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(command));

        //then
        assertThat(result.successList()).isEmpty();
        assertThat(result.failureList()).hasSize(1);
        assertThat(result.failureList().get(0).reasons()).containsExactly(AddDailyEntryFailure.Reason.UNKNOWN_GAME);

        verify(saveDailyEntryPort).saveAll(List.of());
    }

    @Test
    void shouldReturnInactiveGameFailureWhenGameIsInactive() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, false);
        Player player = new Player(new PlayerId(1L), "Player1");
        LocalDate date = TODAY.minusDays(10);
        AddDailyEntryCommand command = command(1L, "Mapster", 1L, "Player1", date, 950);

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        stubLookups();

        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(command));

        //then
        assertThat(result.successList()).isEmpty();
        assertThat(result.failureList()).singleElement().satisfies(failure -> {
            assertThat(failure.failedCommand()).isEqualTo(command);
            assertThat(failure.reasons()).containsExactly(AddDailyEntryFailure.Reason.INACTIVE_GAME);
        });

        verify(saveDailyEntryPort).saveAll(List.of());
    }

    @Test
    void shouldReturnUnknownPlayerFailureWhenPlayerIdNotFoundInBatch() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Player player = new Player(new PlayerId(1L), "Player1");
        LocalDate date = TODAY.minusDays(10);
        AddDailyEntryCommand command = command(1L, "Mapster", 99L, "UnknownPlayer", date, 950);

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        stubLookups();

        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(command));

        //then
        assertThat(result.successList()).isEmpty();
        assertThat(result.failureList()).hasSize(1);
        assertThat(result.failureList().get(0).failedCommand()).isEqualTo(command);
        assertThat(result.failureList().get(0).reasons()).containsExactly(AddDailyEntryFailure.Reason.UNKNOWN_PLAYER);

        verify(saveDailyEntryPort).saveAll(List.of());
    }

    @Test
    void shouldReturnUnknownPlayerFailureWhenPlayerNameDoesNotMatchPersistedOneInBatch() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Player player = new Player(new PlayerId(1L), "Player1");
        LocalDate date = TODAY.minusDays(10);
        AddDailyEntryCommand command = command(1L, "Mapster", 1L, "WrongName", date, 950);

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        stubLookups();

        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(command));

        //then
        assertThat(result.successList()).isEmpty();
        assertThat(result.failureList()).hasSize(1);
        assertThat(result.failureList().get(0).reasons()).containsExactly(AddDailyEntryFailure.Reason.UNKNOWN_PLAYER);

        verify(saveDailyEntryPort).saveAll(List.of());
    }

    @Test
    void shouldReturnFutureTimestampFailureWhenSubmittedAtIsInFutureInBatch() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Player player = new Player(new PlayerId(1L), "Player1");
        LocalDate futureDate = TODAY.plusDays(1);
        AddDailyEntryCommand command = command(1L, "Mapster", 1L, "Player1", futureDate, 950);

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        stubLookups();

        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(command));

        //then
        assertThat(result.successList()).isEmpty();
        assertThat(result.failureList()).hasSize(1);
        assertThat(result.failureList().get(0).reasons()).containsExactly(AddDailyEntryFailure.Reason.FUTURE_SUBMISSION);

        verify(saveDailyEntryPort).saveAll(List.of());
    }

    @ParameterizedTest
    @MethodSource("submissionsAroundReset")
    void shouldValidateSubmissionTimeAgainstResetInGameTimezone(String zone, String submittedAt, boolean accepted) {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, ZoneId.of(zone), true);
        Player player = new Player(new PlayerId(1L), "Player1");
        AddDailyEntryCommand command = command(1L, "Mapster", 1L, "Player1", LocalDate.of(2026, 8, 5), 950, Instant.parse(submittedAt));

        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        stubLookups();
        if (accepted) stubSaveAll();

        //when
        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(command));

        //then
        if (accepted) {
            assertThat(result.failureList()).isEmpty();
            assertThat(result.successList()).hasSize(1);
        } else {
            assertThat(result.successList()).isEmpty();
            assertThat(result.failureList()).singleElement()
                    .satisfies(it -> assertThat(it.reasons()).containsExactly(AddDailyEntryFailure.Reason.PREMATURE_SUBMISSION));
        }
    }

    private static Stream<Arguments> submissionsAroundReset() {
        return Stream.of(
                Arguments.of("Europe/Warsaw", "2026-08-04T21:59:59Z", false),
                Arguments.of("Europe/Warsaw", "2026-08-04T22:00:00Z", true),
                Arguments.of("UTC", "2026-08-04T23:59:59Z", false),
                Arguments.of("UTC", "2026-08-05T00:00:00Z", true),
                Arguments.of("America/New_York", "2026-08-05T03:59:59Z", false),
                Arguments.of("America/New_York", "2026-08-05T04:00:00Z", true),
                Arguments.of("Pacific/Auckland", "2026-08-04T12:00:00Z", true),
                //no upper limit while the week is open
                Arguments.of("Europe/Warsaw", "2026-08-11T10:00:00Z", true));
    }

    @Test
    void shouldAcceptEntryDatedAheadOfRankingZoneWhenGameHasAlreadyReset() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, ZoneId.of("Pacific/Kiritimati"), true);
        Player player = new Player(new PlayerId(1L), "Player1");
        AddDailyEntryCommand command = command(1L, "Mapster", 1L, "Player1", TODAY.plusDays(1), 950, NOW);

        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        stubLookups();
        stubSaveAll();

        //when
        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(command));

        //then
        assertThat(result.failureList()).isEmpty();
        assertThat(result.successList()).hasSize(1);
    }

    @Test
    void shouldReturnIllegalTimestampFailureWhenDateIsInFutureButSubmittedAtIsNot() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Player player = new Player(new PlayerId(1L), "Player1");
        AddDailyEntryCommand command = command(1L, "Mapster", 1L, "Player1", TODAY.plusDays(1), 950, NOW);

        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        stubLookups();

        //when
        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(command));

        //then
        assertThat(result.successList()).isEmpty();
        assertThat(result.failureList()).singleElement()
                .satisfies(it -> assertThat(it.reasons()).containsExactly(AddDailyEntryFailure.Reason.PREMATURE_SUBMISSION));
    }

    @Test
    void shouldReturnAListOfFailuresWhenDailyEntryHasManyViolations() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Player player = new Player(new PlayerId(1L), "Player1");
        LocalDate date = TODAY.minusDays(10);
        Instant submittedInFuture = NOW.plusMillis(1);
        AddDailyEntryCommand command = command(3L, "Malpster", 3L, "Bonobo", date, 999, submittedInFuture);

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        stubLookups();

        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(command));

        //then
        assertThat(result.successList()).isEmpty();
        assertThat(result.failureList()).hasSize(1);
        assertThat(result.failureList().stream().map(AddDailyEntryFailure::reasons))
                .contains(List.of(AddDailyEntryFailure.Reason.FUTURE_SUBMISSION,
                        AddDailyEntryFailure.Reason.UNKNOWN_GAME,
                        AddDailyEntryFailure.Reason.UNKNOWN_PLAYER));

        verify(saveDailyEntryPort).saveAll(List.of());
    }

    @Test
    void shouldReturnWeekClosedFailureWhenWeekWasAlreadyCalculated() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Player player = new Player(new PlayerId(1L), "Player1");
        LocalDate date = TODAY.minusDays(10);
        AddDailyEntryCommand command = command(1L, "Mapster", 1L, "Player1", date, 950);

        DailyEntry temp = new DailyEntry(null, game, date, player, 950, Instant.parse("2026-04-12T10:00:00Z"));
        GameWeek closedWeek = new GameWeek(game.gameId(), temp.getWeek());

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        when(loadWeeklyRankingPort.loadCalculatedWeeks(any())).thenReturn(Set.of(closedWeek));
        when(loadDailyEntriesPort.loadEntries(anyList())).thenReturn(List.of());

        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(command));

        //then
        assertThat(result.successList()).isEmpty();
        assertThat(result.failureList()).hasSize(1);
        assertThat(result.failureList().get(0).reasons()).containsExactly(AddDailyEntryFailure.Reason.WEEK_CLOSED);

        verify(saveDailyEntryPort).saveAll(List.of());
    }

    @Test
    void shouldOnlySaveEntriesThatPassedValidationInMixedBatch() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Player player = new Player(new PlayerId(1L), "Player1");
        LocalDate validDate = TODAY.minusDays(10);
        LocalDate futureDate = TODAY.plusDays(1);

        AddDailyEntryCommand validCommand = command(1L, "Mapster", 1L, "Player1", validDate, 950);
        AddDailyEntryCommand invalidCommand = command(1L, "Mapster", 1L, "Player1", futureDate, 900);

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        stubLookups();
        stubSaveAll();

        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(validCommand, invalidCommand));

        //then
        assertThat(result.successList()).hasSize(1);
        assertThat(result.successList().get(0).entry().points()).isEqualTo(950);
        assertThat(result.failureList()).hasSize(1);
        assertThat(result.failureList().get(0).reasons()).containsExactly(AddDailyEntryFailure.Reason.FUTURE_SUBMISSION);

        ArgumentCaptor<List<DailyEntry>> savedCaptor = ArgumentCaptor.forClass(List.class);
        verify(saveDailyEntryPort).saveAll(savedCaptor.capture());
        assertThat(savedCaptor.getValue()).hasSize(1);
        assertThat(savedCaptor.getValue().get(0).points()).isEqualTo(950);
    }

    @Test
    void shouldSaveOnlyEarliestEntryWhenBatchContainsDuplicates() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Player player = new Player(new PlayerId(1L), "Player1");
        LocalDate date = TODAY.minusDays(10);
        Instant early = date.atTime(8, 0).toInstant(UTC);
        Instant late = date.atTime(18, 0).toInstant(UTC);

        AddDailyEntryCommand laterCommand = command(1L, "Mapster", 1L, "Player1", date, 900, late);
        AddDailyEntryCommand earlierCommand = command(1L, "Mapster", 1L, "Player1", date, 950, early);

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player));
        stubLookups();
        stubSaveAll();

        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(laterCommand, earlierCommand));

        //then
        assertThat(result.successList()).hasSize(1);
        assertThat(result.successList().get(0).successCode()).isEqualTo(AddDailyEntrySuccess.DailyEntrySuccess.NEW);
        assertThat(result.successList().get(0).entry().points()).isEqualTo(950);
        assertThat(result.failureList()).hasSize(1);
        assertThat(result.failureList().get(0).failedCommand()).isEqualTo(laterCommand);
        assertThat(result.failureList().get(0).reasons()).containsExactly(AddDailyEntryFailure.Reason.SUPERSEDED);

        ArgumentCaptor<List<DailyEntry>> savedCaptor = ArgumentCaptor.forClass(List.class);
        verify(saveDailyEntryPort).saveAll(savedCaptor.capture());
        assertThat(savedCaptor.getValue()).containsExactly(new DailyEntry(null, game, date, player, 950, early));
    }

    @Test
    void shouldCorrectPersistedEntryAndSupersedeLaterOneInBatch() {

        //given
        Game game = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Player player1 = new Player(new PlayerId(1L), "Player1");
        Player player2 = new Player(new PlayerId(2L), "Player2");
        LocalDate date = TODAY.minusDays(10);
        Instant early = date.atTime(8, 0).toInstant(UTC);
        Instant middle = date.atTime(12, 0).toInstant(UTC);
        Instant late = date.atTime(18, 0).toInstant(UTC);

        DailyEntry persistedPlayer1Entry = new DailyEntry(new DailyEntryId(10L), game, date, player1, 800, middle);
        DailyEntry persistedPlayer2Entry = new DailyEntry(new DailyEntryId(11L), game, date, player2, 700, middle);

        AddDailyEntryCommand correctingCommand = command(1L, "Mapster", 1L, "Player1", date, 950, early);
        AddDailyEntryCommand supersededCommand = command(1L, "Mapster", 2L, "Player2", date, 900, late);

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(game));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(player1, player2));
        when(loadWeeklyRankingPort.loadCalculatedWeeks(any())).thenReturn(Set.of());
        when(loadDailyEntriesPort.loadEntries(anyList())).thenReturn(List.of(persistedPlayer1Entry, persistedPlayer2Entry));
        when(saveDailyEntryPort.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        AddDailyEntriesResult result = dailyEntriesService.addDailyEntries(List.of(correctingCommand, supersededCommand));

        //then
        DailyEntry correctedEntry = new DailyEntry(new DailyEntryId(10L), game, date, player1, 950, early);
        assertThat(result.successList()).containsExactly(new AddDailyEntrySuccess(
                correctedEntry,
                AddDailyEntrySuccess.DailyEntrySuccess.CORRECTED));
        assertThat(result.failureList()).hasSize(1);
        assertThat(result.failureList().get(0).failedCommand()).isEqualTo(supersededCommand);
        assertThat(result.failureList().get(0).reasons()).containsExactly(AddDailyEntryFailure.Reason.SUPERSEDED);

        verify(saveDailyEntryPort).saveAll(List.of(correctedEntry));
    }

    @Test
    void shouldLogEachRejectionWithItsKeyAndReasons() {

        //given
        var date = TODAY.minusDays(2);
        var futureDate = date.plusDays(7);

        var unknownGame = command(99L, "UnknownGame", 1L, "Player1", date, 950);
        var unknownPlayer = command(1L, "Mapster", 99L, "UnknownPlayer", date, 900);
        var unknownGameUnknownPlayerFutureDate = command(1L, "UnknownGame", 99L, "UnknownPlayer", futureDate, 900);

        //when
        when(loadGamePort.loadGames(any())).thenReturn(List.of(new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true)));
        when(loadPlayerPort.loadPlayers(any())).thenReturn(List.of(new Player(new PlayerId(1L), "Player1")));
        stubLookups();

        var logger = (Logger) LoggerFactory.getLogger(DailyEntriesService.class);
        var appender = new ListAppender<ILoggingEvent>();
        appender.start();
        logger.addAppender(appender);
        try {
            var result = dailyEntriesService.addDailyEntries(List.of(unknownGame, unknownPlayer, unknownGameUnknownPlayerFutureDate));

            //then
            assertThat(result.failureList()).hasSize(3);
            assertThat(appender.list).hasSize(3).allMatch(event -> event.getLevel() == Level.INFO);
            assertThat(appender.list.get(0).getFormattedMessage())
                    .contains("UnknownGame", "Player1", date.toString(), "UNKNOWN_GAME");
            assertThat(appender.list.get(1).getFormattedMessage())
                    .contains("Mapster", "UnknownPlayer", date.toString(), "UNKNOWN_PLAYER");
            assertThat(appender.list.get(2).getFormattedMessage())
                    .contains("UnknownGame", "UnknownPlayer", futureDate.toString(), List.of("FUTURE_SUBMISSION", "UNKNOWN_GAME", "UNKNOWN_PLAYER").toString());
        } finally {
            logger.detachAppender(appender);
            appender.stop();
        }
    }

    private AddDailyEntryCommand command(Long gameId,
                                         String gameName,
                                         Long playerId,
                                         String playerName,
                                         LocalDate date,
                                         int points) {
        return new AddDailyEntryCommand(
                new AddDailyEntryCommand.GameRef(gameId, gameName),
                new AddDailyEntryCommand.PlayerRef(playerId, playerName),
                date,
                points,
                date.atStartOfDay().toInstant(UTC));
    }

    private AddDailyEntryCommand command(Long gameId,
                                         String gameName,
                                         Long playerId,
                                         String playerName,
                                         LocalDate date,
                                         int points,
                                         Instant submittedAt) {
        return new AddDailyEntryCommand(
                new AddDailyEntryCommand.GameRef(gameId, gameName),
                new AddDailyEntryCommand.PlayerRef(playerId, playerName),
                date,
                points,
                submittedAt);
    }

    private void stubLookups() {
        when(loadWeeklyRankingPort.loadCalculatedWeeks(any())).thenReturn(Set.of());
        when(loadDailyEntriesPort.loadEntries(anyList())).thenReturn(List.of());
    }

    private void stubSaveAll() {
        when(saveDailyEntryPort.saveAll(anyList())).thenAnswer(invocation -> {
            List<DailyEntry> toSave = invocation.getArgument(0);
            return IntStream.range(0, toSave.size())
                    .mapToObj(i -> new DailyEntry(new DailyEntryId((long) (i + 1)),
                            toSave.get(i).game(), toSave.get(i).date(),
                            toSave.get(i).player(), toSave.get(i).points(), toSave.get(i).submittedAt()))
                    .toList();
        });
    }
}
