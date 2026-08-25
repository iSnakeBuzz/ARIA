package rip.snake.ariapaper.orbital;

import lombok.Getter;
import lombok.Setter;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.scheduler.BukkitTask;
import rip.snake.games.model.OrbitalWaypoint;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Holds the state for a player currently in an orbital camera session.
 */
@Getter
@Setter
public class OrbitalSession {

    private final UUID playerUuid;
    private final String cameraId;
    private final String mode; // "ENTITY" | "COORDS"

    // Restoration state
    private GameMode originalGameMode;
    private Location originalLocation;

    // ENTITY mode
    private UUID spectatedEntityUuid;

    // COORDS mode
    private List<OrbitalWaypoint> waypoints = new ArrayList<>();
    private boolean loop;

    // Orbit parameters
    private double radius;
    private double height;
    private float orbitSpeed;
    private float fov;
    private float fovVariation;

    // Timing
    private long startTimeMs;
    private BukkitTask teleportTask;

    // Waypoint creation session (for interactive mode)
    private boolean creatingWaypoints;

    public OrbitalSession(UUID playerUuid, String cameraId, String mode) {
        this.playerUuid = playerUuid;
        this.cameraId = cameraId;
        this.mode = mode;
    }

}
