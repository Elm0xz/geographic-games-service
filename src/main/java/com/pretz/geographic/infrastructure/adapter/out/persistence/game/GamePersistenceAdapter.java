package com.pretz.geographic.infrastructure.adapter.out.persistence.game;

import com.pretz.geographic.application.domain.model.Game;
import com.pretz.geographic.application.domain.model.GameId;
import com.pretz.geographic.application.domain.validation.GameNotFoundException;
import com.pretz.geographic.application.port.out.LoadGamePort;
import com.pretz.geographic.application.port.out.SaveGamePort;
import com.pretz.geographic.application.port.out.UpdateGameStatePort;
import com.pretz.geographic.application.port.out.exception.GameAlreadyExistsException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static com.pretz.geographic.infrastructure.adapter.out.persistence.UniqueViolations.isUniqueViolationOf;

@Component
public class GamePersistenceAdapter implements LoadGamePort, SaveGamePort, UpdateGameStatePort {

    private static final String UNIQUE_NAME_CONSTRAINT = "uq_game_name";

    private final GameJpaRepository gameJpaRepository;
    private final GamePersistenceMapper gamePersistenceMapper;

    public GamePersistenceAdapter(GameJpaRepository gameJpaRepository,
                                  GamePersistenceMapper gamePersistenceMapper) {
        this.gameJpaRepository = gameJpaRepository;
        this.gamePersistenceMapper = gamePersistenceMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Game> loadAllGames() {
        return gameJpaRepository.findAll()
                .stream()
                .map(gamePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Game> loadActiveGames() {
        return gameJpaRepository.findByActiveTrue()
                .stream()
                .map(gamePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Game> loadGames(List<Long> gameIds) {
        return gameJpaRepository.findAllById(gameIds)
                .stream()
                .map(gamePersistenceMapper::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public Game save(Game game) {
        try {
            return gamePersistenceMapper.toDomain(gameJpaRepository.saveAndFlush(
                    new GameJpaEntity(game.name(), game.scoringSystem(), game.resetTimezone())));
        } catch (DataIntegrityViolationException exception) {
            if (isUniqueViolationOf(exception, UNIQUE_NAME_CONSTRAINT)) {
                throw new GameAlreadyExistsException(game.name(), exception);
            }
            throw exception;
        }
    }

    @Override
    @Transactional
    public Game deactivate(GameId gameId) {
        var entity = gameJpaRepository.findById(gameId.id())
                .orElseThrow(() -> new GameNotFoundException(gameId));
        entity.deactivate();
        return gamePersistenceMapper.toDomain(entity);
    }
}
