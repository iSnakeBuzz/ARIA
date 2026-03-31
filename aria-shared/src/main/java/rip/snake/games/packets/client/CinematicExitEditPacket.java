package rip.snake.games.packets.client;

import lombok.Data;
import lombok.NoArgsConstructor;
import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.AriaPacketType;

/**
 * Sent from server to client to deactivate cinematic creation mode.
 */
@Data
@NoArgsConstructor
@AriaPacketType("aria:cinematic_exit_edit")
public class CinematicExitEditPacket implements AriaPacket {

}
