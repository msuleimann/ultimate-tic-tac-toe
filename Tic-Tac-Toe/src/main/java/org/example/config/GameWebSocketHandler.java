package org.example.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.dto.GameDTO;
import org.example.events.GameStartEvent;
import org.example.model.Game;
import org.example.model.Invitation;
import org.example.model.User;
import org.example.repository.GameRepository;
import org.example.repository.UserRepository;
import org.example.service.*;
import java.util.Map;

import org.hibernate.Hibernate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * WebSocket handler for managing real-time game interactions.
 * <p>
 * This class handles WebSocket connections, message exchanges between players,
 * and game state updates. It also integrates with Redis for real-time event broadcasting.
 * </p>
 */

@Component
public class GameWebSocketHandler extends TextWebSocketHandler {

    @Autowired
    private GameService gameService;

    @Autowired
    private UserService userService;

    @Autowired
    private BoardService boardService;

    @Autowired
    private TurnService turnService;

    @Autowired
    private ObjectMapper objectMapper;

    /*@Autowired
    private GameSynchronizationService gameSyncService;*/

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private InvitationService invitationService; // Use InvitationService here

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RedisTemplate<String, String> redisTemplate;

    private Game currentGame; // Define the current game at the class level



    private static final ConcurrentHashMap<Long, WebSocketSession> userSessions = new ConcurrentHashMap<>();
    private static final Logger logger = LoggerFactory.getLogger(GameWebSocketHandler.class);

    private final ScheduledExecutorService timeoutScheduler = Executors.newSingleThreadScheduledExecutor();

