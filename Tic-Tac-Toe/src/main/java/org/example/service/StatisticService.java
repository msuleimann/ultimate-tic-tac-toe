package org.example.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

/**
 * Service class for retrieving game statistics for users. The statistics depend on the user's
 * role (admin or regular user) and return details such as matchups, outcomes, and game dates.
 */

@Service
public class StatisticService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    /**
     * Retrieves game statistics for a given user. The statistics include matchups, results, and game dates.
     * The returned data differs based on whether the user is an admin or a regular user.
     *
     * Admin users can access all game statistics, while regular users can only see their own game statistics.
     *
     * @param userId The ID of the user for whom the statistics are being retrieved.
     * @return A list of maps where each map represents a game result, including matchup, outcome, and game date.
     */

    public List<Map<String, Object>> getStatistics(Long userId) {
        Boolean isAdmin = jdbcTemplate.queryForObject(
                "SELECT is_admin FROM users WHERE id = ?",
                new Object[]{userId},
                Boolean.class);

        String sql;
        if (isAdmin != null && isAdmin) {
            // SQL for admin: fetch all game statistics including symbols
            sql = """
            SELECT gr.game_id, 
                   CASE 
                       WHEN gr.winner_id = g.player1_id THEN CONCAT(u1.username, ' 🏆 Vs ', u2.username, ' 💔') 
                       WHEN gr.winner_id = g.player2_id THEN CONCAT(u2.username, ' 🏆 Vs ', u1.username, ' 💔') 
                       ELSE CONCAT(u1.username, ' Vs ', u2.username) 
                   END AS matchup, 
                   gr.result AS outcome, 
                   TO_CHAR(gr.game_date, 'YYYY-MM-DD HH24:MI:SS') AS game_date
            FROM game_results gr
            JOIN games g ON gr.game_id = g.id
            LEFT JOIN users u1 ON g.player1_id = u1.id
            LEFT JOIN users u2 ON g.player2_id = u2.id
            ORDER BY gr.game_date DESC
            """;
            return jdbcTemplate.queryForList(sql);
        } else {
            // SQL for regular users: fetch only their statistics with symbols
            sql = """
            SELECT gr.game_id,
                   CASE
                       WHEN gr.winner_id = g.player1_id THEN CONCAT(u1.username, ' 🏆 Vs ', u2.username, ' 💔') 
                       WHEN gr.winner_id = g.player2_id THEN CONCAT(u2.username, ' 🏆 Vs ', u1.username, ' 💔') 
                       ELSE CONCAT(u1.username, ' Vs ', u2.username) 
                   END AS matchup, 
                   gr.result AS outcome, 
                   TO_CHAR(gr.game_date, 'YYYY-MM-DD HH24:MI:SS') AS game_date
            FROM game_results gr
            JOIN games g ON gr.game_id = g.id
            LEFT JOIN users u1 ON g.player1_id = u1.id
            LEFT JOIN users u2 ON g.player2_id = u2.id
            WHERE gr.winner_id = ? OR gr.loser_id = ? OR g.player1_id = ? OR g.player2_id = ?
            ORDER BY gr.game_date DESC
            """;
            return jdbcTemplate.queryForList(sql, userId, userId, userId, userId);
        }
    }
}