package rip.snake.ariapaper.listeners;

import lombok.RequiredArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.plugin.messaging.PluginMessageListener;
import org.jetbrains.annotations.NotNull;
import rip.snake.ariapaper.AriaPlugin;
import rip.snake.ariapaper.bus.AriaPaperBus;
import rip.snake.games.codec.AriaPacketCodec;
import rip.snake.games.packets.AriaPacket;

@RequiredArgsConstructor
public class AriaIncomingHandler implements PluginMessageListener {

    private final AriaPlugin plugin;

    @Override
    public void onPluginMessageReceived(String channel, @NotNull Player player, byte[] message) {
        if (!channel.equals(AriaPacketCodec.CHANNEL)) return;
        AriaPacket packet = AriaPacketCodec.decode(message);
        AriaPaperBus.BUS.dispatch(player, packet);
    }

}
