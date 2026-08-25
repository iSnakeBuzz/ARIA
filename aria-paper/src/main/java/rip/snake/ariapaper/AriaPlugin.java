package rip.snake.ariapaper;

import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;
import rip.snake.ariapaper.bus.AriaPaperBus;
import rip.snake.ariapaper.cinematic.CinematicManager;
import rip.snake.ariapaper.cinematic.CinematicStorage;
import rip.snake.ariapaper.command.CinematicCommand;
import rip.snake.ariapaper.command.OrbitalCameraCommand;
import rip.snake.ariapaper.listeners.AriaIncomingHandler;
import rip.snake.ariapaper.listeners.PlayerListener;
import rip.snake.ariapaper.orbital.OrbitalCameraManager;
import rip.snake.games.codec.AriaPacketCodec;
import rip.snake.games.packets.both.PingPacket;
import rip.snake.games.packets.both.PongPacket;
import rip.snake.games.packets.server.CinematicAddKeyframePacket;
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

        // Cinematic system
        CinematicStorage storage = new CinematicStorage(getDataFolder());
        storage.loadAll();
        CinematicManager cinematicManager = new CinematicManager(storage);

        AriaPaperBus.BUS.on(CinematicAddKeyframePacket.class, cinematicManager::handleAddKeyframe);

        getServer().getPluginManager().registerEvents(cinematicManager, this);

        Bukkit.getCommandMap().register("aria", new CinematicCommand(cinematicManager));

        // Orbital camera system
        OrbitalCameraManager orbitalManager = new OrbitalCameraManager();
        getServer().getPluginManager().registerEvents(orbitalManager, this);
        Bukkit.getCommandMap().register("aria", new OrbitalCameraCommand(orbitalManager));

        getServer().getPluginManager().registerEvents(new PlayerListener(this), this);
    }

    @Override
    public void onDisable() {
        // Plugin shutdown logic
    }

}
