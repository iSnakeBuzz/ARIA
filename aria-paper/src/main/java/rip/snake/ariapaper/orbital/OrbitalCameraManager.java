package rip.snake.ariapaper.orbital;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;
import rip.snake.ariapaper.AriaPlugin;
import rip.snake.ariapaper.bus.AriaPaperBus;
import rip.snake.games.model.OrbitalWaypoint;
import rip.snake.games.packets.client.OrbitalCameraCancelPacket;
import rip.snake.games.packets.client.OrbitalCameraStartPacket;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side manager for orbital camera sessions.
 * Handles spectator mode, spectate target, teleport tasks, and packet dispatch.
 */
public final class OrbitalCameraManager implements Listener {

    private static final Component PREFIX = Component.text("[ARIA] ", NamedTextColor.GOLD);

    private final Map<UUID, OrbitalSession> sessions = new ConcurrentHashMap<>();

    // ── ENTITY mode ──

    public void startEntity(Player target, String cameraId, UUID entityUuid,
                            double radius, double height, float speed, float fov, float fovVariation) {
        if (sessions.containsKey(target.getUniqueId())) {
            cancel(target, "*");
        }

        OrbitalSession session = new OrbitalSession(target.getUniqueId(), cameraId, "ENTITY");
        session.setOriginalGameMode(target.getGameMode());
        session.setOriginalLocation(target.getLocation().clone());
        session.setSpectatedEntityUuid(entityUuid);
        session.setRadius(radius);
        session.setHeight(height);
        session.setOrbitSpeed(speed);
        session.setFov(fov);
        session.setFovVariation(fovVariation);

        sessions.put(target.getUniqueId(), session);

        // Set spectator and spectate the entity
        target.setGameMode(GameMode.SPECTATOR);
        Entity entity = Bukkit.getEntity(entityUuid);
        if (entity != null) {
            target.setSpectatorTarget(entity);
        }

        session.setStartTimeMs(System.currentTimeMillis());

        // Send packet to client
        AriaPaperBus.sendPacket(target, new OrbitalCameraStartPacket(
                cameraId, "ENTITY", entityUuid, null, radius, height, speed, fov, fovVariation, false
        ));

        target.sendMessage(PREFIX.append(Component.text("Cámara orbital (ENTITY) activada", NamedTextColor.GREEN)));
    }

    // ── COORDS mode ──

    public void startCoords(Player target, String cameraId, List<OrbitalWaypoint> waypoints,
                            double radius, double height, float speed, float fov, float fovVariation, boolean loop) {
        if (waypoints == null || waypoints.isEmpty()) return;

        if (sessions.containsKey(target.getUniqueId())) {
            cancel(target, "*");
        }

        OrbitalSession session = new OrbitalSession(target.getUniqueId(), cameraId, "COORDS");
        session.setOriginalGameMode(target.getGameMode());
        session.setOriginalLocation(target.getLocation().clone());
        session.setWaypoints(waypoints);
        session.setRadius(radius);
        session.setHeight(height);
        session.setOrbitSpeed(speed);
        session.setFov(fov);
        session.setFovVariation(fovVariation);
        session.setLoop(loop);

        sessions.put(target.getUniqueId(), session);

        // Set spectator and teleport to first waypoint
        target.setGameMode(GameMode.SPECTATOR);
        OrbitalWaypoint first = waypoints.get(0);
        target.teleport(new Location(target.getWorld(), first.x, first.y, first.z));

        session.setStartTimeMs(System.currentTimeMillis());

        // Start periodic teleport task (every 5 ticks = 250ms)
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(AriaPlugin.getInstance(), () -> {
            teleportToCurrentWaypoint(target, session);
        }, 5L, 5L);
        session.setTeleportTask(task);

        // Send packet to client
        AriaPaperBus.sendPacket(target, new OrbitalCameraStartPacket(
                cameraId, "COORDS", null, waypoints, radius, height, speed, fov, fovVariation, loop
        ));

        target.sendMessage(PREFIX.append(Component.text("Cámara orbital (COORDS) activada con ", NamedTextColor.GREEN))
                .append(Component.text(waypoints.size() + " waypoints", NamedTextColor.AQUA)));
    }

