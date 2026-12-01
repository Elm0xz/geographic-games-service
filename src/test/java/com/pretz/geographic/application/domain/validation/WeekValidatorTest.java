package com.pretz.geographic.application.domain.validation;

import com.pretz.geographic.application.domain.model.Week;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WeekValidatorTest {

    private static final ZoneId RANKING_ZONE = ZoneId.of("Europe/Warsaw");
    private static final Duration RANKING_OFFSET = Duration.ofHours(8);

    @ParameterizedTest
    @CsvSource({
            "2026-08-10T05:59:59Z, 2026, 32, 2026-08-10T08:00+02:00",
            "2026-08-12T10:00:00Z, 2026, 33, 2026-08-17T08:00+02:00",
            //last ISO week of the year lasts until January 3rd
            "2027-01-01T12:00:00Z, 2026, 53, 2027-01-04T08:00+01:00",
            "2027-01-04T06:59:59Z, 2026, 53, 2027-01-04T08:00+01:00",
            //first ISO week of the year starts on December 30th
            "2024-12-30T12:00:00Z, 2025, 1, 2025-01-06T08:00+01:00"
    })
    void shouldRejectCurrentWeekUntilOffsetElapsed(String now, int year, int week, String expectedReadyAt) {

        //given
        var validator = new WeekValidator(rankingCalendarAt(now));

        //when, then
        assertThatThrownBy(() -> validator.validate(Week.of(year, week)))
                .isInstanceOf(InvalidDateException.class)
                .hasMessage("Week %d-W%02d is not yet allowed to be closed, please try again from %s", year, week, expectedReadyAt);
    }

    @ParameterizedTest
    @CsvSource({
            //previous week is still the current one
            "2026-08-10T05:59:59Z, 2026, 33",
            "2026-08-12T10:00:00Z, 2026, 34",
            "2026-08-12T10:00:00Z, 2027, 1",
            "2027-01-01T12:00:00Z, 2027, 1"
    })
    void shouldRejectFutureWeek(String now, int year, int week) {

        //given
        var validator = new WeekValidator(rankingCalendarAt(now));

        //when, then
        assertThatThrownBy(() -> validator.validate(Week.of(year, week)))
                .isInstanceOf(InvalidDateException.class)
                .hasMessage("Week %d-W%02d is not yet allowed to be closed", year, week);
    }

    @ParameterizedTest
    @CsvSource({
            "2026-08-10T06:00:00Z, 2026, 32",
            "2026-08-12T10:00:00Z, 2025, 52",
            "2027-01-01T12:00:00Z, 2026, 52",
            "2027-01-04T07:00:00Z, 2026, 53",
            "2024-12-30T12:00:00Z, 2024, 52"
    })
    void shouldAcceptWeekWithResultsReady(String now, int year, int week) {

        //given
        var validator = new WeekValidator(rankingCalendarAt(now));

        //when, then
        assertThatCode(() -> validator.validate(Week.of(year, week))).doesNotThrowAnyException();
    }

    private static RankingCalendar rankingCalendarAt(String instant) {
        return new RankingCalendar(Clock.fixed(Instant.parse(instant), RANKING_ZONE), RANKING_OFFSET);
    }
}
