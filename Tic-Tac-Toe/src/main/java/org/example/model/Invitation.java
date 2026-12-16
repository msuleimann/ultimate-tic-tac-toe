package org.example.model;

import jakarta.persistence.*;
import org.example.model.Game;


/**
 * Represents an invitation in the system.
 * <p>
 * This class models the details of an invitation sent from one user to another for joining a game.
 * The invitation includes the sender and receiver IDs, the game associated with the invitation,
 * the invitation's status (pending, accepted, or declined), and a unique token used to respond to the invitation.
 * </p>
 */

@Entity
@Table(name = "invitations")
public class Invitation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long senderId;
    private Long receiverId;

    @OneToOne(fetch = FetchType.LAZY) // Add the relationship to Game
    @JoinColumn(name = "game_id")
    private Game game;

    private String status; // 'pending', 'accepted', 'declined'
    private String token;

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = senderId;
    }

    public Long getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(Long receiverId) {
        this.receiverId = receiverId;
    }

    public Game getGame() {
        return game;
    }

    public void setGame(Game game) {
        this.game = game;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }
}