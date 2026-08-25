package rip.snake.games.model;

/**
 * Represents a central point for the orbital camera to orbit around.
 * The camera will orbit at this position for {@code orbitDurationMs}
 * before smoothly transitioning to the next waypoint.
 */
public class OrbitalWaypoint {

    public double x, y, z;
    public long orbitDurationMs;

    public OrbitalWaypoint() {
    }

    public OrbitalWaypoint(double x, double y, double z, long orbitDurationMs) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.orbitDurationMs = orbitDurationMs;
    }

}