    // ── Cancel ──

    public void cancel(Player target, String cameraId) {
        OrbitalSession session = sessions.get(target.getUniqueId());
        if (session == null) return;

        if (!"*".equals(cameraId) && !cameraId.equals(session.getCameraId())) return;

        // Cancel teleport task
        if (session.getTeleportTask() != null) {
            session.getTeleportTask().cancel();
            session.setTeleportTask(null);
        }

        // Stop spectating
        target.setSpectatorTarget(null);

        // Send cancel packet to client
        AriaPaperBus.sendPacket(target, new OrbitalCameraCancelPacket("*"));

        // Restore gamemode and location
        if (session.getOriginalGameMode() != null) {
            target.setGameMode(session.getOriginalGameMode());
        }
        if (session.getOriginalLocation() != null) {
            target.teleport(session.getOriginalLocation());
        }

        sessions.remove(target.getUniqueId());

        target.sendMessage(PREFIX.append(Component.text("Cámara orbital desactivada", NamedTextColor.GREEN)));
    }

    // ── Waypoint creation session ──

    public boolean hasSession(UUID uuid) {
        return sessions.containsKey(uuid);
    }

    public OrbitalSession getSession(UUID uuid) {
        return sessions.get(uuid);
    }

    public boolean isCreatingWaypoints(UUID uuid) {
        OrbitalSession session = sessions.get(uuid);
        return session != null && session.isCreatingWaypoints();
    }

    public void beginWaypointCreation(Player target, String cameraId,
                                       double radius, double height, float speed, float fov, float fovVariation, boolean loop) {
        if (sessions.containsKey(target.getUniqueId())) {
            cancel(target, "*");
        }

        OrbitalSession session = new OrbitalSession(target.getUniqueId(), cameraId, "COORDS");
        session.setOriginalGameMode(target.getGameMode());
        session.setOriginalLocation(target.getLocation().clone());
        session.setRadius(radius);
        session.setHeight(height);
        session.setOrbitSpeed(speed);
        session.setFov(fov);
        session.setFovVariation(fovVariation);
        session.setLoop(loop);
        session.setCreatingWaypoints(true);

        sessions.put(target.getUniqueId(), session);

        target.sendMessage(PREFIX.append(Component.text("Modo creación de waypoints activado para ", NamedTextColor.GREEN))
                .append(Component.text(cameraId, NamedTextColor.AQUA)));
        target.sendMessage(PREFIX.append(Component.text("Usa /orbit add <x> <y> <z> [duración] para agregar waypoints", NamedTextColor.YELLOW)));
        target.sendMessage(PREFIX.append(Component.text("Usa /orbit start para iniciar la cámara", NamedTextColor.YELLOW)));
    }

    public void addWaypoint(Player target, double x, double y, double z, long orbitDurationMs) {
        OrbitalSession session = sessions.get(target.getUniqueId());
        if (session == null || !session.isCreatingWaypoints()) return;

        session.getWaypoints().add(new OrbitalWaypoint(x, y, z, orbitDurationMs));

        int index = session.getWaypoints().size();
        target.sendMessage(PREFIX.append(Component.text("Waypoint #" + index + " agregado ", NamedTextColor.GREEN))
                .append(Component.text("(" + x + ", " + y + ", " + z + ")", NamedTextColor.AQUA)));
    }

