package org.example.service;

import jakarta.transaction.Transactional;
import org.example.model.Game;
import org.example.model.Invitation;
import org.example.model.User;
import org.example.repository.GameRepository;
import org.example.repository.InvitationRepository;
import org.example.repository.UserRepository;
import org.hibernate.Hibernate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

/**
 * Service class that handles operations related to invitations, such as sending, accepting,
 * declining invitations, and managing the status of invitations.
 */

@Service
public class InvitationService {

    @Autowired
    private InvitationRepository invitationRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GameService gameService;

    // Send an invitation
    /**
     * Sends an invitation from one player to another.
     *
     * @param senderId The ID of the sender (the player sending the invitation).
     * @param receiverId The ID of the receiver (the player receiving the invitation).
     * @return The newly created invitation.
     * @throws IllegalArgumentException If either the sender or receiver is not found.
     */

    public Invitation sendInvitation(Long senderId, Long receiverId) {
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new IllegalArgumentException("Sender not found"));
        User receiver = userRepository.findById(receiverId)
                .orElseThrow(() -> new IllegalArgumentException("Receiver not found"));


        Invitation invitation = new Invitation();
        invitation.setSenderId(senderId);
        invitation.setReceiverId(receiverId);
        invitation.setStatus("pending");
        invitation.setToken(UUID.randomUUID().toString());

        invitationRepository.save(invitation);

        return invitation;
    }

    /**
     * Retrieves an invitation by its token.
     *
     * @param token The unique token associated with the invitation.
     * @return The invitation instance if found.
     * @throws IllegalArgumentException If the invitation is not found or has expired.
     */

    public Invitation getInvitationByToken(String token) {
        return invitationRepository.findByToken(token)
                .map(invitation -> {
                    if (invitation.getGame() != null) {
                        Hibernate.initialize(invitation.getGame()); // Ensure the game is fully initialized
                    }
                    return invitation;
                })
                .orElseThrow(() -> new IllegalArgumentException("Invitation not found or expired"));
    }

    // Respond to an invitation and initialize a game if accepted
    /**
     * Responds to an invitation, either accepting or declining it. If accepted, a new game is created.
     *
     * @param token The token of the invitation to respond to.
     * @param accept A boolean indicating whether to accept or decline the invitation.
     * @return A game instance if the invitation is accepted, otherwise null.
     * @throws IOException If an error occurs during the game creation process.
     * @throws IllegalStateException If the invitation is not in a pending state when accepting.
     */

    @Transactional
    public Game respondToInvitation(String token, boolean accept) throws IOException {
        Invitation invitation = getInvitationByToken(token);

        if (!accept) {
            invitation.setStatus("declined");
            invitationRepository.save(invitation);
            return null; // No game is created
        }

        if (!"pending".equals(invitation.getStatus())) {
            throw new IllegalStateException("Invitation is not in a pending state.");
        }

        // Check if the game already exists
        if (invitation.getGame() != null) {
            return invitation.getGame(); // Return existing game
        }

        // Accept the invitation and create a game
        invitation.setStatus("accepted");
        Game game = gameService.initializeGame(invitation.getSenderId(), invitation.getReceiverId(), invitation);
        // Ensure the board is initialized
        Hibernate.initialize(game.getBoard());

        return game;
    }

    // Check invitation status by token
    /**
     * Checks the status of an invitation based on its token.
     *
     * @param token The token of the invitation to check.
     * @return The invitation instance with the current status.
     */

    public Invitation checkInvitationStatus(String token) {
        return getInvitationByToken(token);
    }
}
