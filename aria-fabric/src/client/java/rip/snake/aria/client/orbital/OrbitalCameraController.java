package rip.snake.aria.client.orbital;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.entity.Entity;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import rip.snake.aria.client.cinematic.CinematicController;
import rip.snake.aria.client.cinematic.NaturalCubicSplineInterpolator;
import rip.snake.games.model.CinematicKeyframe;
import rip.snake.games.model.OrbitalWaypoint;
import rip.snake.games.packets.client.OrbitalCameraStartPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Singleton controller that manages the active orbital camera.
 * Calculates the camera position every frame to orbit around a target
 * (entity or waypoints) with block avoidance via raycast.
 */
public final class OrbitalCameraController {

    private static final OrbitalCameraController INSTANCE = new OrbitalCameraController();

    private static final String MODE_ENTITY = "ENTITY";
    private static final String MODE_COORDS = "COORDS";

    private volatile boolean active = false;
    private volatile String cameraId = null;

    // Mode
    private String mode;
    private UUID targetEntityUuid;
    private List<OrbitalWaypoint> waypoints;
    private boolean loop;

    // Orbit parameters
    private double radius;
    private double height;
    private float orbitSpeed;
    private float fov;
    private float fovVariation;

    // State
    private double currentAngle = 0.0;
    private long startTimeMs = 0;
    private long lastFrameTimeMs = 0;

    // Smoothed target position (lerp to eliminate stuttering)
    private double smoothedTargetX, smoothedTargetY, smoothedTargetZ;
    private boolean targetInitialized = false;

    // Smoothed raycast radius (prevents abrupt camera jumps when blocks come into view)
    private double smoothedRadius = -1.0;

    // Vertigo effect: smoothed fall intensity (0 = not falling, 1 = terminal velocity)
    private double smoothedFallIntensity = 0.0;
    private double prevTargetY = Double.NaN;
    private double smoothedFallSpeed = 0.0;

    // Spline for COORDS mode
    private NaturalCubicSplineInterpolator.SplineData splineData;
    private long[] waypointDurations;
    private long totalDurationMs;

    // Interpolated camera state (written by update, read by mixin)
    private volatile double camX, camY, camZ;
    private volatile float camYaw, camPitch, camFov;

    private OrbitalCameraController() {
    }

    public static OrbitalCameraController getInstance() {
        return INSTANCE;
    }

