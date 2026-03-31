package rip.snake.aria.client.cinematic;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.Perspective;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import rip.snake.games.model.CinematicKeyframe;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Singleton controller that manages the active cinematic camera sequence.
 * Thread-safe for access from both the client tick and render threads.
 */
public final class CinematicController {

    private static final CinematicController INSTANCE = new CinematicController();

    // Active cinematic state — volatile for cross-thread visibility
    private volatile String activeCinematicId = null;
    private volatile List<CinematicKeyframe> keyframes = null;
    private volatile long startTimeMs = 0;
    private volatile boolean active = false;

    private NaturalCubicSplineInterpolator.SplineData splineData;

    // Interpolated camera state (written by tick/render, read by mixin)
    private volatile double camX, camY, camZ;
    private volatile float camYaw, camPitch, camFov;
    private volatile double camRoll;

    private int currentSegment = -1;
    private final Set<Integer> playedSoundKeyframes = new HashSet<>();

    private CinematicController() {
    }

    public static CinematicController getInstance() {
        return INSTANCE;
    }

    /**
     * Starts a new cinematic sequence. Replaces any currently active one.
     * Must be called from the client/render thread.
     */
    public void start(String cinematicId, List<CinematicKeyframe> keyframes) {
        if (keyframes == null || keyframes.size() < 2) return;

        this.keyframes = List.copyOf(keyframes);
        this.activeCinematicId = cinematicId;
        this.startTimeMs = System.currentTimeMillis();

        // Initialize camera to first keyframe
        CinematicKeyframe first = keyframes.get(0);
        this.camX = first.x;
        this.camY = first.y;
        this.camZ = first.z;
        this.camYaw = first.yaw;
        this.camPitch = first.pitch;
        this.camFov = first.fov;
        this.camRoll = first.roll;

        this.currentSegment = -1;
        this.playedSoundKeyframes.clear();

        this.splineData = NaturalCubicSplineInterpolator.precompute(keyframes);

        double totalArcLength = 0;
        double[] segmentLengths = new double[keyframes.size() - 1];
        for (int i = 0; i < keyframes.size() - 1; i++) {
            CinematicKeyframe a = keyframes.get(i);
            CinematicKeyframe b = keyframes.get(i + 1);
            double dx = b.x - a.x, dy = b.y - a.y, dz = b.z - a.z;
            segmentLengths[i] = Math.sqrt(dx*dx + dy*dy + dz*dz);
            totalArcLength += segmentLengths[i];
        }

        long totalDuration = keyframes.stream()
                .mapToLong(k -> k.durationMs)
                .sum();

        if (totalArcLength > 1e-6) {
            for (int i = 0; i < keyframes.size() - 1; i++) {
                long newDuration = (long) ((segmentLengths[i] / totalArcLength) * totalDuration);
                keyframes.get(i).durationMs = Math.max(newDuration, 100L);
            }
        }

        this.active = true;

        MinecraftClient.getInstance().execute(() -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.options.setPerspective(Perspective.THIRD_PERSON_BACK);
            mc.options.hudHidden = true;
        });
    }

    /**
     * Cancels the cinematic with the given ID, or any cinematic if id is "*".
     */
    public void cancel(String cinematicId) {
        if (!active) return;
        if ("*".equals(cinematicId) || cinematicId.equals(this.activeCinematicId)) {
            stop();
        }
    }

    /**
     * Stops the current cinematic and resets state.
     */
    private void stop() {
        this.active = false;
        this.activeCinematicId = null;
        this.keyframes = null;
        this.splineData = null;
        this.currentSegment = -1;
        this.playedSoundKeyframes.clear();

        MinecraftClient.getInstance().execute(() -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            mc.options.setPerspective(Perspective.FIRST_PERSON);
            mc.options.hudHidden = false;
        });
    }

    /**
     * Updates the interpolated camera position based on elapsed time.
     * Should be called every frame for maximum smoothness.
     *
     * @param tickDelta partial tick delta (unused — we use real time)
     */
    public void updateCamera(float tickDelta) {
        if (!active) return;

        List<CinematicKeyframe> kf = this.keyframes;
        if (kf == null || kf.size() < 2) {
            stop();
            return;
        }

        long elapsed = System.currentTimeMillis() - startTimeMs;

        // Determine which segment we are in
        long accumulated = 0;
        int segment = -1;
        double t = 0.0;

        for (int i = 0; i < kf.size() - 1; i++) {
            long duration = kf.get(i).durationMs;
            if (duration <= 0) duration = 1; // Avoid division by zero

            if (elapsed < accumulated + duration) {
                segment = i;
                t = (double) (elapsed - accumulated) / duration;
                break;
            }
            accumulated += duration;
        }

        // Past the last segment — cinematic is finished
        if (segment == -1) {
            CinematicKeyframe last = kf.get(kf.size() - 1);
            this.camX = last.x;
            this.camY = last.y;
            this.camZ = last.z;
            this.camYaw = last.yaw;
            this.camPitch = last.pitch;
            this.camFov = last.fov;
            this.camRoll = last.roll;
            stop();
            return;
        }

        // Check if we advanced to a new segment — play sound of the keyframe we just passed
        if (segment != this.currentSegment) {
            int prevSegment = this.currentSegment;
            this.currentSegment = segment;

            if (prevSegment >= 0 && prevSegment < kf.size()) {
                CinematicKeyframe passed = kf.get(prevSegment);
                if (passed.soundId != null && !playedSoundKeyframes.contains(prevSegment)) {
                    playedSoundKeyframes.add(prevSegment);
                    float vol = passed.soundVolume;
                    float pit = passed.soundPitch;
                    String sid = passed.soundId;
                    MinecraftClient client = MinecraftClient.getInstance();
                    client.execute(() -> {
                        if (client.player != null) {
                            Identifier soundIdentifier = Identifier.of(sid);
                            client.player.playSound(
                                    Registries.SOUND_EVENT.get(soundIdentifier),
                                    vol, pit
                            );
                        }
                    });
                }
            }

            // Also check the keyframe at the current segment index (the one we just entered)
            if (segment >= 0 && segment < kf.size()) {
                CinematicKeyframe entered = kf.get(segment);
                if (entered.soundId != null && !playedSoundKeyframes.contains(segment)) {
                    playedSoundKeyframes.add(segment);
                    float vol = entered.soundVolume;
                    float pit = entered.soundPitch;
                    String sid = entered.soundId;
                    MinecraftClient client = MinecraftClient.getInstance();
                    client.execute(() -> {
                        if (client.player != null) {
                            Identifier soundIdentifier = Identifier.of(sid);
                            client.player.playSound(
                                    Registries.SOUND_EVENT.get(soundIdentifier),
                                    vol, pit
                            );
                        }
                    });
                }
            }
        }

        // Interpolate using Natural Cubic Spline
        double[] result = NaturalCubicSplineInterpolator.evaluate(splineData, segment, t);
        this.camX = result[0];
        this.camY = result[1];
        this.camZ = result[2];
        this.camYaw = (float) result[3];
        this.camPitch = (float) result[4];
        this.camFov = (float) result[5];
        this.camRoll = result[6];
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
    public double getCamRoll() { return camRoll; }

}
