package org.example.service;

import org.example.model.Game;
import org.example.model.Move;
import org.example.model.User;
import org.example.repository.GameRepository;
import org.example.repository.MoveRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for managing game board operations, including making moves, checking game results,
 * generating the game board display, and detecting winning or draw conditions.
 * <p>
 * This service interacts with the {@link GameRepository}, {@link MoveRepository}, {@link MoveService}, and {@link TurnService}
 * to process game moves, evaluate game outcomes, and return board state information.
 * </p>
 */

@Service
public class BoardService {

    @Autowired
    private MoveService moveService;

    @Autowired
    private TurnService turnService;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private MoveRepository moveRepository;

    /**
     * Retrieves the most recent moves for a specific game, ordered by the creation time.
     *
     * @param gameId the ID of the game for which to retrieve the moves
     * @return a list of recent moves made in the specified game, ordered by creation time in descending order
     */


    public List<Move> getRecentMovesByGameId(Long gameId) {
        return moveRepository.findByGameIdOrderByCreatedAtDesc(gameId);
    }

    /**
     * Evaluates the result of the game by checking the moves made and determining the outcome.
     * <p>
     * The possible outcomes include: "Player 1 wins!", "Player 2 wins!", "It's a draw!", or "Game is still in progress."
     * </p>
     *
     * @param game the game to evaluate
     * @return a string representing the result of the game
     */

    public String getGameResult(Game game) {
        List<Move> moves = moveService.getMovesByGame(game);

        if (moves.isEmpty()) {
            return "No moves were made. The game ended prematurely.";
        }

        // Check if Player 1 is the winner
        if (isWinningMove(game, game.getPlayer1())) {
            return "Player 1 "+ game.getPlayer1().getUsername()+" \uD83C\uDF89" +" wins!"+ " \uD83C\uDFC6 "+ "\n";
            // return "Player 1 wins!";

        }

        // Check if Player 2 is the winner
        if (isWinningMove(game, game.getPlayer2())) {
            return "Player 2 "+ game.getPlayer2().getUsername() + " \uD83C\uDF89" +" wins!"+ " \uD83C\uDFC6 "+ "\n";
            // return "Player 2 wins!";
        }

        // Check for a draw
        if (moves.size() == 9) {
            return "It's a draw!";
        }

        return "Game is still in progress.";
    }

    /**
     * Attempts to make a move for the specified player at the given position.
     * <p>
     * This method validates the move, ensures the position is not already occupied, saves the move, and then checks
     * if the game has been won or ended in a draw. If the game continues, it switches turns.
     * </p>
     *
     * @param game the game in which the move is being made
     * @param player the player making the move
     * @param position the position on the board where the move is being made
     * @param isBotOpponent whether the opponent is a bot
     * @return true if the move was successfully made and the game is updated, false otherwise
     */


    @Transactional
    public boolean makeMove(Game game, User player, int position, boolean isBotOpponent) {
        System.out.println("Attempting to make move for " + player.getUsername() + " at position " + position);

        // Validate the position
        if (!moveService.validateMove(position)) {
            System.out.println("Position is invalid. Try again.");
            return false;
        }

        // Check if the position is already taken by another move
        if (moveService.getMovesByGame(game).stream().anyMatch(move -> move.getPosition() == position)) {
            System.out.println("Position already taken. Try again.");
            return false;
        }

        // Record the move
        Move move = new Move();
        move.setGame(game);
        move.setPlayer(player);
        move.setPosition(position);
        moveRepository.save(move); // Save the move
        moveService.recordMove(move);

        System.out.println("Move recorded: " + (player.equals(game.getPlayer1()) ? 'X' : 'O') + " at position " + position);

        // Check if the move resulted in a win or draw
        if (isWinningMove(game, player) || isDraw(game)) {
            game.setState(isDraw(game) ? "draw" : "finished");
            gameRepository.save(game); // Save the game state to the database
            gameRepository.flush();  // Ensure changes are flushed
            // System.out.println("DEBUG: Game finished - Result: " + game.getState());
            return true;
        }

        // Switch turn only after a valid move
        turnService.switchTurn(game);
        gameRepository.save(game);
        gameRepository.flush();
        // System.out.println("DEBUG: Turn switched after move.");
        return true;
    }

    /**
     * Determines the best move for a bot opponent.
     * <p>
     * This method simulates the current board state and evaluates possible moves for the bot.
     * The bot will attempt to win, block the opponent from winning, or make a random move.
     * </p>
     *
     * @param game the game being played
     * @param bot the bot user making the move
     * @return the position on the board where the bot should make its move
     */

