package Service;

import org.example.model.Game;
import org.example.model.Move;
import org.example.model.User;
import org.example.repository.MoveRepository;
import org.example.service.MoveService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MoveServiceTest {

    @Mock
    private MoveRepository moveRepository;

    @InjectMocks
    private MoveService moveService;

    private Game game;
    private User player;
    private Move move1;
    private Move move2;

    @BeforeEach
    void setUp() {
        game = new Game();
        game.setId(1L);

        player = new User();
        player.setId(1L);
        player.setUsername("testPlayer");

        move1 = new Move();
        move1.setId(1L);
        move1.setGame(game);
        move1.setPlayer(player);
        move1.setPosition(1);
        move1.setCreatedAt(LocalDateTime.now().minusMinutes(5));

        move2 = new Move();
        move2.setId(2L);
        move2.setGame(game);
        move2.setPlayer(player);
        move2.setPosition(2);
        move2.setCreatedAt(LocalDateTime.now());
    }

    @Test
    void validateMove_ValidPosition_ShouldReturnTrue() {
        assertTrue(moveService.validateMove(1));
        assertTrue(moveService.validateMove(5));
        assertTrue(moveService.validateMove(9));
    }

    @Test
    void validateMove_InvalidPosition_ShouldReturnFalse() {
        assertFalse(moveService.validateMove(0));
        assertFalse(moveService.validateMove(10));
        assertFalse(moveService.validateMove(-1));
    }

    @Test
    void recordMove_ShouldSaveMove() {
        moveService.recordMove(move1);

        verify(moveRepository).save(move1);
    }

    @Test
    void getMovesByGame_WithMoves_ShouldReturnMoveList() {
        when(moveRepository.findByGame(game)).thenReturn(Arrays.asList(move1, move2));

        List<Move> result = moveService.getMovesByGame(game);

        assertEquals(2, result.size());
        verify(moveRepository).findByGame(game);
    }

    @Test
    void getMovesByGame_NoMoves_ShouldReturnEmptyList() {
        when(moveRepository.findByGame(game)).thenReturn(Collections.emptyList());

        List<Move> result = moveService.getMovesByGame(game);

        assertTrue(result.isEmpty());
        verify(moveRepository).findByGame(game);
    }

    @Test
    void getLastMoveByGame_WithMoves_ShouldReturnLatestMove() {
        when(moveRepository.findByGameIdOrderByCreatedAtDesc(game.getId()))
                .thenReturn(Arrays.asList(move2, move1)); // Sorted by createdAt desc

        Move result = moveService.getLastMoveByGame(game.getId());

        assertNotNull(result);
        assertEquals(move2.getId(), result.getId());
        verify(moveRepository).findByGameIdOrderByCreatedAtDesc(game.getId());
    }

    @Test
    void getLastMoveByGame_NoMoves_ShouldReturnNull() {
        when(moveRepository.findByGameIdOrderByCreatedAtDesc(game.getId()))
                .thenReturn(Collections.emptyList());

        Move result = moveService.getLastMoveByGame(game.getId());

        assertNull(result);
        verify(moveRepository).findByGameIdOrderByCreatedAtDesc(game.getId());
    }
}