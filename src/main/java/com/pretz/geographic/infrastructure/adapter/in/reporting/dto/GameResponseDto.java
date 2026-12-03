package com.pretz.geographic.infrastructure.adapter.in.reporting.dto;

import com.pretz.geographic.application.domain.model.Game;

public record GameResponseDto(Long id, String name, boolean active) {

    public GameResponseDto(Game game) {
        this(game.gameId().id(), game.name(), game.active());
    }
}
