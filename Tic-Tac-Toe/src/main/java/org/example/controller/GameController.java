package org.example.controller;

import org.example.model.Game;
import org.example.service.GameService;
import org.example.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

/**
 * Controller for handling game-related API requests.
 * <p>
 * This controller exposes endpoints to start a new game, join an existing game using a token,
 * and other game-related actions.
 * </p>
 */

@RestController
@RequestMapping("/api/games")
public class GameController {
    @Autowired
    private GameService gameService;

    @Autowired
    private UserService userService;

    /**
     * Starts a new game with the specified players.
     * <p>
     * This endpoint accepts two player IDs (the first player is mandatory, the second player is optional).
     * It calls the game service to initialize the game and returns the game object.
     * </p>
     *
     * @param player1Id the ID of the first player (required)
     * @param player2Id the ID of the second player (optional)
     * @return the initialized game object
     * @throws IOException if there is an issue starting the game
     */

    @PostMapping("/start")
    public Game startGame(@RequestParam Long player1Id, @RequestParam(required = false) Long player2Id) throws IOException {
        return gameService.startGame(player1Id, player2Id);
    }

    /**
     * Joins an existing game using a token.
     * <p>
     * This endpoint allows a player to join a game by providing a valid token.
     * If the token is valid and the game is joinable, the player joins the game.
     * </p>
     *
     * @param token the token used to join the game
     * @return a response entity indicating success or failure
     */

    @PostMapping("/games/join")
    public ResponseEntity<?> joinGameWithToken(@RequestParam String token) {
        try {
            Game game = userService.joinGameByToken(token);
            return ResponseEntity.ok("Successfully joined the game! Game ID: " + game.getId());
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }






}
