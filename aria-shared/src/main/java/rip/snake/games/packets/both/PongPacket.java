package rip.snake.games.packets.both;

import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.AriaPacketType;

@AriaPacketType("aria:pong")
public record PongPacket(String message, long currentTime) implements AriaPacket {
}