    public int getBotMove(Game game, User bot) {
        char[] board = new char[9];
        Arrays.fill(board, ' ');

        // Populate board with current moves
        List<Move> moves = moveService.getMovesByGame(game);
        for (Move move : moves) {
            board[move.getPosition() - 1] = move.getPlayer().equals(bot) ? 'O' : 'X';
        }

        List<Integer> availableMoves = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if (board[i] == ' ') {
                // Temporarily mark the cell as if the bot made the move
                board[i] = 'O';
                if (isWinningMove(game, bot)) {
                    // System.out.println("DEBUG: Bot can win by moving at position: " + (i+1));
                    return i + 1;
                }
                board[i] = 'X';
                if (isWinningMove(game, game.getPlayer1())) {
                    // System.out.println("DEBUG: Bot will block by moving at position: " + (i+1));
                    return i + 1;
                }
                board[i] = ' '; // Reset the cell
                availableMoves.add(i + 1);
            }
        }
        // System.out.println("DEBUG: Available moves for bot: " + availableMoves);
        return availableMoves.isEmpty() ? -1 : availableMoves.get(new Random().nextInt(availableMoves.size()));
    }

    /**
     * Generates a string representation of the current game board.
     * <p>
     * This method converts the game state into a readable board format that can be displayed to users.
     * </p>
     *
     * @param game the game to generate the board for
     * @return a string representation of the game board
     */


    public String getBoardDisplay(Game game) {
        char[] board = new char[9];
        Arrays.fill(board, ' ');

        List<Move> moves = moveService.getMovesByGame(game);
        for (Move move : moves) {
            if (move.getPlayer().equals(game.getPlayer1())) {
                board[move.getPosition() - 1] = 'X'; // Player 1's moves
            } else if (move.getPlayer().equals(game.getPlayer2())) {
                board[move.getPosition() - 1] = 'O'; // Player 2 or bot's moves
            }
        }

        return String.format(
                "%c | %c | %c\n--+---+--\n%c | %c | %c\n--+---+--\n%c | %c | %c",
                board[0], board[1], board[2],
                board[3], board[4], board[5],
                board[6], board[7], board[8]
        );
    }

    /**
     * Checks if the specified player has won the game.
     *
     * @param game the game being evaluated
     * @param player the player to check for a win
     * @return true if the player has won the game, false otherwise
     */

    public boolean isWinningMove(Game game, User player) {
        int[][] winningCombinations = {
                {1, 2, 3}, {4, 5, 6}, {7, 8, 9}, // Rows
                {1, 4, 7}, {2, 5, 8}, {3, 6, 9}, // Columns
                {1, 5, 9}, {3, 5, 7}             // Diagonals
        };

        List<Move> moves = moveService.getMovesByGame(game);
        Set<Integer> playerMoves = moves.stream()
                .filter(move -> move.getPlayer().equals(player))
                .map(Move::getPosition)
                .collect(Collectors.toSet());

        for (int[] combination : winningCombinations) {
            if (playerMoves.containsAll(Arrays.asList(combination[0], combination[1], combination[2]))) {
                // System.out.println(" Player " + player.getUsername() + " wins with combination " + Arrays.toString(combination));
                return true;
            }
        }

        return false;
    }
    // this method is used to get the winning combination only

    /**
     * Retrieves the winning combination of positions for a player if they have won.
     *
     * @param game the game being evaluated
     * @param player the player whose winning combination is to be retrieved
     * @return an {@link Optional} containing the winning combination if a win exists, otherwise an empty {@link Optional}
     */
    public Optional<String> getWinningCombination(Game game, User player) {
        int[][] winningCombinations = {
                {1, 2, 3}, {4, 5, 6}, {7, 8, 9},
                {1, 4, 7}, {2, 5, 8}, {3, 6, 9},
                {1, 5, 9}, {3, 5, 7}
        };

        List<Move> moves = moveService.getMovesByGame(game);
        Set<Integer> playerMoves = moves.stream()
                .filter(move -> move.getPlayer().equals(player))
                .map(Move::getPosition)
                .collect(Collectors.toSet());

        for (int[] combination : winningCombinations) {
            if (playerMoves.containsAll(Arrays.asList(combination[0], combination[1], combination[2]))) {
                return Optional.of(Arrays.toString(combination));
            }
        }
        return Optional.empty();
    }

    /**
     * Checks if the game has ended in a draw.
     * <p>
     * The game is considered a draw if all positions have been filled and neither player has won.
     * </p>
     *
     * @param game the game to check for a draw
     * @return true if the game is a draw, false otherwise
     */

    public boolean isDraw(Game game) {
        // System.out.println("DEBUG: Checking for a draw in the game.");
        List<Move> moves = moveService.getMovesByGame(game);
        boolean draw = moves.size() == 9 && !isWinningMove(game, game.getPlayer1()) && !isWinningMove(game, game.getPlayer2());
        if (draw) {
            //  System.out.println("DEBUG: The game is a draw.");
        }
        return draw;
    }
}
