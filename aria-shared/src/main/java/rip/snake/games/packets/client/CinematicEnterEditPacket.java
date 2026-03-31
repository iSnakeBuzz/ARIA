package rip.snake.games.packets.client;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.AriaPacketType;

/**
 * Sent from server to client to activate cinematic creation mode.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@AriaPacketType("aria:cinematic_enter_edit")
public class CinematicEnterEditPacket implements AriaPacket {

    private String cinematicId;

}
