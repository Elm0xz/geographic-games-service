package com.pretz.geographic.application.port.out;

import com.pretz.geographic.application.domain.model.DailyEntry;
import com.pretz.geographic.application.domain.model.DailyRankingKey;
import com.pretz.geographic.application.domain.model.Game;
import com.pretz.geographic.application.domain.model.GameId;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public interface LoadDailyEntriesPort {

    List<DailyEntry> loadEntries(List<Game> games, LocalDate date);

    List<DailyEntry> loadEntries(List<Game> games, LocalDate from, LocalDate to);

    List<DailyEntry> loadEntries(List<DailyRankingKey> dailyRankingKeys);

    /**
     * Returns the distinct dates on which the game has any daily entries.
     */
    Set<LocalDate> loadEntryDates(GameId gameId);
}
