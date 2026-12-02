package com.pretz.geographic.application.domain.model;

import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static com.pretz.geographic.TestTime.RANKING_ZONE;

class DailyRankingTest {

    private static final Instant SUBMITTED_AT = Instant.parse("2026-04-12T10:00:00Z");
    private static final String RANKING_ENTRY_VALIDATION_ERROR = "DailyRanking entries must match ranking game and date";
    private static final String NO_ENTRIES_VALIDATION_ERROR = "DailyRanking entries list can't be empty";

    @Test
    public void shouldReturnListOfEntriesSortedByRank() {

        //given
        Game game = new Game(new GameId(1L), "game1", ScoringSystem.STANDARD, RANKING_ZONE, true);
        LocalDate date = LocalDate.of(2026, 4, 12);

        DailyEntry player1Entry = new DailyEntry(new DailyEntryId(1L), game, date, new Player(new PlayerId(1L), "Player1"), 830, SUBMITTED_AT);
        DailyEntry player2Entry = new DailyEntry(new DailyEntryId(2L), game, date, new Player(new PlayerId(2L), "Player2"), 990, SUBMITTED_AT);
        DailyEntry player3Entry = new DailyEntry(new DailyEntryId(3L), game, date, new Player(new PlayerId(3L), "Player3"), 560, SUBMITTED_AT);

        var dailyRanking = DailyRanking.of(game, date, List.of(player1Entry, player2Entry, player3Entry));

        //when
        List<DailyEntry> result = dailyRanking.entries();

        //then
        Assertions.assertThat(result).isNotEmpty();
        Assertions.assertThat(result).hasSize(3);
        Assertions.assertThat(result).isEqualTo(List.of(player2Entry, player1Entry, player3Entry));
    }

    @Test
    public void shouldReturnListOfEntriesSortedByNameIfPointsEqual() {

        //given
        Game game = new Game(new GameId(1L), "game1", ScoringSystem.STANDARD, RANKING_ZONE, true);
        LocalDate date = LocalDate.of(2026, 4, 12);

        DailyEntry player1Entry = new DailyEntry(new DailyEntryId(1L), game, date, new Player(new PlayerId(1L), "Roman"), 900, SUBMITTED_AT);
        DailyEntry player2Entry = new DailyEntry(new DailyEntryId(2L), game, date, new Player(new PlayerId(2L), "Ferdynand"), 900, SUBMITTED_AT);
        DailyEntry player3Entry = new DailyEntry(new DailyEntryId(3L), game, date, new Player(new PlayerId(3L), "Maria"), 920, SUBMITTED_AT);
        DailyEntry player4Entry = new DailyEntry(new DailyEntryId(4L), game, date, new Player(new PlayerId(4L), "Andrzej"), 920, SUBMITTED_AT);

        var dailyRanking = DailyRanking.of(game, date, List.of(player1Entry, player2Entry, player3Entry, player4Entry));

        //when
        List<DailyEntry> result = dailyRanking.entries();

        //then
        Assertions.assertThat(result).isNotEmpty();
        Assertions.assertThat(result).hasSize(4);
        Assertions.assertThat(result).isEqualTo(List.of(player4Entry, player3Entry, player2Entry, player1Entry));
    }

    @Test
    public void shouldReturnWinnerWhenOneExists() {

        //given
        Game game = new Game(new GameId(1L), "game1", ScoringSystem.STANDARD, RANKING_ZONE, true);
        LocalDate date = LocalDate.of(2026, 4, 12);

        DailyEntry player1Entry = new DailyEntry(new DailyEntryId(1L), game, date, new Player(new PlayerId(1L), "Player1"), 990, SUBMITTED_AT);
        DailyEntry player2Entry = new DailyEntry(new DailyEntryId(2L), game, date, new Player(new PlayerId(2L), "Player2"), 970, SUBMITTED_AT);
        DailyEntry player3Entry = new DailyEntry(new DailyEntryId(3L), game, date, new Player(new PlayerId(3L), "Player3"), 900, SUBMITTED_AT);

        var dailyRanking = DailyRanking.of(game, date, List.of(player1Entry, player2Entry, player3Entry));

        //when
        List<Player> result = dailyRanking.getWinner();

        //then
        Assertions.assertThat(result).isNotEmpty();
        Assertions.assertThat(result).hasSize(1);
        Assertions.assertThat(result.getFirst()).isEqualTo(player1Entry.player());
    }

