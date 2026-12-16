package org.example.config;

import org.example.repository.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Configuration class for setting up WebSocket communication.
 * <p>
 * This class enables WebSocket support in the application and registers
 * the WebSocket handler for managing game-related interactions.
 * </p>
 */

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {

    private final GameWebSocketHandler gameWebSocketHandler;
    private final UserRepository userRepository;

    /**
     * Constructor for injecting dependencies.
     *
     * @param gameWebSocketHandler the WebSocket handler for managing game sessions
     * @param userRepository the repository for accessing user data
     */

    public WebSocketConfig(GameWebSocketHandler gameWebSocketHandler, UserRepository userRepository) {
        this.gameWebSocketHandler = gameWebSocketHandler;
        this.userRepository = userRepository;
    }

    /**
     * Bean definition for the WebSocket handshake interceptor.
     * <p>
     * This interceptor validates the WebSocket handshake request, ensuring that
     * the user is authenticated before establishing the connection.
     * </p>
     *
     * @param userRepository the repository for accessing user data
     * @return a new instance of {@link WebSocketHandshakeInterceptor}
     */

    @Bean
    public WebSocketHandshakeInterceptor webSocketHandshakeInterceptor(UserRepository userRepository) {
        return new WebSocketHandshakeInterceptor(userRepository);
    }

    /**
     * Registers WebSocket handlers.
     * <p>
     * This method adds the game WebSocket handler and applies the handshake
     * interceptor to validate user sessions before establishing a WebSocket connection.
     * </p>
     *
     * @param registry the registry for configuring WebSocket handlers
     */

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(gameWebSocketHandler, "/game")
                .addInterceptors(webSocketHandshakeInterceptor(userRepository))
                .setAllowedOrigins("*");
    }
}
