package com.pretz.geographic.application.port.in;

import com.pretz.geographic.application.domain.model.ScoringSystem;

import java.time.ZoneId;

/**
 * @param scoringSystem defaults to {@link ScoringSystem#STANDARD} when {@code null}
 * @param resetTimezone defaults to the ranking timezone when {@code null}
 */
public record CreateGameCommand(String name, ScoringSystem scoringSystem, ZoneId resetTimezone) {

    public CreateGameCommand {
        if (scoringSystem == null) {
            scoringSystem = ScoringSystem.STANDARD;
        }
    }
}
