package com.pretz.geographic.application.port.out;

import com.pretz.geographic.application.domain.model.Game;
import com.pretz.geographic.application.domain.model.GameId;

public interface UpdateGameStatePort {

    /**
     * Marks an existing game as inactive and returns it.
     */
    Game deactivate(GameId gameId);
}
