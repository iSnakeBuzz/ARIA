package rip.snake.ariapaper.listeners;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import rip.snake.ariapaper.AriaPlugin;
import rip.snake.ariapaper.bus.AriaPaperBus;
import rip.snake.games.packets.both.PongPacket;

@Data
@RequiredArgsConstructor
public class PlayerListener implements Listener {

    private final AriaPlugin plugin;

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        plugin.getLogger().info("Block broken: " + event.getBlock().getType());
        AriaPaperBus.sendPacket(event.getPlayer(), new PongPacket("Block break message :)", System.currentTimeMillis()));
    }

}
