package com.pretz.geographic.infrastructure.adapter.in.web.game.dto;

import com.pretz.geographic.application.domain.model.Game;

import java.time.ZoneId;

public record GameResponseDto(Long id, String name, ZoneId resetTimezone, boolean active) {

    public GameResponseDto(Game game) {
        this(game.gameId().id(), game.name(), game.resetTimezone(), game.active());
    }
}
