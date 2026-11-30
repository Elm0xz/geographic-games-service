package com.pretz.geographic.infrastructure.adapter.in.web.dailyranking;

import com.pretz.geographic.infrastructure.adapter.in.web.dailyranking.dto.DailyRankingResponseDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.List;

@RequestMapping("/api/daily-ranking")
public interface DailyRankingApi {

    /**
     * Returns daily rankings of all active games that have results on the date. Responds with
     * {@code 400 INVALID_DATE} when results of the date are not ready yet: they are from the next day, 8:00 AM
     * Europe/Warsaw by default.
     */
    @GetMapping
    ResponseEntity<List<DailyRankingResponseDto>> getDailyRankings(@RequestParam LocalDate date);
}
