package org.example.events;

import org.example.dto.GameDTO;
import org.springframework.context.ApplicationEvent;

/**
 * Event that is published when a game starts.
 * <p>
 * This event carries information about the game that has started, encapsulated in a GameDTO object.
 * The GameDTO contains details like the game ID, the game board, and the IDs of the two players involved.
 * </p>
 */

public class GameStartEvent extends ApplicationEvent {
    private final GameDTO gameDTO;

    /**
     * Constructs a GameStartEvent.
     * <p>
     * This constructor initializes the event with the source of the event (typically the publisher)
     * and the GameDTO object containing the details of the game that started.
     * </p>
     *
     * @param source the object that is publishing the event
     * @param gameDTO the GameDTO containing game details
     */

    public GameStartEvent(Object source, GameDTO gameDTO) {
        super(source);
        this.gameDTO = gameDTO;
    }

    /**
     * Gets the GameDTO associated with this event.
     *
     * @return the GameDTO containing the game details
     */

    public GameDTO getGameDTO() {
        return gameDTO;
    }
}