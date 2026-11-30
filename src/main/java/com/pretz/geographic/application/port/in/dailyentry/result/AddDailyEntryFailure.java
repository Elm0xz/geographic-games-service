package com.pretz.geographic.application.port.in.dailyentry.result;

import com.pretz.geographic.application.domain.model.DailyEntry;
import com.pretz.geographic.application.port.in.dailyentry.AddDailyEntryCommand;

import java.util.List;

public record AddDailyEntryFailure(AddDailyEntryCommand failedCommand, List<Reason> reasons) {

    public static AddDailyEntryFailure of(DailyEntry entry, Reason reason) {
        return new AddDailyEntryFailure(new AddDailyEntryCommand(
                new AddDailyEntryCommand.GameRef(entry.game().gameId().id(), entry.game().name()),
                new AddDailyEntryCommand.PlayerRef(entry.player().playerId().id(), entry.player().name()),
                entry.date(),
                entry.points(),
                entry.submittedAt()), List.of(reason));
    }

    public enum Reason {
        UNKNOWN_GAME,
        UNKNOWN_PLAYER,
        INVALID_DATE, //TODO currently unused; re-use for dates earlier than the first game results once archival data is backfilled
        FUTURE_SUBMISSION_TIMESTAMP, //entry timestamp is in the future
        ILLEGAL_SUBMISSION_TIMESTAMP, //entry timestamp is earlier than the game reset on entry date
        WEEK_CLOSED,
        SUPERSEDED //entry timestamp was equal or later than incumbent entry
    }
}

