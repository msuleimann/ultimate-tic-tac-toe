package org.example.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Initializes the database by creating necessary tables if they do not exist.
 * <p>
 * This class implements {@link CommandLineRunner}, meaning it runs automatically
 * when the Spring Boot application starts. It ensures that the required tables
 * for users, games, moves, game results, and invitations exist.
 * </p>
 */

@Component
public class DatabaseInitializer implements CommandLineRunner {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) throws Exception {
        // USER TABLE
        jdbcTemplate.execute("""
        CREATE TABLE IF NOT EXISTS users (
            id SERIAL PRIMARY KEY,
            username VARCHAR(255) UNIQUE NOT NULL,
            password VARCHAR(255) NOT NULL,
            online_status BOOLEAN DEFAULT FALSE,
            is_admin BOOLEAN DEFAULT FALSE,
            last_active_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        )
        """);
            // GAME TABLE
        jdbcTemplate.execute("""
            CREATE TABLE IF NOT EXISTS games (
                id SERIAL PRIMARY KEY,
                player1_id INT REFERENCES users(id),
                player2_id INT REFERENCES users(id),
                state VARCHAR(255) NOT NULL,
                current_turn_id INT REFERENCES users(id)
            )
        """);
        // MOVE TABLE
        jdbcTemplate.execute("""
            CREATE TABLE IF NOT EXISTS moves (
                id SERIAL PRIMARY KEY,
                game_id INT REFERENCES games(id),
                player_id INT REFERENCES users(id),
                position INT NOT NULL
            )
        """);
        // GAME RESULTS TABLE
        jdbcTemplate.execute("""
    CREATE TABLE IF NOT EXISTS game_results (
        id SERIAL PRIMARY KEY,
        game_id INT NOT NULL REFERENCES games(id) ON DELETE CASCADE,
        winner_id INT REFERENCES users(id) ON DELETE SET NULL,
        loser_id INT REFERENCES users(id) ON DELETE SET NULL,
        result VARCHAR(20) NOT NULL CHECK (result IN ('win', 'draw', 'loss')),
        game_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    )
""");
        // INVITATIONS TABLE
        jdbcTemplate.execute("""
    CREATE TABLE IF NOT EXISTS invitations (
        id SERIAL PRIMARY KEY,
        sender_id INT REFERENCES users(id),
        receiver_id INT REFERENCES users(id),
        game_id INT REFERENCES games(id) NULL,
        status VARCHAR(50) DEFAULT 'pending', -- Kann 'pending', 'accepted', 'declined' sein
        CONSTRAINT unique_game_per_invitation UNIQUE (game_id) -- Ensure one game per invitation
        
    )
""");

    }
}
