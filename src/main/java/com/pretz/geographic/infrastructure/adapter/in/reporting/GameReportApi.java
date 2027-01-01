package com.pretz.geographic.infrastructure.adapter.in.reporting;

import com.pretz.geographic.infrastructure.adapter.in.reporting.dto.GameResponseDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@RequestMapping("/api/reports/games")
public interface GameReportApi {

    /**
     * Returns all games with their {@code active} state, sorted alphabetically by name.
     */
    @GetMapping
    ResponseEntity<List<GameResponseDto>> getAllGames();
}
