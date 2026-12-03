package com.pretz.geographic.application.domain.validation;

import com.pretz.geographic.application.domain.model.GameId;
import com.pretz.geographic.application.domain.model.Week;

import java.util.Collection;
import java.util.stream.Collectors;

public class GameHasOpenWeeksException extends RuntimeException {

    private static final String GAME_HAS_OPEN_WEEKS_MESSAGE =
            "Game with id %s can't be deactivated: it has daily entries in weeks without a weekly ranking: %s";

    public GameHasOpenWeeksException(GameId gameId, Collection<Week> openWeeks) {
        super(String.format(GAME_HAS_OPEN_WEEKS_MESSAGE, gameId.id(), openWeeks.stream()
                .sorted()
                .map(it -> String.format("%d-W%02d", it.year(), it.week()))
                .collect(Collectors.joining(", "))));
    }
}
