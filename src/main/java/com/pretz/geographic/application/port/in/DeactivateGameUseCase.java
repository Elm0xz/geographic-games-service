package com.pretz.geographic.application.port.in;

import com.pretz.geographic.application.domain.model.Game;
import com.pretz.geographic.application.domain.model.GameId;

public interface DeactivateGameUseCase {

    Game deactivateGame(GameId gameId);
}
