package Service;

import org.example.model.Game;
import org.example.model.Invitation;
import org.example.model.Move;
import org.example.model.User;
import org.example.repository.GameRepository;

import org.example.repository.UserRepository;
import org.example.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.jdbc.core.JdbcTemplate;


import jakarta.transaction.Transactional;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameServiceTest {

    @Mock
    private GameRepository gameRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BoardService boardService;

    @Mock
    private TurnService turnService;

    @Mock
    private UserService userService;


    @Mock
    private MoveService moveService;

    @Mock
    private JdbcTemplate jdbcTemplate;


    @InjectMocks
    private GameService gameService;

    private User player1;
    private User player2;
    private User bot;
    private Game game;
    private Invitation invitation;
    private Move move;

    @BeforeEach
    void setUp() {
        player1 = new User();
        player1.setId(1L);
        player1.setUsername("player1");

        player2 = new User();
        player2.setId(2L);
        player2.setUsername("player2");

        bot = new User();
        bot.setId(3L);
        bot.setUsername("Bot");

        game = new Game();
        game.setId(1L);
        game.setPlayer1(player1);
        game.setPlayer2(player2);
        game.setCurrentTurn(player1);
        game.setState("in-progress");

        invitation = new Invitation();
        invitation.setId(1L);
        invitation.setSenderId(1L);
        invitation.setReceiverId(2L);
        invitation.setStatus("pending");
        invitation.setToken("test-token");

        move = new Move();
        move.setId(1L);
        move.setGame(game);
        move.setPlayer(player1);
        move.setPosition(1);
        move.setCreatedAt(LocalDateTime.now());
    }

    @Test
    @Transactional
    void startGame_WithHumanOpponent_ShouldCreateGame() throws IOException {
        when(userRepository.findById(1L)).thenReturn(Optional.of(player1));
        when(userRepository.findById(2L)).thenReturn(Optional.of(player2));
        when(gameRepository.save(any(Game.class))).thenReturn(game);

        Game result = gameService.startGame(1L, 2L);

        assertNotNull(result);
        assertEquals(player1, result.getPlayer1());
        assertEquals(player2, result.getPlayer2());
        assertEquals("in-progress", result.getState());
        verify(gameRepository).save(any(Game.class));
    }

    @Test
    @Transactional
    void startGame_WithBotOpponent_ShouldCreateGameWithBot() throws IOException {
        when(userRepository.findById(1L)).thenReturn(Optional.of(player1));
        when(userService.findOrCreateBot()).thenReturn(bot);
        when(gameRepository.save(any(Game.class))).thenReturn(game);

        Game result = gameService.startGame(1L, null);

        assertNotNull(result);
        assertEquals(player1, result.getPlayer1());
        assertEquals(bot, result.getPlayer2());
        verify(gameRepository).save(any(Game.class));
    }

    @Test
    @Transactional
    void startGame_PlayerNotFound_ShouldThrowException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> gameService.startGame(1L, 2L));
    }


    @Test
    void findActiveGameByPlayerId_GameExists_ShouldReturnGame() {
        when(gameRepository.findActiveGameByPlayerId(1L)).thenReturn(Optional.of(game));

        Game result = gameService.findActiveGameByPlayerId(1L);

        assertNotNull(result);
        assertEquals(game, result);
    }

    @Test
    void findActiveGameByPlayerId_NoGame_ShouldReturnNull() {
        when(gameRepository.findActiveGameByPlayerId(1L)).thenReturn(Optional.empty());

        Game result = gameService.findActiveGameByPlayerId(1L);

        assertNull(result);
    }

    @Test
    void getGameById_GameExists_ShouldReturnGame() {
        when(gameRepository.findById(1L)).thenReturn(Optional.of(game));

        Game result = gameService.getGameById(1L);

        assertNotNull(result);
        assertEquals(game, result);
    }

    @Test
    void getGameById_GameNotFound_ShouldThrowException() {
        when(gameRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> gameService.getGameById(1L));
    }

    @Test
    void isGameOver_GameFinished_ShouldReturnTrue() {
        game.setState("finished");
        when(gameRepository.findById(1L)).thenReturn(Optional.of(game));

        boolean result = gameService.isGameOver(game);

        assertTrue(result);
    }

    @Test
    void isGameOver_GameDraw_ShouldReturnTrue() {
        game.setState("draw");
        when(gameRepository.findById(1L)).thenReturn(Optional.of(game));

        boolean result = gameService.isGameOver(game);

        assertTrue(result);
    }

    @Test
    void isGameOver_GameInProgress_ShouldReturnFalse() {
        when(gameRepository.findById(1L)).thenReturn(Optional.of(game));

        boolean result = gameService.isGameOver(game);

        assertFalse(result);
    }

    @Test
    @Transactional
    void endGame_WithWinOutcome_ShouldUpdateGameAndRecordResult() {
        Move lastMove = new Move();
        lastMove.setPlayer(player1);
        when(moveService.getLastMoveByGame(1L)).thenReturn(lastMove);
        when(gameRepository.save(any(Game.class))).thenReturn(game);

        gameService.endGame(game, "win");

        assertEquals("win", game.getState());
        verify(jdbcTemplate).update(
                "INSERT INTO game_results (game_id, winner_id, loser_id, result) VALUES (?, ?, ?, ?)",
                1L, 1L, 2L, "win"
        );
    }

    @Test
    @Transactional
    void endGame_WithLossOutcomeAgainstBot_ShouldUpdateGameAndRecordResult() {
        game.setPlayer2(bot);
        when(gameRepository.save(any(Game.class))).thenReturn(game);

        gameService.endGame(game, "loss");

        assertEquals("loss", game.getState());
        verify(jdbcTemplate).update(
                "INSERT INTO game_results (game_id, winner_id, loser_id, result) VALUES (?, ?, ?, ?)",
                1L, 3L, 1L, "win"
        );
    }

    @Test
    @Transactional
    void endGame_WithDrawOutcome_ShouldUpdateGameAndRecordResult() {
        when(gameRepository.save(any(Game.class))).thenReturn(game);

        gameService.endGame(game, "draw");

        assertEquals("draw", game.getState());
        verify(jdbcTemplate).update(
                "INSERT INTO game_results (game_id, winner_id, loser_id, result) VALUES (?, ?, ?, ?)",
                1L, null, null, "draw"
        );
    }

    @Test
    void isTurnCompleted_LastMoveByCurrentPlayer_ShouldReturnTrue() {
        when(moveService.getLastMoveByGame(1L)).thenReturn(move);

        boolean result = gameService.isTurnCompleted(game);

        assertTrue(result);
    }


    @Test
    void isTurnCompleted_LastMoveByOtherPlayer_ShouldReturnFalse() {
        Move opponentMove = new Move();
        opponentMove.setId(2L);
        opponentMove.setGame(game);
        opponentMove.setPlayer(player2);
        opponentMove.setPosition(2);
        opponentMove.setCreatedAt(LocalDateTime.now());

        when(moveService.getLastMoveByGame(1L)).thenReturn(opponentMove);

        boolean result = gameService.isTurnCompleted(game);

        assertFalse(result);
    }


    @Test
    void isTurnCompleted_NoMoves_ShouldReturnFalse() {
        when(moveService.getLastMoveByGame(1L)).thenReturn(null);

        boolean result = gameService.isTurnCompleted(game);

        assertFalse(result);
    }

    @Test
    void validateGameExists_GameExists_ShouldReturnGame() {
        when(gameRepository.findGameWithBoardById(1L)).thenReturn(Optional.of(game));

        Game result = gameService.validateGameExists(1L);

        assertEquals(game, result);
    }

    @Test
    void validateGameExists_GameNotFound_ShouldThrowException() {
        when(gameRepository.findGameWithBoardById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> gameService.validateGameExists(1L));
    }

    @Test
    void validateCurrentTurn_ValidTurn_ShouldNotThrowException() {
        gameService.validateCurrentTurn(game, player1);
        // No exception means test passes
    }

    @Test
    void validateCurrentTurn_InvalidTurn_ShouldThrowException() {
        assertThrows(IllegalStateException.class, () -> gameService.validateCurrentTurn(game, player2));
    }
}