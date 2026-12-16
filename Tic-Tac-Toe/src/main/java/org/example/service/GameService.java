package org.example.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.transaction.Transactional;
import org.example.config.GameWebSocketHandler;
import org.example.dto.GameDTO;
import org.example.events.GameStartEvent;
import org.example.model.Game;
import org.example.model.Invitation;
import org.example.model.Move;
import org.example.model.User;
import org.example.repository.GameRepository;
import org.example.repository.InvitationRepository;
import org.example.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;

/**
 * Service class that manages game-related operations, including game creation, state management,
 * player turn validation, game result determination, and game end.
 */

@Service
public class GameService {

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BoardService boardService;

    @Autowired
    private TurnService turnService;

    @Autowired
    private UserService userService; // Hinzugefügt, um den Bot zu finden oder zu erstellen

    @Autowired
    private InvitationRepository invitationRepository;

    @Autowired
    private ApplicationEventPublisher eventPublisher;


    @Autowired
    private MoveService moveService;

    @Autowired
    private JdbcTemplate jdbcTemplate;


    /**
     * Starts a new game between two players, where player2 can optionally be a bot if not provided.
     *
     * @param player1Id The ID of player 1.
     * @param player2Id The ID of player 2, or null if player 2 is a bot.
     * @return The newly created game instance.
     * @throws IOException If an error occurs during the game creation process.
     */

    // startGame() for game start events for the player and the bot
    @Transactional
    public Game startGame(Long player1Id, Long player2Id) throws IOException {
        User player1 = userRepository.findById(player1Id)
                .orElseThrow(() -> new IllegalArgumentException("Player 1 not found"));
        User player2;

        if (player2Id == null) {
            player2 = userService.findOrCreateBot();  // Falls player2Id null ist, wird ein Bot erstellt
        } else {
            player2 = userRepository.findById(player2Id)
                    .orElseThrow(() -> new IllegalArgumentException("Player 2 not found"));
        }

        Game game = new Game();
        game.setPlayer1(player1);
        game.setPlayer2(player2);
        game.setCurrentTurn(player1); // Set the first turn to player1
        game.setState("in-progress");
        // Optional: explicitly initialize the board if you plan to use it elsewhere
        gameRepository.save(game);
        return game;

    }

    /**
     * Initializes a new game based on an invitation and notifies the players of the game start.
     *
     * @param player1Id The ID of player 1.
     * @param player2Id The ID of player 2.
     * @param invitation The invitation associated with the game.
     * @return The initialized game instance.
     * @throws IOException If an error occurs during the game creation process.
     */

    // initializeGame() for invitations and game start events for other players
    @Transactional
    public Game initializeGame(Long player1Id, Long player2Id, Invitation invitation) throws IOException {
        User player1 = userRepository.findById(player1Id)
                .orElseThrow(() -> new IllegalArgumentException("Player 1 not found"));
        User player2 = userRepository.findById(player2Id)
                .orElseThrow(() -> new IllegalArgumentException("Player 2 not found"));

        Game game = new Game();
        game.setPlayer1(player1);
        game.setPlayer2(player2);
        game.setCurrentTurn(player1);
        game.setState("in-progress"); // Start the game in progress
        gameRepository.save(game);

        // Link the game to the invitation
        invitation.setGame(game);
        invitationRepository.save(invitation);


        GameDTO gameDTO = new GameDTO(game);
        // Notify players that the game has started
        // Publish an event for game start
        eventPublisher.publishEvent(new GameStartEvent(this, gameDTO));

        return game;
    }

    /**
     * Finds an active game for a specific player.
     *
     * @param playerId The ID of the player.
     * @return The active game if found, otherwise null.
     */


    public Game findActiveGameByPlayerId(Long playerId) {
        return gameRepository.findActiveGameByPlayerId(playerId)
                .orElse(null); // Returns null if no active game exists
    }

    /**
     * Retrieves the game instance by its ID.
     *
     * @param gameId The ID of the game.
     * @return The game instance.
     * @throws IllegalArgumentException If the game is not found.
     */


