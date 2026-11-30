package com.pretz.geographic.application.domain.validation;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static com.pretz.geographic.TestTime.rankingCalendarAt;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DailyRankingDateValidatorTest {

    private static final LocalDate DATE = LocalDate.of(2026, 8, 11);

    @Test
    void shouldRejectPreviousDayBeforeOffsetElapsed() {

        //given
        var validator = new DailyRankingDateValidator(rankingCalendarAt("2026-08-12T05:59:59Z"));

        //when, then
        assertThatThrownBy(() -> validator.validateRankingDate(DATE)).isInstanceOf(InvalidDateException.class);
        assertThatThrownBy(() -> validator.validateRankingInterval(DATE.minusDays(3), DATE))
                .isInstanceOf(InvalidDateException.class);
    }

    @Test
    void shouldAcceptPreviousDayOnceOffsetElapsed() {

        //given
        var validator = new DailyRankingDateValidator(rankingCalendarAt("2026-08-12T06:00:00Z"));

        //when, then
        assertThatCode(() -> validator.validateRankingDate(DATE)).doesNotThrowAnyException();
        assertThatCode(() -> validator.validateRankingInterval(DATE.minusDays(3), DATE)).doesNotThrowAnyException();
    }
}
