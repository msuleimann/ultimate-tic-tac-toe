package org.example.controller;

import org.example.model.Invitation;
import org.example.model.User;
import org.example.service.InvitationService;
import org.example.service.StatisticService;
import org.example.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Controller for managing user-related operations, including registration, login, logout, statistics retrieval,
 * and invitations management.
 * <p>
 * This class provides endpoints for user account management (registration, login, and logout),
 * retrieving user statistics, and sending/accepting invitations for games.
 * </p>
 */

@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private StatisticService statisticService;

    @Autowired
    private InvitationService invitationService; // Use InvitationService here

    /**
     * Registers a new user with the provided username, password, and optional admin status.
     * <p>
     * This endpoint accepts the username, password, and an optional parameter to indicate whether
     * the user should be an admin. If registration is successful, a success message is returned.
     * </p>
     *
     * @param username the username of the new user
     * @param password the password of the new user
     * @param isAdmin  whether the user should be assigned admin rights (default is false)
     * @return a ResponseEntity containing a success message or an error message if the registration fails
     */



    @PostMapping("/register")
    public ResponseEntity<String> registerUser(
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam(defaultValue = "false") boolean isAdmin) {
        try {
            User user = userService.registerUser(username, password, isAdmin);
            return ResponseEntity.ok("User registered successfully: " + user.getUsername());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /**
     * Logs in a user by their username and password.
     * <p>
     * This endpoint accepts a username and password to authenticate a user. If successful, a welcome message
     * with the user's username is returned. If authentication fails, an error message is returned.
     * </p>
     *
     * @param username the username of the user attempting to log in
     * @param password the password of the user attempting to log in
     * @return a success or error message based on the login result
     */

    @PostMapping("/login")
    public String loginUser(@RequestParam String username, @RequestParam String password) {
        try {
            User user = userService.loginUser(username, password);
            return "Login successful. Welcome, " + user.getUsername() + "!";
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    /**
     * Logs out a user by their user ID.
     * <p>
     * This endpoint logs out a user based on their user ID. A success message is returned upon successful logout,
     * or an error message if the user is not found or logout fails.
     * </p>
     *
     * @param userId the ID of the user to log out
     * @return a success or error message based on the logout result
     */

    @PostMapping("/logout")
    public String logoutUser(@RequestParam Long userId) {
        try {
            User user = userService.findUserById(userId);
            userService.logoutUser(user);
            return "User logged out successfully: " + user.getUsername();
        } catch (IllegalArgumentException e) {
            return e.getMessage();
        }
    }

    /**
     * Retrieves statistics for a specific user by their user ID.
     * <p>
     * This endpoint returns a list of statistics for the user identified by the provided user ID.
     * The statistics are returned as a list of key-value pairs (maps).
     * </p>
     *
     * @param userId the ID of the user whose statistics are being requested
     * @return a list of statistics for the user
     */

    @GetMapping("/{userId}/statistics")
    public List<Map<String, Object>> getUserStatistics(@PathVariable Long userId) {
        return statisticService.getStatistics(userId);
    }

    /**
     * Sends an invitation from one user to another for a game.
     * <p>
     * This endpoint allows a user to invite another user to a game by providing the receiver's user ID.
     * If the invitation is successful, the invitation object is returned. If there is an error (e.g., invalid user IDs),
     * an error message is returned.
     * </p>
     *
     * @param userId     the ID of the user sending the invitation
     * @param receiverId the ID of the user receiving the invitation
     * @return the invitation object or an error message if the invitation fails
     */

    @PostMapping("/{userId}/invite")
    public ResponseEntity<?> inviteUser(@PathVariable Long userId, @RequestParam Long receiverId) {
        try {
            Invitation invitation = invitationService.sendInvitation(userId, receiverId);
            return ResponseEntity.ok(invitation);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    /**
     * Responds to an invitation to join a game.
     * <p>
     * This endpoint allows a user to respond to an invitation by either accepting or rejecting it.
     * The response is based on the provided token and accept parameter.
     * </p>
     *
     * @param token  the token representing the invitation
     * @param accept whether the invitation is accepted or rejected
     * @return a ResponseEntity indicating the success or failure of the operation
     * @throws IOException if an error occurs while processing the invitation response
     */

    @PostMapping("/invitations/respond")
    public ResponseEntity<?> respondToInvitation(@RequestParam String token, @RequestParam boolean accept) {
        try {
            invitationService.respondToInvitation(token, accept);
            return ResponseEntity.ok().build();
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }



}
