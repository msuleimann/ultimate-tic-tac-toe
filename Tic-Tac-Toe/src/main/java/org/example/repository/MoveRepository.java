package org.example.repository;

import org.example.model.Game;
import org.example.model.Move;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
/**
 * Repository interface for {@link Move} entities.
 * <p>
 * This interface extends {@link JpaRepository} to provide CRUD operations on {@link Move} entities.
 * It includes methods to find moves by game and order them by the creation date.
 * </p>
 */
public interface MoveRepository extends JpaRepository<Move, Long> {

    /**
     * Finds all moves associated with a specific game.
     * <p>
     * This method retrieves all {@link Move} entities related to the given {@link Game}.
     * </p>
     *
     * @param game the {@link Game} entity whose moves are to be retrieved
     * @return a list of {@link Move} entities for the specified game
     */

    List<Move> findByGame(Game game);
    /**
     * Finds all moves associated with a specific game, ordered by their creation date in descending order.
     * <p>
     * This method retrieves all {@link Move} entities related to the given game, sorted by their creation
     * timestamp with the most recent moves first.
     * </p>
     *
     * @param gameId the ID of the game whose moves are to be retrieved
     * @return a list of {@link Move} entities for the specified game, ordered by creation date in descending order
     */
    List<Move> findByGameIdOrderByCreatedAtDesc(Long gameId); // Added method


}