    public Game getGameById(Long gameId) {
        return gameRepository.findById(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Game not found with ID: " + gameId));
    }

    /**
     * Checks if the game is over, either by winning, losing, or draw.
     *
     * @param game The game instance to check.
     * @return True if the game is over, otherwise false.
     */


    public boolean isGameOver(Game game) {
        // Ensure the game is up-to-date before checking its state
        game = gameRepository.findById(game.getId())
                .orElseThrow(() -> new IllegalStateException("Game not found"));

        // Check if the game is finished (means the game is won or lost) or draw
        boolean gameOver = "finished".equals(game.getState()) || "draw".equals(game.getState());

        // Debugging information
        if (gameOver) {
            // System.out.println("DEBUG: Game is over. Final state: " + game.getState());
        } else {
            // System.out.println("DEBUG: Game is still in progress. Current state: " + game.getState());
        }

        return gameOver;
    }

    /**
     * Ends the game with a specific outcome and updates the database with the result.
     *
     * @param game The game instance to end.
     * @param outcome The outcome of the game, such as "win", "loss", or "draw".
     */


    @Transactional
    public void endGame(Game game, String outcome) {
        System.out.println("Ending game with outcome: " + outcome);

        // Update the game state
        game.setState(outcome);
        gameRepository.save(game);
        gameRepository.flush();  // force flush

        User winner = null;
        User loser = null;

        switch (outcome) {
            case "win":
                // Instead of re-checking via isWinningMove(), get the last move
                Move lastMove = moveService.getLastMoveByGame(game.getId());
                if (lastMove != null) {
                    winner = lastMove.getPlayer();
                    // Assume the opponent is the other player
                    loser = winner.equals(game.getPlayer1()) ? game.getPlayer2() : game.getPlayer1();
                    // System.out.println("DEBUG: Detected win based on the last move. Winner: " + winner.getUsername());
                } else {
                    // System.err.println("DEBUG: No last move found; cannot determine winner.");
                }
                break;

            case "loss":
                if ("Bot".equals(game.getPlayer2().getUsername())) {
                    winner = game.getPlayer2();
                    loser = game.getPlayer1();
                    System.out.println("DEBUG: The bot wins!");
                }
                break;

            case "draw":
                System.out.println("DEBUG: Game ends in a draw.");
                break;

            default:
                System.err.println("Unexpected game outcome: " + outcome);
                return;
        }

        // Save the result in the database
        if (winner != null && loser != null) {
            int rows = jdbcTemplate.update(
                    "INSERT INTO game_results (game_id, winner_id, loser_id, result) VALUES (?, ?, ?, ?)",
                    game.getId(), winner.getId(), loser.getId(), "win"
            );
            // System.out.println("DEBUG: Result recorded as win for " + winner.getUsername() +
            // " against " + loser.getUsername() + ". Rows affected: " + rows);
        } else if ("draw".equals(outcome)) {
            int rows = jdbcTemplate.update(
                    "INSERT INTO game_results (game_id, winner_id, loser_id, result) VALUES (?, ?, ?, ?)",
                    game.getId(), null, null, "draw"
            );
            // System.out.println("DEBUG: Result recorded as draw. Rows affected: " + rows);
        }
    }

    /**
     * Checks if the current turn has been completed by the player.
     *
     * @param game The game instance to check.
     * @return True if the current player's turn has been completed, otherwise false.
     */

    public boolean isTurnCompleted(Game game) {
        // Get the last move made in this game
        Move lastMove = moveService.getLastMoveByGame(game.getId());

        // Check if the last move was made by the current turn's player
        if (lastMove != null && lastMove.getPlayer().equals(game.getCurrentTurn())) {
            return true;
        }
        return false;
    }

    /**
     * Validates if the game exists based on its ID.
     *
     * @param gameId The ID of the game to validate.
     * @return The game instance if it exists.
     * @throws IllegalArgumentException If the game does not exist.
     */

    public Game validateGameExists(Long gameId) {
        return gameRepository.findGameWithBoardById(gameId)
                .orElseThrow(() -> new IllegalArgumentException("Game not found with ID: " + gameId));
    }

    /**
     * Validates if the provided player is allowed to make a move on the current turn.
     *
     * @param game The game instance.
     * @param player The player who is attempting to make a move.
     * @throws IllegalStateException If it is not the player's turn.
     */

    public void validateCurrentTurn(Game game, User player) {
        if (!game.getCurrentTurn().equals(player)) {
            throw new IllegalStateException("Not your turn");
        }
    }



}
