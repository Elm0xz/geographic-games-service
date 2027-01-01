package com.pretz.geographic.application.domain.service;

import com.pretz.geographic.application.domain.model.Game;
import com.pretz.geographic.application.domain.model.GameId;
import com.pretz.geographic.application.domain.model.GameWeek;
import com.pretz.geographic.application.domain.model.ScoringSystem;
import com.pretz.geographic.application.domain.model.Week;
import com.pretz.geographic.application.domain.validation.GameHasOpenWeeksException;
import com.pretz.geographic.application.domain.validation.GameNotFoundException;
import com.pretz.geographic.application.port.in.CreateGameCommand;
import com.pretz.geographic.application.port.out.LoadDailyEntriesPort;
import com.pretz.geographic.application.port.out.LoadGamePort;
import com.pretz.geographic.application.port.out.LoadWeeklyRankingPort;
import com.pretz.geographic.application.port.out.SaveGamePort;
import com.pretz.geographic.application.port.out.UpdateGameStatePort;
import com.pretz.geographic.application.port.out.exception.GameAlreadyExistsException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;

import static com.pretz.geographic.TestTime.RANKING_ZONE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GameServiceTest {

    @Mock
    private LoadGamePort loadGamePort;

    @Mock
    private SaveGamePort saveGamePort;

    @Mock
    private UpdateGameStatePort updateGameStatePort;

    @Mock
    private LoadDailyEntriesPort loadDailyEntriesPort;

    @Mock
    private LoadWeeklyRankingPort loadWeeklyRankingPort;

    private GameService gameService;

    @BeforeEach
    void setUp() {
        gameService = new GameService(loadGamePort, saveGamePort, updateGameStatePort, loadDailyEntriesPort,
                loadWeeklyRankingPort, RANKING_ZONE);
    }

    @Test
    void shouldReturnAllGamesSortedByName() {
        //given
        var whenTaken = new Game(new GameId(1L), "WhenTaken", ScoringSystem.STANDARD, RANKING_ZONE, true);
        var mapster = new Game(new GameId(2L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        var geogrid = new Game(new GameId(3L), "Geogrid", ScoringSystem.STANDARD, RANKING_ZONE, true);
        when(loadGamePort.loadAllGames()).thenReturn(List.of(whenTaken, mapster, geogrid));
        //when
        var result = gameService.getAllGames();
        //then
        assertThat(result).containsExactly(geogrid, mapster, whenTaken);
    }

    @Test
    void shouldReturnEmptyListWhenNoGamesExist() {
        //given
        when(loadGamePort.loadAllGames()).thenReturn(List.of());
        //when
        var result = gameService.getAllGames();
        //then
        assertThat(result).isEmpty();
    }

    @Test
    void shouldReturnActiveGamesSortedByName() {
        //given
        var whenTaken = new Game(new GameId(1L), "WhenTaken", ScoringSystem.STANDARD, RANKING_ZONE, true);
        var mapster = new Game(new GameId(2L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        when(loadGamePort.loadActiveGames()).thenReturn(List.of(whenTaken, mapster));
        //when
        var result = gameService.getActiveGames();
        //then
        assertThat(result).containsExactly(mapster, whenTaken);
    }

    @Test
    void shouldReturnGameById() {
        //given
        var existing = new Game(new GameId(1L), "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
        when(loadGamePort.loadGames(List.of(1L))).thenReturn(List.of(existing));
        //when
        var result = gameService.getGame(new GameId(1L));
        //then
        assertThat(result).isEqualTo(existing);
    }

    @Test
    void shouldThrowNotFoundWhenGameDoesNotExist() {
        //given
        when(loadGamePort.loadGames(List.of(99L))).thenReturn(List.of());
        //when, then
        assertThatThrownBy(() -> gameService.getGame(new GameId(99L)))
                .isInstanceOf(GameNotFoundException.class);
    }

    @Test
    void shouldCreateGameWithoutId() {
        //given
        var saved = new Game(new GameId(4L), "Geogrid", ScoringSystem.STANDARD, RANKING_ZONE, true);
        when(saveGamePort.save(new Game(null, "Geogrid", ScoringSystem.STANDARD, RANKING_ZONE, true))).thenReturn(saved);
        //when
        var result = gameService.createGame(new CreateGameCommand("Geogrid", ScoringSystem.STANDARD, RANKING_ZONE));
        //then
        assertThat(result).isEqualTo(saved);
    }

    @Test
    void shouldPropagateAlreadyExistsWhenGameNameIsTaken() {
        //given
        when(saveGamePort.save(any())).thenThrow(new GameAlreadyExistsException("Geogrid", null));
        //when, then
        assertThatThrownBy(() -> gameService.createGame(new CreateGameCommand("Geogrid", ScoringSystem.STANDARD, RANKING_ZONE)))
                .isInstanceOf(GameAlreadyExistsException.class);
    }

    @Test
    void shouldCreateGameWithStandardScoringSystemWhenNoneGiven() {
        //given
        var saved = new Game(new GameId(4L), "Geogrid", ScoringSystem.STANDARD, RANKING_ZONE, true);
        when(saveGamePort.save(new Game(null, "Geogrid", ScoringSystem.STANDARD, RANKING_ZONE, true))).thenReturn(saved);
        //when
        var result = gameService.createGame(new CreateGameCommand("Geogrid", null, RANKING_ZONE));
        //then
        assertThat(result).isEqualTo(saved);
    }

    @Test
    void shouldCreateGameWithGivenResetTimezone() {
        //given
        var newYork = ZoneId.of("America/New_York");
        var saved = new Game(new GameId(4L), "Geogrid", ScoringSystem.STANDARD, newYork, true);
        when(saveGamePort.save(new Game(null, "Geogrid", ScoringSystem.STANDARD, newYork, true))).thenReturn(saved);
        //when
        var result = gameService.createGame(new CreateGameCommand("Geogrid", ScoringSystem.STANDARD, newYork));
        //then
        assertThat(result).isEqualTo(saved);
    }

    @Test
    void shouldCreateGameWithRankingTimezoneWhenNoResetTimezoneGiven() {
        //given
        var saved = new Game(new GameId(4L), "Geogrid", ScoringSystem.STANDARD, RANKING_ZONE, true);
        when(saveGamePort.save(new Game(null, "Geogrid", ScoringSystem.STANDARD, RANKING_ZONE, true))).thenReturn(saved);
        //when
        var result = gameService.createGame(new CreateGameCommand("Geogrid", ScoringSystem.STANDARD, null));
        //then
        assertThat(result).isEqualTo(saved);
    }

    @Test
    void shouldDeactivateGameWithoutEntries() {
        //given
        var gameId = new GameId(1L);
        var deactivated = new Game(gameId, "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, false);
        when(loadGamePort.loadGames(List.of(1L))).thenReturn(List.of(activeGame(gameId)));
        when(loadDailyEntriesPort.loadEntryDates(gameId)).thenReturn(Set.of());
        when(updateGameStatePort.deactivate(gameId)).thenReturn(deactivated);
        //when
        var result = gameService.deactivateGame(gameId);
        //then
        assertThat(result).isEqualTo(deactivated);
        verifyNoInteractions(loadWeeklyRankingPort);
    }

    @Test
    void shouldDeactivateGameWhenAllWeeksWithEntriesHaveRankings() {
        //given
        var gameId = new GameId(1L);
        var deactivated = new Game(gameId, "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, false);
        var week47 = new GameWeek(gameId, Week.of(2026, 47));
        var week48 = new GameWeek(gameId, Week.of(2026, 48));
        when(loadGamePort.loadGames(List.of(1L))).thenReturn(List.of(activeGame(gameId)));
        when(loadDailyEntriesPort.loadEntryDates(gameId)).thenReturn(Set.of(
                LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 22), LocalDate.of(2026, 11, 23)));
        when(loadWeeklyRankingPort.loadCalculatedWeeks(anyList())).thenReturn(Set.of(week47, week48));
        when(updateGameStatePort.deactivate(gameId)).thenReturn(deactivated);
        //when
        var result = gameService.deactivateGame(gameId);
        //then
        assertThat(result).isEqualTo(deactivated);
    }

    @Test
    void shouldRefuseDeactivationWhenWeekWithEntriesHasNoRanking() {
        //given
        var gameId = new GameId(1L);
        when(loadGamePort.loadGames(List.of(1L))).thenReturn(List.of(activeGame(gameId)));
        when(loadDailyEntriesPort.loadEntryDates(gameId)).thenReturn(Set.of(
                LocalDate.of(2026, 11, 16), LocalDate.of(2026, 11, 23)));
        when(loadWeeklyRankingPort.loadCalculatedWeeks(anyList()))
                .thenReturn(Set.of(new GameWeek(gameId, Week.of(2026, 47))));
        //when, then
        assertThatThrownBy(() -> gameService.deactivateGame(gameId))
                .isInstanceOf(GameHasOpenWeeksException.class)
                .hasMessageContaining("2026-W48")
                .hasMessageNotContaining("2026-W47");
        verify(updateGameStatePort, never()).deactivate(any());
    }

    @Test
    void shouldReturnInactiveGameUnchangedWhenDeactivatingIt() {
        //given
        var gameId = new GameId(1L);
        var inactive = new Game(gameId, "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, false);
        when(loadGamePort.loadGames(List.of(1L))).thenReturn(List.of(inactive));
        //when
        var result = gameService.deactivateGame(gameId);
        //then
        assertThat(result).isEqualTo(inactive);
        verifyNoInteractions(updateGameStatePort, loadDailyEntriesPort, loadWeeklyRankingPort);
    }

    @Test
    void shouldThrowNotFoundWhenDeactivatingUnknownGame() {
        //given
        when(loadGamePort.loadGames(List.of(99L))).thenReturn(List.of());
        //when, then
        assertThatThrownBy(() -> gameService.deactivateGame(new GameId(99L)))
                .isInstanceOf(GameNotFoundException.class);
        verifyNoInteractions(updateGameStatePort);
    }

    private static Game activeGame(GameId gameId) {
        return new Game(gameId, "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true);
    }
}
