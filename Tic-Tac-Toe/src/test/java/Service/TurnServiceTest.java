package Service;

import org.example.model.Game;
import org.example.model.User;
import org.example.repository.GameRepository;
import org.example.service.TurnService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TurnServiceTest {

    @Mock
    private GameRepository gameRepository;

    @InjectMocks
    private TurnService turnService;

    private Game game;
    private User player1;
    private User player2;

    @BeforeEach
    void setUp() {
        player1 = new User();
        player1.setId(1L);
        player1.setUsername("player1");

        player2 = new User();
        player2.setId(2L);
        player2.setUsername("player2");

        game = new Game();
        game.setId(1L);
        game.setPlayer1(player1);
        game.setPlayer2(player2);
        game.setCurrentTurn(player1); // Player1 starts first
    }

    @Test
    void isPlayerTurn_WhenPlayerIsCurrentTurn_ShouldReturnTrue() {
        assertTrue(turnService.isPlayerTurn(game, player1));
    }

    @Test
    void isPlayerTurn_WhenPlayerIsNotCurrentTurn_ShouldReturnFalse() {
        assertFalse(turnService.isPlayerTurn(game, player2));
    }

    @Test
    void switchTurn_FromPlayer1_ShouldSwitchToPlayer2() {
        // Initial state
        assertEquals(player1, game.getCurrentTurn());

        // Execute
        turnService.switchTurn(game);

        // Verify
        assertEquals(player2, game.getCurrentTurn());
        verify(gameRepository).save(game);
    }

    @Test
    void switchTurn_FromPlayer2_ShouldSwitchToPlayer1() {
        // Setup - start with player2's turn
        game.setCurrentTurn(player2);

        // Execute
        turnService.switchTurn(game);

        // Verify
        assertEquals(player1, game.getCurrentTurn());
        verify(gameRepository).save(game);
    }

    @Test
    void switchTurn_ShouldPersistChanges() {
        turnService.switchTurn(game);

        verify(gameRepository, times(1)).save(game);
    }

    @Test
    void switchTurn_WithNullGame_ShouldThrowException() {
        assertThrows(NullPointerException.class, () -> turnService.switchTurn(null));
    }
}