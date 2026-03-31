package rip.snake.games.packets.server;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.AriaPacketType;

/**
 * Sent from client to server with the player's current position and FOV as a keyframe.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@AriaPacketType("aria:cinematic_add_keyframe")
public class CinematicAddKeyframePacket implements AriaPacket {

    private double x, y, z;
    private float yaw, pitch, fov;
    private float roll;

}
