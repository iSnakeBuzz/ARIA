package rip.snake.ariapaper.bus;

import org.bukkit.entity.Player;
import rip.snake.ariapaper.AriaPlugin;
import rip.snake.games.bus.AriaPacketBus;
import rip.snake.games.codec.AriaPacketCodec;
import rip.snake.games.packets.AriaPacket;

import java.nio.ByteBuffer;

public class AriaPaperBus {
    public static final AriaPacketBus<Player> BUS = new AriaPacketBus<>();

    public static void sendPacket(Player player, AriaPacket packet) {
        byte[] data = AriaPacketCodec.encode(packet);
        player.sendPluginMessage(AriaPlugin.getInstance(), AriaPacketCodec.CHANNEL, data);
    }

}