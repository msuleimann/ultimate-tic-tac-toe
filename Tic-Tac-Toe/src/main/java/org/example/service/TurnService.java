package org.example.service;

import org.example.model.Game;
import org.example.model.User;
import org.example.repository.GameRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Service class for managing player turns within a game. It handles checking if it is a player's turn,
 * and switching turns between players.
 */

@Service
public class TurnService {

    @Autowired
    private GameRepository gameRepository;


    /**
     * Checks if it's the given player's turn in the game.
     *
     * @param game The game to check.
     * @param player The player whose turn is being checked.
     * @return true if it's the player's turn, false otherwise.
     */
    public boolean isPlayerTurn(Game game, User player) {
        return game.getCurrentTurn().equals(player);
    }

    /**
     * Switches the turn to the other player in the game.
     * If it's player1's turn, it switches to player2 and vice versa.
     * The updated turn is saved to the database.
     *
     * @param game The game where the turn needs to be switched.
     */
    public void switchTurn(Game game) {
        if (game.getCurrentTurn().equals(game.getPlayer1())) {
            game.setCurrentTurn(game.getPlayer2());
        } else {
            game.setCurrentTurn(game.getPlayer1());
        }
        gameRepository.save(game); // Persist the updated turn to the database
        System.out.println("DEBUG: Switched turn to: " + game.getCurrentTurn().getUsername());

    }


}
