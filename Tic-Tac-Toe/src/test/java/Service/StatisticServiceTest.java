package Service;

import org.example.service.StatisticService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class StatisticServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private StatisticService statisticService;

    @Test
    void getStatistics_AdminUser_ShouldReturnAllStatistics() {
        // Mock admin check
        when(jdbcTemplate.queryForObject(
                "SELECT is_admin FROM users WHERE id = ?",
                new Object[]{1L},
                Boolean.class))
                .thenReturn(true);

        // Mock admin query results
        when(jdbcTemplate.queryForList(anyString()))
                .thenReturn(List.of(
                        Map.of(
                                "game_id", 1L,
                                "matchup", "Admin 🏆 Vs Player 💔",
                                "outcome", "win",
                                "game_date", "2023-01-01 12:00:00"
                        )
                ));

        List<Map<String, Object>> result = statisticService.getStatistics(1L);

        assertFalse(result.isEmpty());
        assertEquals(1L, result.get(0).get("game_id"));
        verify(jdbcTemplate).queryForList(anyString());
    }

    //test agin wrong
    @Test
    void getStatistics_RegularUser_ShouldReturnUserStatistics() {
        // Mock admin check
        when(jdbcTemplate.queryForObject(
                "SELECT is_admin FROM users WHERE id = ?",
                new Object[]{2L},
                Boolean.class))
                .thenReturn(false);

        // Mock user query results
        when(jdbcTemplate.queryForList(anyString(), eq(2L), eq(2L), eq(2L), eq(2L)))
                .thenReturn(List.of(
                        Map.of(
                                "game_id", 2L,
                                "matchup", "Player1 Vs Player2",
                                "outcome", "draw",
                                "game_date", "2023-01-02 13:00:00"
                        )
                ));

        List<Map<String, Object>> result = statisticService.getStatistics(2L);

        assertFalse(result.isEmpty());
        assertEquals(2L, result.get(0).get("game_id"));
    }

    @Test
    void getStatistics_UserNotFound_ShouldReturnEmptyList() {
        when(jdbcTemplate.queryForObject(
                "SELECT is_admin FROM users WHERE id = ?",
                new Object[]{3L},
                Boolean.class))
                .thenReturn(null);

        List<Map<String, Object>> result = statisticService.getStatistics(3L);

        assertTrue(result.isEmpty());
    }
}