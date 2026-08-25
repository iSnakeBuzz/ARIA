package rip.snake.games.packets.client;

import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.AriaPacketType;

/**
 * Sent from server to client to cancel an active orbital camera.
 * Use cameraId = "*" to cancel any active orbital camera.
 */
@AriaPacketType("aria:orbital_cancel")
public class OrbitalCameraCancelPacket implements AriaPacket {

    public String cameraId;

    public OrbitalCameraCancelPacket() {
    }

    public OrbitalCameraCancelPacket(String cameraId) {
        this.cameraId = cameraId;
    }

}
