package com.pretz.geographic.application.domain.service;

import com.pretz.geographic.application.domain.model.Game;
import com.pretz.geographic.application.domain.model.GameId;
import com.pretz.geographic.application.domain.model.GameWeek;
import com.pretz.geographic.application.domain.model.Week;
import com.pretz.geographic.application.domain.validation.GameHasOpenWeeksException;
import com.pretz.geographic.application.domain.validation.GameNotFoundException;
import com.pretz.geographic.application.port.in.CreateGameCommand;
import com.pretz.geographic.application.port.in.CreateGameUseCase;
import com.pretz.geographic.application.port.in.DeactivateGameUseCase;
import com.pretz.geographic.application.port.in.GetGamesUseCase;
import com.pretz.geographic.application.port.out.LoadDailyEntriesPort;
import com.pretz.geographic.application.port.out.LoadGamePort;
import com.pretz.geographic.application.port.out.LoadWeeklyRankingPort;
import com.pretz.geographic.application.port.out.SaveGamePort;
import com.pretz.geographic.application.port.out.UpdateGameStatePort;

import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

public class GameService implements GetGamesUseCase, CreateGameUseCase, DeactivateGameUseCase {

    private final LoadGamePort loadGamePort;
    private final SaveGamePort saveGamePort;
    private final UpdateGameStatePort updateGameStatePort;
    private final LoadDailyEntriesPort loadDailyEntriesPort;
    private final LoadWeeklyRankingPort loadWeeklyRankingPort;
    private final ZoneId defaultResetTimezone;

    public GameService(LoadGamePort loadGamePort,
                       SaveGamePort saveGamePort,
                       UpdateGameStatePort updateGameStatePort,
                       LoadDailyEntriesPort loadDailyEntriesPort,
                       LoadWeeklyRankingPort loadWeeklyRankingPort,
                       ZoneId defaultResetTimezone) {
        this.loadGamePort = loadGamePort;
        this.saveGamePort = saveGamePort;
        this.updateGameStatePort = updateGameStatePort;
        this.loadDailyEntriesPort = loadDailyEntriesPort;
        this.loadWeeklyRankingPort = loadWeeklyRankingPort;
        this.defaultResetTimezone = defaultResetTimezone;
    }

    @Override
    public List<Game> getAllGames() {
        return loadGamePort.loadAllGames().stream()
                .sorted()
                .toList();
    }

    @Override
    public List<Game> getActiveGames() {
        return loadGamePort.loadActiveGames().stream()
                .sorted()
                .toList();
    }

    @Override
    public Game getGame(GameId gameId) {
        return loadGamePort.loadGames(List.of(gameId.id())).stream()
                .findFirst()
                .orElseThrow(() -> new GameNotFoundException(gameId));
    }

    @Override
    public Game createGame(CreateGameCommand command) {
        var resetTimezone = Objects.requireNonNullElse(command.resetTimezone(), defaultResetTimezone);
        return saveGamePort.save(new Game(null, command.name(), command.scoringSystem(), resetTimezone, true));
    }

    /**
     * Deactivates the game, or returns it unchanged when it's already inactive.
     *
     * @throws GameNotFoundException      when the game doesn't exist
     * @throws GameHasOpenWeeksException when the game has daily entries in a week without a persisted weekly ranking
     */
    @Override
    public Game deactivateGame(GameId gameId) {
        var game = getGame(gameId);
        if (!game.active()) return game;

        var openWeeks = findOpenWeeks(gameId);
        if (!openWeeks.isEmpty()) {
            throw new GameHasOpenWeeksException(gameId, openWeeks);
        }
        return updateGameStatePort.deactivate(gameId);
    }

    private List<Week> findOpenWeeks(GameId gameId) {
        var weeksWithEntries = loadDailyEntriesPort.loadEntryDates(gameId).stream()
                .map(Week::of)
                .distinct()
                .map(week -> new GameWeek(gameId, week))
                .toList();
        if (weeksWithEntries.isEmpty()) return List.of();

        var calculatedWeeks = loadWeeklyRankingPort.loadCalculatedWeeks(weeksWithEntries);
        return weeksWithEntries.stream()
                .filter(it -> !calculatedWeeks.contains(it))
                .map(GameWeek::week)
                .toList();
    }
}
