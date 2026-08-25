package rip.snake.games.packets.client;

import rip.snake.games.model.OrbitalWaypoint;
import rip.snake.games.packets.AriaPacket;
import rip.snake.games.packets.AriaPacketType;

import java.util.List;
import java.util.UUID;

/**
 * Sent from server to client to start an orbital camera sequence.
 * <p>
 * Mode "ENTITY": orbits around the entity identified by {@code targetEntityUuid}.
 * Mode "COORDS": orbits around the given waypoints, transitioning smoothly between them.
 */
@AriaPacketType("aria:orbital_start")
public class OrbitalCameraStartPacket implements AriaPacket {

    public String cameraId;
    public String mode;           // "ENTITY" | "COORDS"
    public UUID targetEntityUuid; // nullable, only for ENTITY
    public List<OrbitalWaypoint> waypoints; // nullable/empty for ENTITY
    public double radius;         // orbit radius (default 5.0)
    public double height;         // height above target (default 2.0)
    public float orbitSpeed;      // degrees per second (default 30.0)
    public float fov;             // FOV (default 70.0)
    public float fovVariation;    // FOV variation multiplier based on distance (default 25.0)
    public boolean loop;          // loop waypoints (default true)

    public OrbitalCameraStartPacket() {
    }

    public OrbitalCameraStartPacket(String cameraId, String mode, UUID targetEntityUuid,
                                    List<OrbitalWaypoint> waypoints, double radius, double height,
                                    float orbitSpeed, float fov, float fovVariation, boolean loop) {
        this.cameraId = cameraId;
        this.mode = mode;
        this.targetEntityUuid = targetEntityUuid;
        this.waypoints = waypoints;
        this.radius = radius;
        this.height = height;
        this.orbitSpeed = orbitSpeed;
        this.fov = fov;
        this.fovVariation = fovVariation;
        this.loop = loop;
    }

}
