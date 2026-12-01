package com.pretz.geographic.application.domain.validation;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RankingCalendarTest {

    private static final ZoneId RANKING_ZONE = ZoneId.of("Europe/Warsaw");
    private static final Duration RANKING_OFFSET = Duration.ofHours(8);

    @ParameterizedTest
    @CsvSource({
            //summer time (UTC+2)
            "2026-08-12T05:59:59Z, 2026-08-11",
            "2026-08-12T06:00:00Z, 2026-08-12",
            //winter time (UTC+1)
            "2026-12-02T06:59:59Z, 2026-12-01",
            "2026-12-02T07:00:00Z, 2026-12-02",
            //change to summer time
            "2026-03-29T05:59:59Z, 2026-03-28",
            "2026-03-29T06:00:00Z, 2026-03-29",
            //change to winter time
            "2026-10-25T06:59:59Z, 2026-10-24",
            "2026-10-25T07:00:00Z, 2026-10-25",
            //ranking zone is already in the next day
            "2026-08-11T22:30:00Z, 2026-08-11"
    })
    void shouldChangeCurrentDateOnceOffsetPassedInRankingZone(String now, LocalDate expectedDate) {

        //when
        var currentDate = rankingCalendarAt(now).currentDate();

        //then
        assertThat(currentDate).isEqualTo(expectedDate);
    }

    @ParameterizedTest
    @CsvSource({
            "2026-08-11, 2026-08-12T08:00+02:00",
            "2026-12-31, 2027-01-01T08:00+01:00",
            //change to summer time
            "2026-03-28, 2026-03-29T08:00+02:00",
            //change to winter time
            "2026-10-24, 2026-10-25T08:00+01:00"
    })
    void shouldReturnTimeWhenResultsOfDateAreReady(LocalDate date, String expectedReadyAt) {

        //when
        var readyAt = rankingCalendarAt("2026-08-12T10:00:00Z").resultsReadyAt(date);

        //then
        assertThat(readyAt).hasToString(expectedReadyAt);
    }

    @Test
    void shouldRejectNegativeOffset() {

        //when, then
        assertThatThrownBy(() -> new RankingCalendar(Clock.system(RANKING_ZONE), Duration.ofHours(-1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    private static RankingCalendar rankingCalendarAt(String instant) {
        return new RankingCalendar(Clock.fixed(Instant.parse(instant), RANKING_ZONE), RANKING_OFFSET);
    }
}
