package org.example.service;

import org.example.model.Game;
import org.example.model.Move;
import org.example.model.User;
import org.example.repository.MoveRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Service class responsible for handling game moves. This includes validating, recording,
 * and retrieving moves made by players during the game.
 */

@Service
public class MoveService {

    @Autowired
    private MoveRepository moveRepository;

    /**
     * Validates if the given position for a move is within the valid range (1-9).
     *
     * @param position The position on the game board where the player wants to make a move.
     * @return {@code true} if the position is valid (between 1 and 9), otherwise {@code false}.
     */

    public boolean validateMove(int position) {
        return position >= 1 && position <= 9;
    }

    /**
     * Records a move made by a player in the database.
     *
     * @param move The move object to be recorded, which contains information about the player and the position.
     */

    public void recordMove(Move move) {
        moveRepository.save(move);
        // System.out.println("DEBUG: Move saved for player " + move.getPlayer().getUsername() + " at position " + move.getPosition());
    }


    /**
     * Retrieves a list of all moves made in a specific game.
     *
     * @param game The game for which moves are being retrieved.
     * @return A list of moves associated with the specified game.
     */

    public List<Move> getMovesByGame(Game game) {
        return moveRepository.findByGame(game);
    }


    /**
     * Retrieves the last move made in a specific game.
     *
     * @param gameId The ID of the game for which the last move is being retrieved.
     * @return The last move made in the game, or {@code null} if no moves exist.
     */

    public Move getLastMoveByGame(Long gameId) {
        List<Move> moves = moveRepository.findByGameIdOrderByCreatedAtDesc(gameId);
        if (!moves.isEmpty()) {
            return moves.get(0);  // Return the latest move
        }
        return null;
    }

}
