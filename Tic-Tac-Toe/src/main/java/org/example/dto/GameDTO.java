package org.example.dto;

import org.example.model.Game;

import java.util.ArrayList;
import java.util.List;


/**
 * Data Transfer Object (DTO) for the Game entity.
 * <p>
 * This class is used to transfer data related to a game between different layers of the application.
 * It contains the game ID, the game board, and the IDs of the two players involved in the game.
 * </p>
 */

/**
 * Datenübertragungsobjekt (DTO) für die Spiel-Entität.
 * <p>
 * Diese Klasse wird verwendet, um Spieldaten zwischen verschiedenen Schichten der Anwendung zu übertragen.
 * Sie enthält die Spiel-ID, das Spielfeld und die IDs der beiden am Spiel beteiligten Spieler.
 * </p>
 */

public class GameDTO {
    private Long id;
    private List<Integer> board;
    private Long player1Id; // Add player 1 ID
    private Long player2Id; // Add player 2 ID

    /**
     * Constructs a GameDTO object using a Game entity.
     * <p>
     * The constructor maps the Game entity's fields to the corresponding fields in the DTO.
     * </p>
     *
     * @param game the Game entity from which data is extracted
     */


    public GameDTO(Game game) {
        this.id = game.getId();
        this.board = new ArrayList<>(game.getBoard());
        this.player1Id = game.getPlayer1().getId();
        this.player2Id = game.getPlayer2().getId();
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public List<Integer> getBoard() {
        return board;
    }

    public void setBoard(List<Integer> board) {
        this.board = board;
    }

    public Long getPlayer1Id() {
        return player1Id;
    }

    public void setPlayer1Id(Long player1Id) {
        this.player1Id = player1Id;
    }

    public Long getPlayer2Id() {
        return player2Id;
    }

    public void setPlayer2Id(Long player2Id) {
        this.player2Id = player2Id;
    }
}