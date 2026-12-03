package com.pretz.geographic.infrastructure.adapter.out.persistence.game;

import com.pretz.geographic.application.domain.model.Game;
import com.pretz.geographic.application.domain.model.GameId;
import com.pretz.geographic.application.domain.model.ScoringSystem;
import com.pretz.geographic.application.domain.validation.GameNotFoundException;
import com.pretz.geographic.application.port.out.exception.GameAlreadyExistsException;
import com.pretz.geographic.infrastructure.adapter.out.persistence.AbstractPostgresDataJpaTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static com.pretz.geographic.TestTime.RANKING_ZONE;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Import({GamePersistenceAdapter.class, GamePersistenceMapper.class})
class GamePersistenceAdapterTest extends AbstractPostgresDataJpaTest {

    @Autowired
    private GamePersistenceAdapter adapter;

    @Autowired
    private GamePersistenceMapper mapper;

    @Autowired
    private GameJpaRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Game game;

    @BeforeEach
    void setupExistingGame() {
        jdbcTemplate.execute("TRUNCATE TABLE game RESTART IDENTITY CASCADE");
        game = mapper.toDomain(repository.save(new GameJpaEntity("Mapster", ScoringSystem.STANDARD, RANKING_ZONE)));
    }

    @Test
    void shouldLoadGamesByIds() {
        //given
        var otherGame = mapper.toDomain(repository.save(new GameJpaEntity("WhenTaken", ScoringSystem.STANDARD, RANKING_ZONE)));
        //when
        var result = adapter.loadGames(List.of(game.gameId().id(), otherGame.gameId().id()));
        //then
        assertThat(result).containsExactlyInAnyOrder(game, otherGame);
    }

    @Test
    void shouldLoadAllGames() {
        //given
        var otherGame = mapper.toDomain(repository.save(new GameJpaEntity("WhenTaken", ScoringSystem.STANDARD, RANKING_ZONE)));
        //when
        var result = adapter.loadAllGames();
        //then
        assertThat(result).containsExactlyInAnyOrder(game, otherGame);
    }

    @Test
    void shouldLoadOnlyActiveGames() {
        //given
        var inactive = new GameJpaEntity("WhenTaken", ScoringSystem.STANDARD, RANKING_ZONE);
        inactive.deactivate();
        repository.save(inactive);
        var otherActive = mapper.toDomain(repository.save(new GameJpaEntity("Geogrid", ScoringSystem.STANDARD, RANKING_ZONE)));
        //when
        var result = adapter.loadActiveGames();
        //then
        assertThat(result).containsExactlyInAnyOrder(game, otherActive);
    }

    @Test
    void shouldDeactivateGame() {
        //when
        var result = adapter.deactivate(game.gameId());
        //then
        assertThat(result).isEqualTo(new Game(game.gameId(), game.name(), game.scoringSystem(), game.resetTimezone(), false));
        assertThat(adapter.loadGames(List.of(game.gameId().id()))).containsExactly(result);
    }

    @Test
    void shouldThrowNotFoundWhenDeactivatingUnknownGame() {
        //when, then
        assertThatThrownBy(() -> adapter.deactivate(new GameId(999L)))
                .isInstanceOf(GameNotFoundException.class);
    }

    @Test
    void shouldSkipUnknownIdsWhenLoadingGamesByIds() {
        //given
        var unknownId = 999L;
        //when
        var result = adapter.loadGames(List.of(game.gameId().id(), unknownId));
        //then
        assertThat(result).containsExactly(game);
    }

    @Test
    void shouldSaveGameWithGeneratedId() {
        //when
        var result = adapter.save(new Game(null, "Geogrid", ScoringSystem.STANDARD, RANKING_ZONE, true));
        //then
        assertThat(result.gameId().id()).isNotNull();
        assertThat(repository.findById(result.gameId().id()))
                .hasValueSatisfying(it -> {
                    assertThat(it.getName()).isEqualTo(result.name());
                    assertThat(it.getResetTimezone()).isEqualTo(RANKING_ZONE);
                    assertThat(it.isActive()).isTrue();
                });
    }

    @Test
    void shouldThrowAlreadyExistsWhenSavingGameWithTakenName() {
        //when, then
        assertThatThrownBy(() -> adapter.save(new Game(null, "Mapster", ScoringSystem.STANDARD, RANKING_ZONE, true)))
                .isInstanceOf(GameAlreadyExistsException.class);
    }

    @Test
    void shouldSaveGameWhoseNameDiffersOnlyInCase() {
        //when
        var result = adapter.save(new Game(null, "mapster", ScoringSystem.STANDARD, RANKING_ZONE, true));
        //then
        assertThat(result.gameId().id()).isNotNull();
    }
}
