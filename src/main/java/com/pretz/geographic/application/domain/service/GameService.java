package com.pretz.geographic.application.domain.service;

import com.pretz.geographic.application.domain.model.Game;
import com.pretz.geographic.application.domain.model.GameId;
import com.pretz.geographic.application.domain.validation.GameNotFoundException;
import com.pretz.geographic.application.port.in.CreateGameCommand;
import com.pretz.geographic.application.port.in.CreateGameUseCase;
import com.pretz.geographic.application.port.in.GetGamesUseCase;
import com.pretz.geographic.application.port.out.LoadGamePort;
import com.pretz.geographic.application.port.out.SaveGamePort;

import java.time.ZoneId;
import java.util.List;
import java.util.Objects;

public class GameService implements GetGamesUseCase, CreateGameUseCase {

    private final LoadGamePort loadGamePort;
    private final SaveGamePort saveGamePort;
    private final ZoneId defaultResetTimezone;

    public GameService(LoadGamePort loadGamePort, SaveGamePort saveGamePort, ZoneId defaultResetTimezone) {
        this.loadGamePort = loadGamePort;
        this.saveGamePort = saveGamePort;
        this.defaultResetTimezone = defaultResetTimezone;
    }

    @Override
    public List<Game> getAllGames() {
        return loadGamePort.loadAllGames().stream()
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
        return saveGamePort.save(new Game(null, command.name(), command.scoringSystem(), resetTimezone));
    }
}
