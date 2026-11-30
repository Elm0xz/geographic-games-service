package com.pretz.geographic.infrastructure.adapter.in.web.weeklyranking;

import com.pretz.geographic.infrastructure.adapter.in.web.weeklyranking.dto.FullWeeklyRankingsResponseDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.Year;

@RequestMapping("/api/weekly-ranking")
public interface WeeklyRankingApi {

    /**
     * Returns weekly rankings of all active games for the ISO week, calculating the missing ones. A calculated ranking
     * closes its week for new entries of the game. Responds with {@code 400 INVALID_DATE} when the week doesn't exist
     * or its results are not ready yet: they are from the following Monday, 8:00 AM Europe/Warsaw by default.
     */
    @GetMapping
    ResponseEntity<FullWeeklyRankingsResponseDto> getWeeklyRankings(@RequestParam Year year, @RequestParam int week);
}
