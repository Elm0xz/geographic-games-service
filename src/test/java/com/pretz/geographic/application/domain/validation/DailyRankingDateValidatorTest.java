package com.pretz.geographic.application.domain.validation;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DailyRankingDateValidatorTest {

    private static final ZoneId RANKING_ZONE = ZoneId.of("Europe/Warsaw");
    private static final Duration RANKING_OFFSET = Duration.ofHours(8);
    private static final LocalDate DATE = LocalDate.of(2026, 8, 11);

    @Test
    void shouldRejectCurrentDayUntilOffsetElapsed() {

        //given
        var validator = new DailyRankingDateValidator(rankingCalendarAt("2026-08-12T05:59:59Z"));

        //when, then
        var expectedMessage = "Results of 2026-08-11 are not ready yet, please try again from 2026-08-12T08:00+02:00";
        assertThatThrownBy(() -> validator.validateRankingDate(DATE))
                .isInstanceOf(InvalidDateException.class)
                .hasMessage(expectedMessage);
        assertThatThrownBy(() -> validator.validateRankingInterval(DATE.minusDays(3), DATE))
                .isInstanceOf(InvalidDateException.class)
                .hasMessage(expectedMessage);
    }

    @Test
    void shouldRejectFutureDay() {

        //given
        var validator = new DailyRankingDateValidator(rankingCalendarAt("2026-08-10T10:00:00Z"));

        //when, then
        var expectedMessage = "Results of 2026-08-11 are not ready yet";
        assertThatThrownBy(() -> validator.validateRankingDate(DATE))
                .isInstanceOf(InvalidDateException.class)
                .hasMessage(expectedMessage);
        assertThatThrownBy(() -> validator.validateRankingInterval(DATE.minusDays(3), DATE))
                .isInstanceOf(InvalidDateException.class)
                .hasMessage(expectedMessage);
    }

    @Test
    void shouldAcceptPreviousDayOnceOffsetElapsed() {

        //given
        var validator = new DailyRankingDateValidator(rankingCalendarAt("2026-08-12T06:00:00Z"));

        //when, then
        assertThatCode(() -> validator.validateRankingDate(DATE)).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateRankingInterval(DATE.minusDays(3), DATE)).doesNotThrowAnyException();
    }

    private static RankingCalendar rankingCalendarAt(String instant) {
        return new RankingCalendar(Clock.fixed(Instant.parse(instant), RANKING_ZONE), RANKING_OFFSET);
    }
}
