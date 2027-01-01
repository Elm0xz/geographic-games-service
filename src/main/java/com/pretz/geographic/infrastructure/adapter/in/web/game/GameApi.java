package com.pretz.geographic.infrastructure.adapter.in.web.game;

import com.pretz.geographic.infrastructure.adapter.in.web.game.dto.CreateGameRequestDto;
import com.pretz.geographic.infrastructure.adapter.in.web.game.dto.GameResponseDto;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@RequestMapping("/api/games")
public interface GameApi {

    /**
     * Returns active games, sorted alphabetically by name.
     */
    @GetMapping
    ResponseEntity<List<GameResponseDto>> getActiveGames();

    /**
     * Returns the game with the given id, active or not, or {@code 404 NOT_FOUND} when it doesn't exist.
     */
    @GetMapping("/{gameId}")
    ResponseEntity<GameResponseDto> getGame(@PathVariable Long gameId);

    /**
     * Creates a game. Requires the {@code SETUP} permission. The scoring system defaults to {@code STANDARD} and the
     * reset timezone (zone in which the game publishes a new puzzle at midnight, e.g. {@code Europe/Warsaw}) to the
     * ranking timezone when omitted.
     *
     * <h2>Responses</h2>
     * <ul>
     *     <li><b>201 Created</b>: the created game, with its URI in the {@code Location} header.</li>
     *     <li><b>400 Bad Request</b> ({@code VALIDATION_ERROR}, {@code MALFORMED_REQUEST}): the name is blank, longer
     *     than 50 characters or contains characters other than letters, digits, spaces and {@code _ . ' -} (it must
     *     start and end with a letter or digit), or the scoring system or the reset timezone is unknown.</li>
     *     <li><b>409 Conflict</b> ({@code RESOURCE_ALREADY_EXISTS}): a game with the same name already exists.</li>
     * </ul>
     */
    @PostMapping
    ResponseEntity<GameResponseDto> createGame(@Valid @RequestBody CreateGameRequestDto createGameRequestDto);

    /**
     * Deactivates a game. Requires the {@code SETUP} permission. An inactive game accepts no new daily entries and is
     * left out of the daily ranking for a date and of the weekly ranking calculation. Deactivation can't be undone;
     * deactivating an inactive game changes nothing.
     *
     * <h2>Responses</h2>
     * <ul>
     *     <li><b>200 OK</b>: the deactivated game.</li>
     *     <li><b>404 Not Found</b> ({@code NOT_FOUND}): the game doesn't exist.</li>
     *     <li><b>409 Conflict</b> ({@code GAME_HAS_OPEN_WEEKS}): the game has daily entries in a week whose weekly
     *     ranking hasn't been persisted yet.</li>
     * </ul>
     */
    @PostMapping("/{gameId}/deactivation")
    ResponseEntity<GameResponseDto> deactivateGame(@PathVariable Long gameId);
}
