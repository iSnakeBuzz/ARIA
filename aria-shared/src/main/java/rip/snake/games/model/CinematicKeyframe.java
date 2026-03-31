package rip.snake.games.model;

import org.jetbrains.annotations.Nullable;

/**
 * Represents a single keyframe in a cinematic camera path.
 * Each keyframe defines a camera state and the duration to interpolate
 * towards the next keyframe.
 */
public class CinematicKeyframe {

    public double x, y, z;
    public float yaw, pitch;
    public float fov;
    public float roll;
    public long durationMs;

    @Nullable
    public String soundId;
    public float soundVolume = 1.0f;
    public float soundPitch = 1.0f;

    public CinematicKeyframe() {
    }

    public CinematicKeyframe(double x, double y, double z, float yaw, float pitch, float fov, float roll, long durationMs) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.yaw = yaw;
        this.pitch = pitch;
        this.fov = fov;
        this.roll = roll;
        this.durationMs = durationMs;
    }

}
