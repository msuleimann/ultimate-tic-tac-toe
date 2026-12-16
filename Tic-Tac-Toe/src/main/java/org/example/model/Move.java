package org.example.model;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * Represents a move made by a player in a game.
 * <p>
 * This class records the details of a move made by a player, including the game associated with the move,
 * the player who made the move, the position on the game board where the move was made (1-9 for a Tic-Tac-Toe grid),
 * and the time the move was created.
 * </p>
 */

@Entity
@Table(name = "moves")
public class Move {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    private Game game;

    @ManyToOne
    private User player;

    @Column(nullable = false)
    private int position; // 1-9 for Tic-Tac-Toe grid

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now(); // Defaults to the current time


    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Game getGame() {
        return game;
    }

    public void setGame(Game game) {
        this.game = game;
    }

    public User getPlayer() {
        return player;
    }

    public void setPlayer(User player) {
        this.player = player;
    }

    public int getPosition() {
        return position;
    }

    public void setPosition(int position) {
        this.position = position;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