    public void startFromWaypoints(Player target) {
        OrbitalSession session = sessions.get(target.getUniqueId());
        if (session == null || !session.isCreatingWaypoints()) return;

        if (session.getWaypoints().isEmpty()) {
            target.sendMessage(PREFIX.append(Component.text("No hay waypoints agregados", NamedTextColor.RED)));
            return;
        }

        session.setCreatingWaypoints(false);

        // Set spectator and teleport to first waypoint
        target.setGameMode(GameMode.SPECTATOR);
        OrbitalWaypoint first = session.getWaypoints().get(0);
        target.teleport(new Location(target.getWorld(), first.x, first.y, first.z));

        session.setStartTimeMs(System.currentTimeMillis());

        // Start periodic teleport task
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(AriaPlugin.getInstance(), () -> {
            teleportToCurrentWaypoint(target, session);
        }, 5L, 5L);
        session.setTeleportTask(task);

        // Send packet to client
        AriaPaperBus.sendPacket(target, new OrbitalCameraStartPacket(
                session.getCameraId(), "COORDS", null, session.getWaypoints(),
                session.getRadius(), session.getHeight(), session.getOrbitSpeed(),
                session.getFov(), session.getFovVariation(), session.isLoop()
        ));

        target.sendMessage(PREFIX.append(Component.text("Cámara orbital iniciada con ", NamedTextColor.GREEN))
                .append(Component.text(session.getWaypoints().size() + " waypoints", NamedTextColor.AQUA)));
    }

    public void stopWaypointCreation(Player target) {
        OrbitalSession session = sessions.get(target.getUniqueId());
        if (session == null || !session.isCreatingWaypoints()) return;

        sessions.remove(target.getUniqueId());
        target.sendMessage(PREFIX.append(Component.text("Creación de waypoints cancelada", NamedTextColor.GREEN)));
    }

    // ── Teleport logic for COORDS mode ──

    private void teleportToCurrentWaypoint(Player target, OrbitalSession session) {
        if (!target.isOnline()) return;

        List<OrbitalWaypoint> wps = session.getWaypoints();
        if (wps == null || wps.isEmpty()) return;

        long elapsed = System.currentTimeMillis() - session.getStartTimeMs();

        // Calculate total duration
        long totalDuration = 0;
        for (OrbitalWaypoint wp : wps) {
            totalDuration += wp.orbitDurationMs > 0 ? wp.orbitDurationMs : 5000L;
        }
        if (totalDuration <= 0) return;

        // Handle loop
        if (session.isLoop()) {
            elapsed = elapsed % totalDuration;
        } else if (elapsed >= totalDuration) {
            // Stay at last waypoint
            OrbitalWaypoint last = wps.get(wps.size() - 1);
            target.teleport(new Location(target.getWorld(), last.x, last.y, last.z));
            return;
        }

        // Find current waypoint
        long accumulated = 0;
        int idx = 0;
        for (int i = 0; i < wps.size(); i++) {
            long dur = wps.get(i).orbitDurationMs > 0 ? wps.get(i).orbitDurationMs : 5000L;
            if (elapsed < accumulated + dur) {
                idx = i;
                break;
            }
            accumulated += dur;
            idx = i;
        }

        OrbitalWaypoint wp = wps.get(idx);
        target.teleport(new Location(target.getWorld(), wp.x, wp.y, wp.z));
    }

    // ── Event listeners for cleanup ──

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        OrbitalSession session = sessions.get(player.getUniqueId());
        if (session == null) return;

        // Cancel task, don't restore (player is leaving)
        if (session.getTeleportTask() != null) {
            session.getTeleportTask().cancel();
        }
        sessions.remove(player.getUniqueId());
    }

    @EventHandler
    public void onEntityDeath(EntityDeathEvent event) {
        UUID entityUuid = event.getEntity().getUniqueId();

        // Check if any session is spectating this entity
        for (Map.Entry<UUID, OrbitalSession> entry : sessions.entrySet()) {
            OrbitalSession session = entry.getValue();
            if ("ENTITY".equals(session.getMode()) && entityUuid.equals(session.getSpectatedEntityUuid())) {
                Player player = Bukkit.getPlayer(entry.getKey());
                if (player != null && player.isOnline()) {
                    cancel(player, session.getCameraId());
                } else {
                    if (session.getTeleportTask() != null) {
                        session.getTeleportTask().cancel();
                    }
                    sessions.remove(entry.getKey());
                }
            }
        }
    }

}
