package com.pretz.geographic.application.domain.validation;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.util.Objects;

/**
 * Determines which dates have their results ready. A day is over once the offset has passed since midnight following it,
 * measured on the wall clock of the ranking timezone (the zone of the clock).
 */
public class RankingCalendar {

    private final Clock clock;
    private final Duration offset;

    public RankingCalendar(Clock clock, Duration offset) {
        this.clock = Objects.requireNonNull(clock, "Ranking clock must not be null");
        this.offset = Objects.requireNonNull(offset, "Ranking offset must not be null");
        if (offset.isNegative()) {
            throw new IllegalArgumentException("Ranking offset must not be negative");
        }
    }

    /**
     * Returns the earliest date whose results are not ready yet.
     */
    public LocalDate currentDate() {
        //offset is subtracted from local time, so that the cutoff hour stays the same on days of DST change
        return LocalDateTime.now(clock).minus(offset).toLocalDate();
    }

    /**
     * Returns the earliest time results of a day/week (for Sunday as input) will be ready.
     */
    public OffsetDateTime resultsReadyAt(LocalDate date) {
        return date.plusDays(1).atStartOfDay().plus(offset).atZone(clock.getZone()).toOffsetDateTime();
    }
}
