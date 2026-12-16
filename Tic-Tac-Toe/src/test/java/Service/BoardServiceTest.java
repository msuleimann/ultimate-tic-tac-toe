package Service;

import org.example.model.Game;
import org.example.model.Move;
import org.example.model.User;
import org.example.repository.GameRepository;
import org.example.repository.MoveRepository;
import org.example.service.BoardService;
import org.example.service.MoveService;
import org.example.service.TurnService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.mockito.MockitoAnnotations;
import org.mockito.junit.jupiter.MockitoExtension;


@ExtendWith(MockitoExtension.class)
class BoardServiceTest {

    @Mock
    private MoveService moveService;

    @Mock
    private TurnService turnService;

    @Mock
    private GameRepository gameRepository;

    @Mock
    private MoveRepository moveRepository;

    @InjectMocks
    private BoardService boardService;

    private Game game;
    private User player1;
    private User player2;
    private User bot;

    @BeforeEach
    void setUp() {
        player1 = new User();
        player1.setId(1L);
        player1.setUsername("Player1");

        player2 = new User();
        player2.setId(2L);
        player2.setUsername("Player2");

        bot = new User();
        bot.setId(3L);
        bot.setUsername("Bot");

        game = new Game();
        game.setId(1L);
        game.setPlayer1(player1);
        game.setPlayer2(player2);
        game.setState("in_progress");
    }

    @Test
    void getRecentMovesByGameId_ShouldReturnMovesOrderedByCreatedAtDesc() {
        Move move1 = new Move();
        move1.setId(1L);
        Move move2 = new Move();
        move2.setId(2L);

        when(moveRepository.findByGameIdOrderByCreatedAtDesc(anyLong()))
                .thenReturn(Arrays.asList(move2, move1));

        List<Move> result = boardService.getRecentMovesByGameId(1L);

        assertEquals(2, result.size());
        assertEquals(2L, result.get(0).getId());
        assertEquals(1L, result.get(1).getId());
        verify(moveRepository).findByGameIdOrderByCreatedAtDesc(1L);
    }

    @Test
    void getGameResult_NoMoves_ShouldReturnNoMovesMessage() {
        when(moveService.getMovesByGame(any(Game.class))).thenReturn(Collections.emptyList());

        String result = boardService.getGameResult(game);

        assertEquals("No moves were made. The game ended prematurely.", result);
    }


    @Test
    void makeMove_InvalidPosition_ShouldReturnFalse() {
        when(moveService.validateMove(anyInt())).thenReturn(false);

        boolean result = boardService.makeMove(game, player1, 0, false);

        assertFalse(result);
        verify(moveRepository, never()).save(any(Move.class));
    }

    @Test
    void makeMove_PositionAlreadyTaken_ShouldReturnFalse() {
        when(moveService.validateMove(anyInt())).thenReturn(true);
        when(moveService.getMovesByGame(any(Game.class)))
                .thenReturn(Collections.singletonList(createMove(player1, 1)));

        boolean result = boardService.makeMove(game, player1, 1, false);

        assertFalse(result);
        verify(moveRepository, never()).save(any(Move.class));
    }

    @Test
    void makeMove_ValidMove_ShouldReturnTrue() {
        when(moveService.validateMove(anyInt())).thenReturn(true);
        when(moveService.getMovesByGame(any(Game.class))).thenReturn(Collections.emptyList());
        when(gameRepository.save(any(Game.class))).thenReturn(game);

        boolean result = boardService.makeMove(game, player1, 1, false);

        assertTrue(result);
        verify(moveRepository).save(any(Move.class));
        verify(turnService).switchTurn(game);
    }


    @Test
    void getBotMove_NoWinningOrBlocking_ShouldReturnRandomAvailableMove() {
        // Setup board with only position 5 available
        char[] board = new char[9];
        Arrays.fill(board, 'X');
        board[4] = ' ';

        when(moveService.getMovesByGame(any(Game.class))).thenReturn(createMovesFromBoard(board, game));

        int move = boardService.getBotMove(game, bot);

        assertEquals(5, move); // Only position 5 is available
    }

