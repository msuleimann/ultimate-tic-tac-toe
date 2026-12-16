package org.example.repository;

import org.example.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repository interface for {@link User} entities.
 * <p>
 * This interface extends {@link JpaRepository} to provide CRUD operations on {@link User} entities.
 * It includes methods for finding users by their username and retrieving users who have been inactive
 * since a certain date.
 * </p>
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Finds a user by their username.
     * <p>
     * This method retrieves a {@link User} entity based on the provided username.
     * </p>
     *
     * @param username the username of the user to be retrieved
     * @return the {@link User} entity with the given username
     */
    User findByUsername(String username);

    /**
     * Finds users who have been inactive since the specified date and time.
     * <p>
     * This method retrieves a list of {@link User} entities whose last activity timestamp is less than or
     * equal to the provided {@code inactiveSince} date.
     * </p>
     *
     * @param inactiveSince the {@link LocalDateTime} representing the date and time since which users are considered inactive
     * @return a list of {@link User} entities who have been inactive since the given timestamp
     */

    @Query("SELECT u FROM User u WHERE u.lastActiveAt <= :inactiveSince")
    List<User> findUsersInactiveSince(@Param("inactiveSince") LocalDateTime inactiveSince);
}
