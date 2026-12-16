package org.example.repository;

import org.example.model.Invitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
/**
 * Repository interface for {@link Invitation} entities.
 * <p>
 * This interface extends {@link JpaRepository} to provide CRUD operations on {@link Invitation} entities.
 * It includes a custom query to find an invitation based on a token.
 * </p>
 */

public interface InvitationRepository extends JpaRepository<Invitation, Long> {
    /**
     * Finds an invitation by its token and fetches the associated game.
     * <p>
     * This query performs a left join to fetch the game associated with the invitation, ensuring that both
     * the invitation and its associated game are retrieved together.
     * </p>
     *
     * @param token the token associated with the invitation
     * @return an {@link Optional} containing the {@link Invitation} if found, otherwise {@link Optional#empty()}
     */

    @Query("SELECT i FROM Invitation i LEFT JOIN FETCH i.game WHERE i.token = :token")
    Optional<Invitation> findByToken(@Param("token") String token);
}
