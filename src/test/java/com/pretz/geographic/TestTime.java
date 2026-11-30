package com.pretz.geographic;

import com.pretz.geographic.application.domain.validation.RankingCalendar;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Fixed point in time shared by tests: Wednesday noon in the ranking timezone.
 */
public final class TestTime {

    public static final ZoneId RANKING_ZONE = ZoneId.of("Europe/Warsaw");
    public static final LocalDate TODAY = LocalDate.of(2026, 8, 12);
    public static final Instant NOW = TODAY.atTime(12, 0).atZone(RANKING_ZONE).toInstant();
    public static final Clock CLOCK = Clock.fixed(NOW, RANKING_ZONE);
    public static final Duration RANKING_OFFSET = Duration.ofHours(8);
    public static final RankingCalendar RANKING_CALENDAR = new RankingCalendar(CLOCK, RANKING_OFFSET);

    private TestTime() {
    }

    public static RankingCalendar rankingCalendarAt(String instant) {
        return new RankingCalendar(Clock.fixed(Instant.parse(instant), RANKING_ZONE), RANKING_OFFSET);
    }
}
