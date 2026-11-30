package com.pretz.geographic.application.domain.validation;

import com.pretz.geographic.application.domain.model.Week;

public class WeekValidator {

    private static final String INVALID_RANKING_MESSAGE = "Weekly ranking is available only for weeks with results ready, but week %d-W%02d is current or in the future";
    private static final String INVALID_INTERVAL_MESSAGE = "Start week %d-W%02d of the interval must not be after its end week %d-W%02d";

    private final RankingCalendar rankingCalendar;

    public WeekValidator(RankingCalendar rankingCalendar) {
        this.rankingCalendar = rankingCalendar;
    }

    public void validateInterval(Week from, Week to) {
        if (from.isAfter(to)) {
            throw new InvalidDateException(String.format(INVALID_INTERVAL_MESSAGE, from.year(), from.week(), to.year(), to.week()));
        }
        validate(to);
    }

    /**
     * Assumes that the client sends all entries of the week before requesting its results.
     */
    public void validate(Week week) {
        if (!Week.of(rankingCalendar.currentDate()).isAfter(week)) {
            throw new InvalidDateException(String.format(INVALID_RANKING_MESSAGE, week.year(), week.week()));
        }
    }
}