    /**
     * Handles a new WebSocket connection.
     *
     * @param session the established WebSocket session
     */
    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        // Retrieve the userId from session attributes
        Long userId = (Long) session.getAttributes().get("userId");
        if (userId != null) {
            userSessions.put(userId, session);
            logger.info("WebSocket connection established for user ID: {}", userId);
        } else {
            logger.warn("WebSocket connection established without userId. Closing session.");
            try {
                session.close(CloseStatus.BAD_DATA);
            } catch (IOException e) {
                logger.error("Error closing session without userId: {}", e.getMessage());
            }
        }
    }

    /**
     * Handles WebSocket disconnection.
     *
     * @param session the WebSocket session
     * @param status  the close status
     */
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = Long.valueOf(session.getAttributes().get("userId").toString());
        userSessions.remove(userId);
        logger.info("Connection closed for user ID: {}", userId);

        Game game = gameService.findActiveGameByPlayerId(userId);
        if (game != null) {
            game.setState("disconnected");
            gameRepository.save(game);

            Long opponentId = game.getOpponentId(userId);
            WebSocketSession opponentSession = userSessions.get(opponentId);
            if (opponentSession != null && opponentSession.isOpen()) {
                try {
                    opponentSession.sendMessage(new TextMessage("Your opponent has disconnected. The game is paused."));
                } catch (IOException e) {
                    logger.error("Error notifying opponent about disconnection: {}", e.getMessage());
                }
            }
        }
    }

    /**
     * Handles incoming WebSocket messages.
     *
     * @param session the WebSocket session
     * @param message the received message
     */
    @Override
    public void handleTextMessage(WebSocketSession session, TextMessage message) {
        try {
            String payload = message.getPayload();
            WebSocketMessage webSocketMessage = objectMapper.readValue(payload, WebSocketMessage.class);

            switch (webSocketMessage.getType()) {
                case "INVITE":
                    handleInvite(session, webSocketMessage);
                    break;
                case "RESPOND_INVITE":
                    handleInvitationResponse(session, webSocketMessage);
                    break;
                case "MOVE":
                    handleMove(session, webSocketMessage);
                    break;
                default:
                    session.sendMessage(new TextMessage("Unsupported message type: " + webSocketMessage.getType()));
            }
        } catch (IOException e) {
            logger.error("Error handling WebSocket message: {}", e.getMessage(), e);
            try {
                session.sendMessage(new TextMessage("Error processing your request: " + e.getMessage()));
            } catch (IOException ex) {
                logger.error("Error sending error message to client: {}", ex.getMessage(), ex);
            }
        }
    }

    /**
     * Notifies both players of game updates using WebSocket.
     *
     * @param gameDTO     the game data transfer object
     * @param messageType the type of message
     * @param data        additional data to send
     */
    public void notifyPlayers(GameDTO gameDTO, String messageType, Object data) {
        WebSocketSession session1 = userSessions.get(gameDTO.getPlayer1Id());
        WebSocketSession session2 = userSessions.get(gameDTO.getPlayer2Id());

        String jsonData;
        try {
            jsonData = objectMapper.writeValueAsString(Map.of(
                    "type", messageType,
                    "data", data
            ));
        } catch (IOException e) {
            logger.error("Error serializing WebSocket message: {}", e.getMessage());
            return;
        }

        try {
            if (session1 != null && session1.isOpen()) {
                session1.sendMessage(new TextMessage(jsonData));
            }
            if (session2 != null && session2.isOpen()) {
                session2.sendMessage(new TextMessage(jsonData));
            }
        } catch (IOException e) {
            logger.error("Error sending WebSocket message to players: {}", e.getMessage());
        }
    }

    /**
     * Broadcasts the updated game state to both players.
     *
     * @param gameDTO the game data transfer object
     */
    public void broadcastGameUpdate(GameDTO gameDTO) {
        notifyPlayers(gameDTO, "GAME_UPDATE", gameDTO);
    }
    /**
     * Listener for Redis events.
     */
    @EventListener
    public void handleRedisMessage(String message) {
        try {
            Game updatedGame = objectMapper.readValue(message, Game.class);
            broadcastGameUpdate(new GameDTO(updatedGame));
        } catch (Exception e) {
            logger.error("Failed to process Redis message: {}", e.getMessage());
        }
    }

    /**
     * Handles an invitation.
     */
    private void handleInvite(WebSocketSession session, WebSocketMessage message) throws IOException {
        Invitation invitation = invitationService.sendInvitation(message.getSenderId(), message.getReceiverId());
        // notifyPlayers(invitation.getGame(), "INVITE", invitation); // No error now
        notifyPlayers(new GameDTO(invitation.getGame()), "INVITE", invitation); // Use the GameDTO from the invitation
    }


    /**
     * Handles invitation response.
     */
    private void handleInvitationResponse(WebSocketSession session, WebSocketMessage message) throws IOException {
        if (message.isAccept()) {
            Game game = invitationService.respondToInvitation(message.getToken(), true);
            if (game != null) {
                broadcastGameUpdate(new GameDTO(game));
            }
        } else {
            session.sendMessage(new TextMessage("Invitation declined"));
        }
    }

    /**
     * Handles a move made by a player.
     */
    private void handleMove(WebSocketSession session, WebSocketMessage message) {
        try {
            Game game = gameService.validateGameExists(message.getGameId());
            User player = userService.validatePlayerExists(message.getSenderId());
            gameService.validateCurrentTurn(game, player);

            if (boardService.makeMove(game, player, message.getPosition(), false)) {
                turnService.switchTurn(game);
                gameRepository.save(game);
                broadcastGameUpdate(new GameDTO(game));
            } else {
                session.sendMessage(new TextMessage("Invalid move. Try again."));
            }
        } catch (Exception e) {
            logger.error("Error processing move: {}", e.getMessage());
            try {
                session.sendMessage(new TextMessage(e.getMessage()));
            } catch (IOException ex) {
                logger.error("Error sending error message to client: {}", ex.getMessage());
            }
        }
    }

    @EventListener
    public void handleGameStart(GameStartEvent event) throws InterruptedException {
        GameDTO gameDTO = event.getGameDTO(); // Use the GameDTO from the event
        broadcastGameUpdate(gameDTO); // Pass the GameDTO to the broadcast method
    }

    @EventListener
    public void onRedisMessage(String message) {
        System.out.println("Received message from Redis: " + message);
    }

    private void handlePlayerTimeout(Game game, Long currentPlayerId) {
        timeoutScheduler.schedule(() -> {
            if (!gameService.isTurnCompleted(game)) {
                System.out.println("Player " + currentPlayerId + " did not respond in time. Skipping their turn.");
                turnService.switchTurn(game);
                gameRepository.save(game);
                // notifyPlayers(game, "TIMEOUT", currentPlayerId);
                notifyPlayers(new GameDTO(game), "TIMEOUT", currentPlayerId); // Use the GameDTO from the game
            }
        }, 30, TimeUnit.SECONDS);
    }



    // Innere Klasse für WebSocket-Nachrichten (JSON)
    private static class WebSocketMessage {
        private String type;
        private Long gameId;
        private Long senderId;
        private Long receiverId;
        private boolean accept;
        private int position;
        private String token;  // Token used in WebSocket communication

        // Getter und Setter
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public Long getGameId() { return gameId; }
        public void setGameId(Long gameId) { this.gameId = gameId; }
        public Long getSenderId() { return senderId; }
        public void setSenderId(Long senderId) { this.senderId = senderId; }
        public Long getReceiverId() { return receiverId; }
        public void setReceiverId(Long receiverId) { this.receiverId = receiverId; }
        public boolean isAccept() { return accept; }
        public void setAccept(boolean accept) { this.accept = accept; }
        public int getPosition() { return position; }
        public void setPosition(int position) { this.position = position; }
        public String getToken() { return token; }
        public void setToken(String token) { this.token = token; }  // Setter for the token

    }
}
