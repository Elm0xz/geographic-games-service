package com.pretz.geographic.infrastructure.adapter.in.web.game;

import com.pretz.geographic.application.domain.model.GameId;
import com.pretz.geographic.application.port.in.CreateGameUseCase;
import com.pretz.geographic.application.port.in.DeactivateGameUseCase;
import com.pretz.geographic.application.port.in.GetGamesUseCase;
import com.pretz.geographic.infrastructure.adapter.in.web.game.dto.CreateGameRequestDto;
import com.pretz.geographic.infrastructure.adapter.in.web.game.dto.GameResponseDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.fromMethodCall;
import static org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on;

@RestController
public class GameController implements GameApi {

    private final GetGamesUseCase getGamesUseCase;
    private final CreateGameUseCase createGameUseCase;
    private final DeactivateGameUseCase deactivateGameUseCase;

    public GameController(GetGamesUseCase getGamesUseCase,
                          CreateGameUseCase createGameUseCase,
                          DeactivateGameUseCase deactivateGameUseCase) {
        this.getGamesUseCase = getGamesUseCase;
        this.createGameUseCase = createGameUseCase;
        this.deactivateGameUseCase = deactivateGameUseCase;
    }

    //TODO [GEOG-31] also returns inactive games, which the bot API can't tell apart; move to reporting
    @Override
    public ResponseEntity<List<GameResponseDto>> getAllGames() {
        return ResponseEntity.ok(getGamesUseCase.getAllGames().stream()
                .map(GameResponseDto::new).toList());
    }

    @Override
    public ResponseEntity<GameResponseDto> getGame(Long gameId) {
        return ResponseEntity.ok(new GameResponseDto(getGamesUseCase.getGame(new GameId(gameId))));
    }

    @Override
    public ResponseEntity<GameResponseDto> createGame(CreateGameRequestDto createGameRequestDto) {
        var game = createGameUseCase.createGame(createGameRequestDto.toCommand());
        var location = fromMethodCall(on(GameApi.class).getGame(game.gameId().id())).build().toUri();
        return ResponseEntity.created(location).body(new GameResponseDto(game));
    }

    @Override
    public ResponseEntity<GameResponseDto> deactivateGame(Long gameId) {
        return ResponseEntity.ok(new GameResponseDto(deactivateGameUseCase.deactivateGame(new GameId(gameId))));
    }
}
