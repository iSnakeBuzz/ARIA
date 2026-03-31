package rip.snake.games.packets.client;

import rip.snake.games.model.CinematicKeyframe;
import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.AriaPacketType;

import java.util.List;

/**
 * Sent from server to client to start a cinematic camera sequence.
 */
@AriaPacketType("aria:cinematic_start")
public class CinematicStartPacket implements AriaPacket {

    public String cinematicId;
    public List<CinematicKeyframe> keyframes;

    public CinematicStartPacket() {
    }

    public CinematicStartPacket(String cinematicId, List<CinematicKeyframe> keyframes) {
        this.cinematicId = cinematicId;
        this.keyframes = keyframes;
    }

}
