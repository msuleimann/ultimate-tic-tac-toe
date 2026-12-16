package org.example.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Represents a game entity in the system.
 * <p>
 * This class models the details of a game, including the players involved, the current turn,
 * the state of the game, and the game board. The game board is represented as a list of integers
 * corresponding to a 3x3 grid (e.g., for Tic-Tac-Toe).
 * </p>
 */

@Entity
@Table(name = "games")
public class Game {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "current_turn_id")
    private User currentTurn;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "player1_id", nullable = false)
    private User player1;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "player2_id", nullable = false)
    private User player2;

    @Column(nullable = false)
    private String state; // "initialized", "in-progress", "finished"

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "game_board", joinColumns = @JoinColumn(name = "game_id"))
    @Column(name = "board_value")
    private List<Integer> board = new ArrayList<>(Collections.nCopies(9, null)); // Proper initialization for modification

    // Getters and setters
    public List<Integer> getBoard() {
        return board;
    }

    public void setBoard(List<Integer> board) {
        this.board = new ArrayList<>(board); // Ensure the list is always modifiable
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getPlayer1() {
        return player1;
    }

    public void setPlayer1(User player1) {
        this.player1 = player1;
    }

    public User getPlayer2() {
        return player2;
    }

    public void setPlayer2(User player2) {
        this.player2 = player2;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }

    public User getCurrentTurn() {
        return currentTurn;
    }

    public void setCurrentTurn(User currentTurn) {
        this.currentTurn = currentTurn;
    }

    public User getOpponent(User player) {
        if (player.equals(player1)) {
            return player2;
        } else if (player.equals(player2)) {
            return player1;
        }
        throw new IllegalArgumentException("User is not a participant in this game.");
    }

    public Long getOpponentId(Long playerId) {
        if (player1 != null && player1.getId().equals(playerId)) {
            return player2 != null ? player2.getId() : null;
        } else if (player2 != null && player2.getId().equals(playerId)) {
            return player1 != null ? player1.getId() : null;
        }
        return null; // The player is not part of this game
    }
}