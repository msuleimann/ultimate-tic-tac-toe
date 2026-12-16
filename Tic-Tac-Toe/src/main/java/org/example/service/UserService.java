package org.example.service;

import jakarta.transaction.Transactional;
import org.eclipse.paho.client.mqttv3.logging.LoggerFactory;
import org.example.dto.GameDTO;
import org.example.events.GameStartEvent;
import org.example.model.Game;
import org.example.model.User;
import org.example.repository.GameRepository;
import org.example.repository.InvitationRepository;
import org.example.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Lazy;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.http.ResponseEntity;
import org.example.model.Invitation;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID; // Import UUID for generating unique tokens

import java.util.Optional;
import java.util.UUID;
import java.util.logging.Logger;
/**
 * Service class for managing user operations, including registration, login, logout,
 * user status management, and game interactions.
 */
@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InvitationRepository invitationRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private ApplicationEventPublisher eventPublisher;


    private GameService gameService;

    // Create a bean instance of the password encoder
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    /**
     * Registers a new user in the system.
     *
     * @param username The username of the user to register.
     * @param password The password of the user to register.
     * @param isAdmin Flag indicating whether the user is an admin.
     * @return The newly registered User object.
     * @throws IllegalArgumentException if the username already exists or contains only digits.
     */

    public User registerUser(String username, String password, boolean isAdmin) {

        // Check if the username is composed only of digits.
        if (username.matches("\\d+")) {
            throw new IllegalArgumentException("Username cannot be only numeric.");
        }

        User existingUser = userRepository.findByUsername(username);
        if (existingUser != null) {
            throw new IllegalArgumentException("Username already exists.");
        }


        // Encrypt the password using BCrypt
        String encodedPassword = passwordEncoder.encode(password);

        User user = new User();
        user.setUsername(username);
        user.setPassword(encodedPassword);
        user.setOnlineStatus(true);
        user.setAdmin(isAdmin); // Set the admin flag based on the parameter
        user.setLastActiveAt(LocalDateTime.now()); // Zeitstempel aktualisieren
        return userRepository.save(user);
    }

    /**
     * Logs in a user by checking the username and password.
     *
     * @param username The username of the user to log in.
     * @param password The password of the user to log in.
     * @return The logged-in User object.
     * @throws IllegalArgumentException if the username does not exist or the password is incorrect.
     */

    public User loginUser(String username, String password) {
        // Benutzer nach Username suchen
        User user = userRepository.findByUsername(username);

        // Validierung: Benutzer nicht gefunden oder Passwort falsch
        if (user == null) {
            throw new IllegalArgumentException("Username does not exist.");
        }

        // Compare the raw password with the encoded password
        if (!passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("Invalid password.");
        }

        user.setOnlineStatus(true); // Online-Status setzen und speichern in der Datenbank
        user.setLastActiveAt(LocalDateTime.now()); // Zeitstempel aktualisieren
        userRepository.save(user); // Speichern in der Datenbank
        return user; // Rückgabe des aktualisierten Benutzers
    }

    /**
     * Logs out the given user and sets their online status to false.
     *
     * @param user The user to log out.
     */

    // User logout und OnileStatus auf false setzen
    public void logoutUser(User user) {
        user.setOnlineStatus(false);
        userRepository.save(user);
        // determine the loutout
        System.out.println("See you soon, " + user.getUsername() + "!");

    }

    // heartBeat method

    /**
     * Der Client sendet regelmäßig “Ping”-Nachrichten an den Server,
     * um zu zeigen, dass er noch aktiv ist.
     * Der Server prüft regelmäßig, ob ein Client seit einer bestimmten Zeit inaktiv ist.
     * Wenn ja, wird der Online-Status des Benutzers auf “false” gesetzt.
     * wenn nein, wird der Online-Status des Benutzers auf “true” gesetzt.
     */
    @Scheduled(fixedRate = 60000) // Alle 60 Sekunden
    public void checkUserActivity() {
        LocalDateTime inactiveSince = LocalDateTime.now().minusMinutes(5); // Schwelle für Inaktivität
        List<User> inactiveUsers = userRepository.findUsersInactiveSince(inactiveSince);

        for (User user : inactiveUsers) {
            user.setOnlineStatus(false); // Benutzer offline setzen
            userRepository.save(user);   // Speichern in der Datenbank
        }
    }

    // Update the last active time of a user
    /**
     * Updates the last active time of a user.
     *
     * @param user The user whose last active time needs to be updated.
     */

    public void updateLastActiveAt(User user) {
        user.setLastActiveAt(LocalDateTime.now());
        userRepository.save(user);
    }

    /**
     * Finds a user by their ID.
     *
     * @param id The ID of the user.
     * @return The user with the specified ID.
     * @throws IllegalArgumentException if the user with the given ID is not found.
     */

    public User findUserById(Long id) {
        return userRepository.findById(id).orElseThrow(() ->
                new IllegalArgumentException("User with id " + id + " not found."));
    }

    /**
     * Finds a user by their username.
     *
     * @param username The username of the user.
     * @return The user with the specified username.
     */

    public User findUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }


    /**
     * Finds or creates a bot user with the username "Bot".
     *
     * @return The bot user.
     */

    public User findOrCreateBot() {
        User bot = userRepository.findByUsername("Bot");
        if (bot == null) {
            bot = new User();
            bot.setUsername("Bot");
            bot.setPassword("botpassword");
            bot.setOnlineStatus(true); // Bot is "online" all the time
            userRepository.save(bot);
        }
        return bot;
    }

    /**
     * Joins a game by the invitation token.
     *
     * @param token The invitation token to join the game.
     * @return The game that the player joins.
     * @throws IllegalArgumentException if the invitation is not found or expired.
     */

    @Transactional
    public Game joinGameByToken(String token) {
        Invitation invitation = invitationRepository.findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("Invitation not found or expired"));

        // Accept the invitation if it's still pending
        if ("pending".equals(invitation.getStatus())) {
            invitation.setStatus("accepted");
            invitationRepository.save(invitation);
        }

        Game game = invitation.getGame();
        // Ensure game state and current turn are initialized correctly
        if (!"in-progress".equals(game.getState())) {
            game.setState("in-progress");
            if (game.getCurrentTurn() == null) {
                game.setCurrentTurn(game.getPlayer1());
            }
            gameRepository.save(game); // Only save if state changes
        }

        return game;
    }

    /**
     * Validates that a player exists by their ID.
     *
     * @param playerId The ID of the player.
     * @return The player if they exist.
     * @throws IllegalArgumentException if the player does not exist.
     */


    public User validatePlayerExists(Long playerId) {
        return userRepository.findById(playerId)
                .orElseThrow(() -> new IllegalArgumentException("Player not found with ID: " + playerId));
    }

    /**
     * Retrieves all players in the system.
     *
     * @return A list of all players.
     */

    public List<User> getAllPlayers() {
        // Return all players from the database.
        // (You may wish to exclude admin users or add additional filtering in a real application.)
        return userRepository.findAll();
    }

    /**
     * Deletes a player by their ID.
     *
     * @param id The ID of the player to delete.
     * @throws IllegalArgumentException if the player does not exist.
     */

    public void deletePlayerById(Long id) {
        // Optionally, you can check if the user exists first.
        if (!userRepository.existsById(id)) {
            throw new IllegalArgumentException("Player with ID " + id + " does not exist.");
        }
        userRepository.deleteById(id);
    }
}

