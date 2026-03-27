package rip.snake.games.packets.both;

import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.AriaPacketType;

@AriaPacketType("aria:ping")
public record PingPacket() implements AriaPacket {
}