    @Test
    void getBoardDisplay_ShouldReturnCorrectStringRepresentation() {
        char[] board = new char[9];
        Arrays.fill(board, ' ');
        board[0] = 'X';
        board[4] = 'O';
        board[8] = 'X';

        when(moveService.getMovesByGame(any(Game.class))).thenReturn(createMovesFromBoard(board, game));

        String expected = "X |   |  \n" +
                "--+---+--\n" +
                "  | O |  \n" +
                "--+---+--\n" +
                "  |   | X";

        assertEquals(expected, boardService.getBoardDisplay(game));
    }

    @Test
    void isWinningMove_PlayerHasWinningCombination_ShouldReturnTrue() {
        when(moveService.getMovesByGame(any(Game.class)))
                .thenReturn(Arrays.asList(
                        createMove(player1, 1),
                        createMove(player1, 2),
                        createMove(player1, 3)
                ));

        boolean result = boardService.isWinningMove(game, player1);

        assertTrue(result);
    }

    @Test
    void isWinningMove_PlayerDoesNotHaveWinningCombination_ShouldReturnFalse() {
        when(moveService.getMovesByGame(any(Game.class)))
                .thenReturn(Arrays.asList(
                        createMove(player1, 1),
                        createMove(player1, 2),
                        createMove(player2, 3)
                ));

        boolean result = boardService.isWinningMove(game, player1);

        assertFalse(result);
    }

    @Test
    void getWinningCombination_PlayerHasWinningCombination_ShouldReturnCombination() {
        when(moveService.getMovesByGame(any(Game.class)))
                .thenReturn(Arrays.asList(
                        createMove(player1, 1),
                        createMove(player1, 2),
                        createMove(player1, 3)
                ));

        Optional<String> result = boardService.getWinningCombination(game, player1);

        assertTrue(result.isPresent());
        assertEquals("[1, 2, 3]", result.get());
    }

    @Test
    void getWinningCombination_PlayerDoesNotHaveWinningCombination_ShouldReturnEmpty() {
        when(moveService.getMovesByGame(any(Game.class)))
                .thenReturn(Arrays.asList(
                        createMove(player1, 1),
                        createMove(player1, 2),
                        createMove(player2, 3)
                ));

        Optional<String> result = boardService.getWinningCombination(game, player1);

        assertFalse(result.isPresent());
    }


    @Test
    void isDraw_NotFullBoard_ShouldReturnFalse() {
        when(moveService.getMovesByGame(any(Game.class)))
                .thenReturn(Collections.singletonList(createMove(player1, 1)));

        boolean result = boardService.isDraw(game);

        assertFalse(result);
    }

    @Test
    void isDraw_WinningGame_ShouldReturnFalse() {
        when(moveService.getMovesByGame(any(Game.class)))
                .thenReturn(Arrays.asList(
                        createMove(player1, 1),
                        createMove(player1, 2),
                        createMove(player1, 3)
                ));

        boolean result = boardService.isDraw(game);

        assertFalse(result);
    }

    // Helper methods
    private List<Move> createMovesForWin(User player) {
        return Arrays.asList(
                createMove(player, 1),
                createMove(player, 2),
                createMove(player, 3)
        );
    }

    private List<Move> createMovesForDraw() {
        return Arrays.asList(
                createMove(player1, 1),
                createMove(player2, 2),
                createMove(player1, 3),
                createMove(player2, 4),
                createMove(player1, 5),
                createMove(player2, 6),
                createMove(player1, 7),
                createMove(player2, 8),
                createMove(player1, 9)
        );
    }

    private Move createMove(User player, int position) {
        Move move = new Move();
        move.setPlayer(player);
        move.setPosition(position);
        move.setGame(game);
        return move;
    }

    private List<Move> createMovesFromBoard(char[] board, Game game) {
        List<Move> moves = new ArrayList<>();
        for (int i = 0; i < board.length; i++) {
            if (board[i] != ' ') {
                Move move = new Move();
                move.setPosition(i + 1);
                move.setPlayer(board[i] == 'X' ? game.getPlayer1() : game.getPlayer2());
                move.setGame(game);
                moves.add(move);
            }
        }
        return moves;
    }
}