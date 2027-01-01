package com.pretz.geographic.infrastructure.adapter.in.reporting;

import com.pretz.geographic.application.port.in.GetPlayersUseCase;
import com.pretz.geographic.infrastructure.adapter.in.reporting.dto.PlayerResponseDto;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class PlayerReportController implements PlayerReportApi {

    private final GetPlayersUseCase getPlayersUseCase;

    public PlayerReportController(GetPlayersUseCase getPlayersUseCase) {
        this.getPlayersUseCase = getPlayersUseCase;
    }

    @Override
    public ResponseEntity<List<PlayerResponseDto>> getAllPlayers() {
        return ResponseEntity.ok(getPlayersUseCase.getAllPlayers().stream()
                .map(PlayerResponseDto::new).toList());
    }
}
