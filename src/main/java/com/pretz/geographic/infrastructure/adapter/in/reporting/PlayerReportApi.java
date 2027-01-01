package com.pretz.geographic.infrastructure.adapter.in.reporting;

import com.pretz.geographic.infrastructure.adapter.in.reporting.dto.PlayerResponseDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@RequestMapping("/api/reports/players")
public interface PlayerReportApi {

    /**
     * Returns all players, sorted alphabetically by name.
     */
    @GetMapping
    ResponseEntity<List<PlayerResponseDto>> getAllPlayers();
}
