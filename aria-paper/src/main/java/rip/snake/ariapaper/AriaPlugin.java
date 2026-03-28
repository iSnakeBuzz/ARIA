package rip.snake.ariapaper;

import lombok.Getter;
import org.bukkit.plugin.java.JavaPlugin;
import rip.snake.ariapaper.bus.AriaPaperBus;
import rip.snake.ariapaper.listeners.AriaIncomingHandler;
import rip.snake.ariapaper.listeners.PlayerListener;
import rip.snake.games.codec.AriaPacketCodec;
import rip.snake.games.packets.both.PingPacket;
import rip.snake.games.packets.both.PongPacket;
import rip.snake.games.registry.AriaPacketRegistry;

public final class AriaPlugin extends JavaPlugin {

    private static @Getter AriaPlugin instance;

    public AriaPlugin() {
        instance = this;
    }

    @Override
    public void onEnable() {
        AriaPacketRegistry.init();

        getServer().getMessenger().registerOutgoingPluginChannel(this, AriaPacketCodec.CHANNEL);
        getServer().getMessenger().registerIncomingPluginChannel(this, AriaPacketCodec.CHANNEL, new AriaIncomingHandler(this));

        AriaPaperBus.BUS.on(PingPacket.class, (player, packet) -> {
            player.sendMessage("Ping received.");
            AriaPaperBus.sendPacket(player, new PongPacket("Pong", System.currentTimeMillis()));
        });

        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }


}
