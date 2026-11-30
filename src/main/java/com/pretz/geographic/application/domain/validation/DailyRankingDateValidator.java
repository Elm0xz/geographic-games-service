package com.pretz.geographic.application.domain.validation;

import java.time.LocalDate;

public class DailyRankingDateValidator {
    private static final String INVALID_DATE_RANKING_MESSAGE = "Daily ranking is available only for dates with results ready while input date %s doesn't fulfill this condition";
    private static final String INVALID_INTERVAL_MESSAGE = "Start date %s of the interval must not be after its end date %s";

    private final RankingCalendar rankingCalendar;

    public DailyRankingDateValidator(RankingCalendar rankingCalendar) {
        this.rankingCalendar = rankingCalendar;
    }

    public void validateRankingInterval(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new InvalidDateException(String.format(INVALID_INTERVAL_MESSAGE, from, to));
        }
        validateRankingDate(to);
    }

    /**
     * Entries may still be delivered after the ranking of their date becomes available: the same client submits
     * entries and publishes rankings.
     */
    public void validateRankingDate(LocalDate date) {
        if (!date.isBefore(rankingCalendar.currentDate())) {
            throw new InvalidDateException(String.format(INVALID_DATE_RANKING_MESSAGE, date));
        }
    }
}