    @Test
    public void shouldReturnAllPlayedTiedForFirstAsWinnersSortedByName() {

        //given
        Game game = new Game(new GameId(1L), "game1", ScoringSystem.STANDARD, RANKING_ZONE, true);
        LocalDate date = LocalDate.of(2026, 4, 12);

        DailyEntry player1Entry = new DailyEntry(new DailyEntryId(1L), game, date, new Player(new PlayerId(1L), "Mark"), 990, SUBMITTED_AT);
        DailyEntry player2Entry = new DailyEntry(new DailyEntryId(2L), game, date, new Player(new PlayerId(2L), "Anne"), 990, SUBMITTED_AT);
        DailyEntry player3Entry = new DailyEntry(new DailyEntryId(3L), game, date, new Player(new PlayerId(3L), "Andrew"), 990, SUBMITTED_AT);
        DailyEntry player4Entry = new DailyEntry(new DailyEntryId(4L), game, date, new Player(new PlayerId(4L), "Zheng"), 900, SUBMITTED_AT);

        var dailyRanking = DailyRanking.of(game, date, List.of(player1Entry, player2Entry, player3Entry, player4Entry));

        //when
        List<Player> result = dailyRanking.getWinner();

        //then
        Assertions.assertThat(result).isNotEmpty();
        Assertions.assertThat(result).hasSize(3);
        Assertions.assertThat(result).containsExactly(player3Entry.player(), player2Entry.player(), player1Entry.player());
    }

    @Test
    public void shouldThrowExceptionWhenEntryHasDifferentGameThanRanking() {

        //given
        Game game = new Game(new GameId(1L), "game1", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Game otherGame = new Game(new GameId(2L), "game2", ScoringSystem.STANDARD, RANKING_ZONE, true);
        LocalDate date = LocalDate.of(2026, 4, 12);

        DailyEntry player1Entry = new DailyEntry(new DailyEntryId(1L), game, date, new Player(new PlayerId(1L), "Player1"), 990, SUBMITTED_AT);
        DailyEntry player2Entry = new DailyEntry(new DailyEntryId(2L), otherGame, date, new Player(new PlayerId(2L), "Player2"), 970, SUBMITTED_AT);

        //when //then
        Assertions.assertThatThrownBy(() -> DailyRanking.of(game, date, List.of(player1Entry, player2Entry)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(RANKING_ENTRY_VALIDATION_ERROR);
    }

    @Test
    public void shouldThrowExceptionWhenEntryHasDifferentDateThanRanking() {

        //given
        Game game = new Game(new GameId(1L), "game1", ScoringSystem.STANDARD, RANKING_ZONE, true);
        LocalDate date = LocalDate.of(2026, 4, 12);
        LocalDate otherDate = date.minusDays(1);

        DailyEntry player1Entry = new DailyEntry(new DailyEntryId(1L), game, date, new Player(new PlayerId(1L), "Player1"), 990, SUBMITTED_AT);
        DailyEntry player2Entry = new DailyEntry(new DailyEntryId(2L), game, otherDate, new Player(new PlayerId(2L), "Player2"), 970, SUBMITTED_AT);

        //when //then
        Assertions.assertThatThrownBy(() -> DailyRanking.of(game, date, List.of(player1Entry, player2Entry)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(RANKING_ENTRY_VALIDATION_ERROR);
    }

    @Test
    public void shouldThrowExceptionWhenEntryHasDifferentGameAndDateThanRanking() {

        //given
        Game game = new Game(new GameId(1L), "game1", ScoringSystem.STANDARD, RANKING_ZONE, true);
        Game otherGame = new Game(new GameId(2L), "game2", ScoringSystem.STANDARD, RANKING_ZONE, true);
        LocalDate date = LocalDate.of(2026, 4, 12);
        LocalDate otherDate = date.minusDays(1);

        DailyEntry player1Entry = new DailyEntry(new DailyEntryId(1L), game, date, new Player(new PlayerId(1L), "Player1"), 990, SUBMITTED_AT);
        DailyEntry player2Entry = new DailyEntry(new DailyEntryId(2L), otherGame, otherDate, new Player(new PlayerId(2L), "Player2"), 970, SUBMITTED_AT);

        //when //then
        Assertions.assertThatThrownBy(() -> DailyRanking.of(game, date, List.of(player1Entry, player2Entry)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(RANKING_ENTRY_VALIDATION_ERROR);
    }

    @ParameterizedTest
    @MethodSource("dateAndWeek")
    public void shouldReturnIsoWeekForDateAtCalendarYearBoundary(LocalDate inputDate, Week expectedWeek) {

        //given
        Game game = new Game(new GameId(1L), "game1", ScoringSystem.STANDARD, RANKING_ZONE, true);

        var dailyRanking = DailyRanking.of(game, inputDate, List.of(
                new DailyEntry(new DailyEntryId(1L), game, inputDate,
                        new Player(new PlayerId(1L), "Player1"), 990, SUBMITTED_AT)));

        //when
        Week result = dailyRanking.getWeek();

        //then
        Assertions.assertThat(result).isEqualTo(expectedWeek);
    }

    @Test
    public void shouldThrowExceptionWhenNoEntriesAreProvidedForRanking() {

        //given
        Game game = new Game(new GameId(1L), "game1", ScoringSystem.STANDARD, RANKING_ZONE, true);
        LocalDate date = LocalDate.of(2026, 4, 12);

        //when //then
        Assertions.assertThatThrownBy(() -> DailyRanking.of(game, date, List.of()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(NO_ENTRIES_VALIDATION_ERROR);

    }

    public static Stream<Arguments> dateAndWeek() {
        return Stream.of(Arguments.of(LocalDate.of(2029, 12, 31), Week.of(2030, 1)),
                Arguments.of(LocalDate.of(2027, 1, 1), Week.of(2026, 53))
        );
    }
}