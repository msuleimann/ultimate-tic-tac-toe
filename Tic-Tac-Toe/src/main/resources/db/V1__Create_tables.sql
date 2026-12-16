CREATE TABLE users (
                       id SERIAL PRIMARY KEY,
                       username VARCHAR(255) UNIQUE NOT NULL,
                       password VARCHAR(255) NOT NULL,
                       online_status BOOLEAN DEFAULT FALSE,
                       is_admin BOOLEAN DEFAULT FALSE,
                       last_active_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP

);

CREATE TABLE games (
                       id SERIAL PRIMARY KEY,
                       player1_id INT REFERENCES users(id),
                       player2_id INT REFERENCES users(id),
                       state VARCHAR(255) NOT NULL,
                       current_turn_id INT REFERENCES users(id)
);

CREATE TABLE moves (
                       id SERIAL PRIMARY KEY,
                       game_id INT REFERENCES games(id),
                       player_id INT REFERENCES users(id),
                       position INT NOT NULL
);

CREATE TABLE game_results (
                        id SERIAL PRIMARY KEY,
                        game_id INT NOT NULL REFERENCES games(id),
                        winner_id INT NULL REFERENCES users(id),
                        loser_id INT NULL REFERENCES users(id),
                        result VARCHAR(20) NOT NULL CHECK (result IN ('win', 'draw', 'loss')),
                        game_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE IF NOT EXISTS invitations (
                        id SERIAL PRIMARY KEY,
                        sender_id INT REFERENCES users(id),
                        receiver_id INT REFERENCES users(id),
                        game_id INT REFERENCES games(id) NULL,
                        status VARCHAR(50) DEFAULT 'pending', -- Status könnte 'pending', 'accepted', 'declined' sein
                        CONSTRAINT unique_game_per_invitation UNIQUE (game_id) -- Ensure one game per invitation

);

CREATE TABLE websocket_sessions (
                          user_id BIGINT PRIMARY KEY,
                          session_id VARCHAR(255) NOT NULL,
                          instance_id VARCHAR(255) NOT NULL
);

