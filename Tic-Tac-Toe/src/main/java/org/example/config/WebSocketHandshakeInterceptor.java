package org.example.config;

import org.example.repository.UserRepository;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.Map;

/**
 * Interceptor for handling the WebSocket handshake.
 * <p>
 * This class intercepts the WebSocket handshake process, extracting the user ID from
 * the query parameters to validate the user before establishing the connection.
 * </p>
 */

public class WebSocketHandshakeInterceptor implements HandshakeInterceptor {

    private final UserRepository userRepository;

    /**
     * Constructor to initialize the WebSocketHandshakeInterceptor with the user repository.
     *
     * @param userRepository the repository for accessing user data
     */

    public WebSocketHandshakeInterceptor(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Intercepts the WebSocket handshake request before the connection is established.
     * <p>
     * This method extracts the `userId` parameter from the query string of the WebSocket request,
     * validates the user ID by checking if the user exists in the database, and if valid,
     * adds the `userId` to the WebSocket session attributes.
     * </p>
     *
     * @param request the incoming HTTP request
     * @param response the response for the WebSocket handshake
     * @param wsHandler the WebSocket handler to be used after the handshake
     * @param attributes the attributes map for storing session attributes
     * @return {@code true} if the handshake is successful and the connection should proceed,
     *         {@code false} if the connection should be rejected
     */

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        // Extract userId from query parameter
        String query = request.getURI().getQuery();
        if (query != null && query.contains("userId=")) {
            String userIdParam = query.replace("userId=", "");
            try {
                Long userId = Long.parseLong(userIdParam);
                if (userRepository.findById(userId).isPresent()) {
                    attributes.put("userId", userId);
                    return true;
                }
            } catch (NumberFormatException e) {
                System.err.println("Invalid userId format: " + userIdParam);
            }
        }
        return false;
    }

    /**
     * Optional post-handshake logic.
     * <p>
     * This method is called after the WebSocket handshake is completed, but it is empty
     * as there is no additional logic needed in this case.
     * </p>
     *
     * @param request the incoming HTTP request
     * @param response the response for the WebSocket handshake
     * @param wsHandler the WebSocket handler that has been selected
     * @param exception any exception that occurred during the handshake (if applicable)
     */

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // Optional post-handshake logic
    }
}
