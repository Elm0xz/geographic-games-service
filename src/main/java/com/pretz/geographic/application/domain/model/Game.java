package com.pretz.geographic.application.domain.model;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Objects;

/**
 * @param resetTimezone zone in which the game publishes a new puzzle at midnight
 * @param active         whether the game is still played; inactive games accept no new entries and aren't ranked
 */
public record Game(GameId gameId, String name, ScoringSystem scoringSystem, ZoneId resetTimezone, boolean active)
        implements Comparable<Game> {

    public Game {
        Objects.requireNonNull(name, "Game name must not be null");
        Objects.requireNonNull(scoringSystem, "Game scoringSystem must not be null");
        Objects.requireNonNull(resetTimezone, "Game resetTimezone must not be null");
    }

    /**
     * Returns the moment at which the puzzle for the given date becomes available.
     */
    public Instant resetAt(LocalDate date) {
        return date.atStartOfDay(resetTimezone).toInstant();
    }

    @Override
    public int compareTo(Game o) {
        return this.name().compareTo(o.name());
    }
}