    /**
     * Starts a new orbital camera sequence.
     */
    public void start(OrbitalCameraStartPacket pkt) {
        if (pkt == null || pkt.cameraId == null) return;

        // Don't start if a cinematic is active
        if (CinematicController.getInstance().isActive()) {
            System.err.println("[ARIA Orbital] Cannot start — cinematic is active");
            return;
        }

        System.err.println("[ARIA Orbital] Starting camera: id=" + pkt.cameraId + " mode=" + pkt.mode);

        this.cameraId = pkt.cameraId;
        this.mode = pkt.mode;
        this.targetEntityUuid = pkt.targetEntityUuid;
        this.waypoints = pkt.waypoints;
        this.loop = pkt.loop;
        this.radius = pkt.radius > 0 ? pkt.radius : 8.0;
        this.height = pkt.height > 0 ? pkt.height : 3.0;
        this.orbitSpeed = pkt.orbitSpeed != 0 ? pkt.orbitSpeed : 3.0f;
        this.fov = pkt.fov > 0 ? pkt.fov : 70.0f;
        this.fovVariation = pkt.fovVariation > 0 ? pkt.fovVariation : 25.0f;

        this.currentAngle = 0.0;
        this.startTimeMs = System.currentTimeMillis();
        this.lastFrameTimeMs = startTimeMs;
        this.targetInitialized = false;
        this.smoothedRadius = -1.0;
        this.smoothedFallIntensity = 0.0;
        this.prevTargetY = Double.NaN;
        this.smoothedFallSpeed = 0.0;

        if (MODE_COORDS.equals(mode)) {
            if (waypoints == null || waypoints.size() < 1) return;
            buildSpline();
        }

        this.active = true;

        MinecraftClient.getInstance().execute(() -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            mc.options.hudHidden = true;
        });
    }

    /**
     * Cancels the orbital camera with the given ID, or any if id is "*".
     */
    public void cancel(String id) {
        if (!active) return;
        if ("*".equals(id) || id.equals(this.cameraId)) {
            stop();
        }
    }

    private void stop() {
        System.err.println("[ARIA Orbital] Stopping camera: id=" + cameraId);
        this.active = false;
        this.cameraId = null;
        this.splineData = null;
        this.waypoints = null;

        MinecraftClient.getInstance().execute(() -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.options.setPerspective(Perspective.FIRST_PERSON);
            mc.options.hudHidden = false;
        });
    }

    /**
     * Builds spline data from waypoints for COORDS mode interpolation.
     * Converts OrbitalWaypoints to CinematicKeyframes for the spline.
     */
    private void buildSpline() {
        int n = waypoints.size();
        List<CinematicKeyframe> kfs = new ArrayList<>(n);
        waypointDurations = new long[n];
        totalDurationMs = 0;

        for (int i = 0; i < n; i++) {
            OrbitalWaypoint wp = waypoints.get(i);
            long dur = wp.orbitDurationMs > 0 ? wp.orbitDurationMs : 5000L;
            waypointDurations[i] = dur;
            totalDurationMs += dur;

            // Dummy yaw/pitch/fov/roll — we only use x/y/z from the spline
            kfs.add(new CinematicKeyframe(wp.x, wp.y, wp.z, 0f, 0f, 70f, 0f, dur));
        }

        if (n >= 2) {
            splineData = NaturalCubicSplineInterpolator.precompute(kfs);
        }
    }

    /**
     * Updates the orbital camera position. Called every frame from the CameraMixin.
     *
     * @param tickDelta partial tick delta for entity position interpolation
     * @param focusedEntity the entity currently focused by the vanilla camera (spectated entity in spectator mode)
     */
    public void updateCamera(float tickDelta, Entity focusedEntity) {
        if (!active) return;

        long now = System.currentTimeMillis();
        double dtSeconds = (now - lastFrameTimeMs) / 1000.0;
        lastFrameTimeMs = now;

        // Advance orbit angle
        currentAngle += orbitSpeed * dtSeconds;
        if (currentAngle > 360.0) currentAngle -= 360.0;
        if (currentAngle < 0.0) currentAngle += 360.0;

        // Effective radius/height (may be modified by cinematic movement in ENTITY mode)
        double effectiveRadius = radius;
        double effectiveHeight = height;

        // Determine target position
        double targetX, targetY, targetZ;

        if (MODE_ENTITY.equals(mode)) {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.world == null || targetEntityUuid == null) {
                stop();
                return;
            }

            // Try focusedEntity first (most reliable in spectator mode)
            Entity target = null;
            if (focusedEntity != null && focusedEntity.getUuid().equals(targetEntityUuid)) {
                target = focusedEntity;
            }

            // Fallback: search world entities
            if (target == null) {
                for (Entity e : mc.world.getEntities()) {
                    if (e.getUuid().equals(targetEntityUuid)) {
                        target = e;
                        break;
                    }
                }
            }

            if (target == null) {
                // Grace period: wait up to 10s for entity to load
                if (now - startTimeMs > 10_000) {
                    System.err.println("[ARIA Orbital] Entity not found after 10s grace period, stopping");
                    stop();
                }
                return;
            }

            // Interpolated position centered on bounding box
            Vec3d lerpedPos = target.getLerpedPos(tickDelta);
            targetX = lerpedPos.x;
            targetY = lerpedPos.y + target.getHeight() / 2.0;
            targetZ = lerpedPos.z;

            // Cinematic procedural movement: vary radius and height with sine waves
            double t = (now - startTimeMs) / 1000.0;
            double radiusVariation = Math.sin(t * 0.08); // periodo ~78s
            effectiveRadius = radius * (1.0 + radiusVariation * 0.5);
            double heightVariation = Math.sin(t * 0.05 + 1.5); // offset de fase
            effectiveHeight = height * (1.0 + heightVariation * 0.7);

            // Vertigo effect: only on extreme falls (high speed threshold)
            // Use position delta for reliable fall detection (getVelocity is often 0 on client)
            double rawFallSpeed = 0.0;
            if (!Double.isNaN(prevTargetY) && dtSeconds > 0.001) {
                rawFallSpeed = (prevTargetY - targetY) / dtSeconds; // positive = falling, blocks/sec
            }
            prevTargetY = targetY;
            // Smooth fall speed to eliminate packet-update jitter
            double speedLerp = 1.0 - Math.exp(-dtSeconds * 5.0);
            smoothedFallSpeed += (rawFallSpeed - smoothedFallSpeed) * speedLerp;
            double fallSpeed = smoothedFallSpeed;
            // Only trigger on very high falls: 30 blocks/sec minimum, 78 = terminal velocity
            double minFallThreshold = 30.0;
            double maxFallSpeed = 78.0;
            double rawFallIntensity = 0.0;
            if (fallSpeed > minFallThreshold) {
                rawFallIntensity = Math.max(0.0, Math.min(1.0, (fallSpeed - minFallThreshold) / (maxFallSpeed - minFallThreshold)));
            }
            double fallLerp = 1.0 - Math.exp(-dtSeconds * 6.0); // snappier transition ~0.15s
            smoothedFallIntensity += (rawFallIntensity - smoothedFallIntensity) * fallLerp;

            if (rawFallIntensity > 0.01 || smoothedFallIntensity > 0.01) {
                System.err.println("[ARIA Vertigo] fallSpeed=" + String.format("%.2f", fallSpeed)
                    + " raw=" + String.format("%.3f", rawFallIntensity)
                    + " smoothed=" + String.format("%.3f", smoothedFallIntensity));
            }
        } else if (MODE_COORDS.equals(mode)) {
            if (waypoints == null || waypoints.isEmpty()) {
                stop();
                return;
            }

            if (waypoints.size() == 1) {
                // Single waypoint — just orbit around it
                OrbitalWaypoint wp = waypoints.get(0);
                targetX = wp.x;
                targetY = wp.y;
                targetZ = wp.z;
            } else {
                // Multi-waypoint — use spline to interpolate position
                long elapsed = System.currentTimeMillis() - startTimeMs;
                double[] pos = interpolateWaypointPosition(elapsed);
                targetX = pos[0];
                targetY = pos[1];
                targetZ = pos[2];
            }
        } else {
            stop();
            return;
        }

        // Smooth target position for camera POSITION (eliminates stuttering)
        // Raw target is kept for look direction (lock-in aiming)
        if (!targetInitialized) {
            smoothedTargetX = targetX;
            smoothedTargetY = targetY;
            smoothedTargetZ = targetZ;
            targetInitialized = true;
        } else {
            double lerpFactor = 1.0 - Math.exp(-dtSeconds * 10.0);
            smoothedTargetX += (targetX - smoothedTargetX) * lerpFactor;
            smoothedTargetY += (targetY - smoothedTargetY) * lerpFactor;
            smoothedTargetZ += (targetZ - smoothedTargetZ) * lerpFactor;
        }

        // Camera position uses SMOOTHED target
        double camTargetX = smoothedTargetX;
        double camTargetY = smoothedTargetY;
        double camTargetZ = smoothedTargetZ;

        // Look direction uses RAW target (lock-in)
        double lookTargetX = targetX;
        double lookTargetY = targetY;
        double lookTargetZ = targetZ;

        // Calculate orbital camera position
        double angleRad = Math.toRadians(currentAngle);
        double camPosX = camTargetX + Math.cos(angleRad) * effectiveRadius;
        double camPosZ = camTargetZ + Math.sin(angleRad) * effectiveRadius;
        double camPosY = camTargetY + effectiveHeight;

        // Raycast avoidance: reduce radius if blocks are in the way
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world != null) {
            Vec3d camVec = new Vec3d(camPosX, camPosY, camPosZ);
            Vec3d targetVec = new Vec3d(lookTargetX, lookTargetY, lookTargetZ);

            effectiveRadius = adjustRadiusForBlocks(mc.world, camVec, targetVec, camTargetX, camTargetY, camTargetZ, angleRad, effectiveRadius, effectiveHeight);
            if (smoothedRadius < 0) {
                smoothedRadius = effectiveRadius;
            } else {
                double radiusLerp = 1.0 - Math.exp(-dtSeconds * 8.0);
                smoothedRadius += (effectiveRadius - smoothedRadius) * radiusLerp;
            }
            effectiveRadius = smoothedRadius;
            // Apply vertigo AFTER smoothedRadius to avoid double-smoothing artifacts
            effectiveRadius *= (1.0 - smoothedFallIntensity * 0.95); // down to 5%
            camPosX = camTargetX + Math.cos(angleRad) * effectiveRadius;
            camPosZ = camTargetZ + Math.sin(angleRad) * effectiveRadius;
            camPosY = camTargetY + effectiveHeight;
        }

        // Calculate yaw/pitch to look at RAW target (lock-in)
        double dx = lookTargetX - camPosX;
        double dy = lookTargetY - camPosY;
        double dz = lookTargetZ - camPosZ;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        double horizontalDist = Math.sqrt(dx * dx + dz * dz);
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, horizontalDist));

        // Normalize yaw to [-180, 180]
        while (yaw > 180f) yaw -= 360f;
        while (yaw < -180f) yaw += 360f;

        // Dynamic FOV: wider when close, narrower when far, plus vertigo boost when falling
        double radiusRatio = effectiveRadius / radius;
        double fovVar = (1.0 - radiusRatio) * fovVariation;
        double vertigoFov = smoothedFallIntensity * 45.0; // up to +45° when falling at max
        this.camFov = fov + (float) fovVar + (float) vertigoFov;

        this.camX = camPosX;
        this.camY = camPosY;
        this.camZ = camPosZ;
        this.camYaw = yaw;
        this.camPitch = pitch;
    }

    /**
     * Raycast from camera position to target. If blocked, reduce radius
     * using binary search until line of sight is clear or minimum radius reached.
     */
    private double adjustRadiusForBlocks(World world, Vec3d camPos, Vec3d targetPos,
                                         double targetX, double targetY, double targetZ,
                                         double angleRad, double startRadius, double effectiveHeight) {
        double minRadius = 0.5;
        double effectiveRadius = startRadius;

        for (int i = 0; i < 5; i++) {
            Vec3d camVec = new Vec3d(
                    targetX + Math.cos(angleRad) * effectiveRadius,
                    targetY + effectiveHeight,
                    targetZ + Math.sin(angleRad) * effectiveRadius
            );

            RaycastContext ctx = new RaycastContext(
                    camVec, targetPos,
                    RaycastContext.ShapeType.COLLIDER,
                    RaycastContext.FluidHandling.NONE,
                    MinecraftClient.getInstance().player
            );

            BlockHitResult hit = world.raycast(ctx);
            if (hit.getType() == BlockHitResult.Type.MISS) {
                break; // Clear line of sight
            }

            // Blocked — reduce radius
            effectiveRadius = (effectiveRadius + minRadius) / 2.0;
            if (effectiveRadius <= minRadius) {
                effectiveRadius = minRadius;
                break;
            }
        }

        return effectiveRadius;
    }

    /**
     * Interpolates the current target position between waypoints using the spline.
     * Returns [x, y, z] for the current elapsed time.
     */
    private double[] interpolateWaypointPosition(long elapsedMs) {
        if (loop) {
            elapsedMs = elapsedMs % totalDurationMs;
        } else if (elapsedMs >= totalDurationMs) {
            // Past last waypoint — stay at last position
            OrbitalWaypoint last = waypoints.get(waypoints.size() - 1);
            return new double[]{last.x, last.y, last.z};
        }

        // Find which segment we're in
        long accumulated = 0;
        int segment = 0;
        double t = 0.0;

        for (int i = 0; i < waypoints.size() - 1; i++) {
            long dur = waypointDurations[i];
            if (elapsedMs < accumulated + dur) {
                segment = i;
                t = (double) (elapsedMs - accumulated) / dur;
                break;
            }
            accumulated += dur;
            segment = i + 1;
        }

        // If we're in the last waypoint's orbit duration, stay at last waypoint
        if (segment >= waypoints.size() - 1) {
            OrbitalWaypoint wp = waypoints.get(waypoints.size() - 1);
            return new double[]{wp.x, wp.y, wp.z};
        }

        // Use spline to interpolate position
        double[] result = NaturalCubicSplineInterpolator.evaluate(splineData, segment, t);
        return new double[]{result[0], result[1], result[2]};
    }

    // --- Accessors for the mixin layer ---

    public boolean isActive() {
        return active;
    }

    public double getCamX() { return camX; }
    public double getCamY() { return camY; }
    public double getCamZ() { return camZ; }
    public float getCamYaw() { return camYaw; }
    public float getCamPitch() { return camPitch; }
    public float getCamFov() { return camFov; }

}
