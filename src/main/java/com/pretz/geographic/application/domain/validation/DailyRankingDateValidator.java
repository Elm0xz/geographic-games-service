package com.pretz.geographic.application.domain.validation;

import java.time.LocalDate;

public class DailyRankingDateValidator {
    private static final String INVALID_DATE_RANKING_MESSAGE = "Results of %s are not ready yet";
    private static final String INVALID_DATE_RANKING_MESSAGE_CURRENT_DAY = "Results of %s are not ready yet, please try again from %s";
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

    public void validateRankingDate(LocalDate date) {
        if (date.isAfter(rankingCalendar.currentDate())) {
            throw new InvalidDateException(String.format(INVALID_DATE_RANKING_MESSAGE, date));
        }
        if (date.isEqual(rankingCalendar.currentDate())) {
            throw new InvalidDateException(String.format(INVALID_DATE_RANKING_MESSAGE_CURRENT_DAY, date,
                    rankingCalendar.resultsReadyAt(date)));
        }
    }
}
