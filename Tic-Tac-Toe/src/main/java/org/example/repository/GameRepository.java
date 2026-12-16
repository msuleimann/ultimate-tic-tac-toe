package org.example.repository;

import org.example.model.Game;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

// Repository for Game entities with custom query to find a game where the given playerId is either player1 or player2
/**
 * Repository interface for {@link Game} entities.
 * <p>
 * This interface extends {@link JpaRepository} to provide CRUD operations on {@link Game} entities.
 * It also includes custom queries to find specific game records based on player ID and game state.
 * </p>
 */
public interface GameRepository extends JpaRepository<Game, Long> {

    // Custom query to find a game where the given playerId is either player1 or player2
    // @Query("SELECT g FROM Game g WHERE g.player1.id = :playerId OR g.player2.id = :playerId")
    // Optional<Game> findByPlayerId(Long playerId);
    /**
     * Finds an active game where the given player ID is either player1 or player2.
     * <p>
     * This query will only return games that are currently in progress (i.e., have a state of 'in-progress').
     * </p>
     *
     * @param playerId the ID of the player to search for
     * @return an {@link Optional} containing the active {@link Game} if found, otherwise {@link Optional#empty()}
     */
    @Query("SELECT g FROM Game g WHERE (g.player1.id = :playerId OR g.player2.id = :playerId) AND g.state = 'in-progress'")
    Optional<Game> findActiveGameByPlayerId(@Param("playerId") Long playerId);

    /**
     * Finds a game by its ID and fetches the associated game board.
     * <p>
     * This query performs a left join to fetch the board values associated with the game, ensuring that
     * the game and its board are retrieved together.
     * </p>
     *
     * @param gameId the ID of the game to search for
     * @return an {@link Optional} containing the {@link Game} with its board if found, otherwise {@link Optional#empty()}
     */
    @Query("SELECT g FROM Game g LEFT JOIN FETCH g.board WHERE g.id = :gameId")
    Optional<Game> findGameWithBoardById(@Param("gameId") Long gameId);

}
