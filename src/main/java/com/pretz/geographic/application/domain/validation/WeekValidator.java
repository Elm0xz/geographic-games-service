package com.pretz.geographic.application.domain.validation;

import com.pretz.geographic.application.domain.model.Week;

public class WeekValidator {

    private static final String INVALID_RANKING_MESSAGE = "Week %d-W%02d is not yet allowed to be closed";
    private static final String INVALID_RANKING_MESSAGE_CURRENT_WEEK = "Week %d-W%02d is not yet allowed to be closed, please try again from %s";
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

    public void validate(Week week) {
        if (Week.of(rankingCalendar.currentDate()).isBefore(week)) {
            throw new InvalidDateException(String.format(INVALID_RANKING_MESSAGE, week.year(), week.week()));
        }
        if (Week.of(rankingCalendar.currentDate()).equals(week)) {
            throw new InvalidDateException(String.format(INVALID_RANKING_MESSAGE_CURRENT_WEEK, week.year(), week.week(),
                    rankingCalendar.resultsReadyAt(week.sunday())));
        }
    }
}
