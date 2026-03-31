package rip.snake.games.packets.client;

import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.AriaPacketType;

/**
 * Sent from server to client to cancel an active cinematic.
 * Use cinematicId = "*" to cancel any active cinematic.
 */
@AriaPacketType("aria:cinematic_cancel")
public class CinematicCancelPacket implements AriaPacket {

    public String cinematicId;

    public CinematicCancelPacket() {
    }

    public CinematicCancelPacket(String cinematicId) {
        this.cinematicId = cinematicId;
    }

}
