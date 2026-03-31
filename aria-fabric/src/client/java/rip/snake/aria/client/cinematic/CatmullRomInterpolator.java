package rip.snake.aria.client.cinematic;

import rip.snake.games.model.CinematicKeyframe;

import java.util.List;

/**
 * Centripetal Catmull-Rom spline interpolator for smooth camera paths.
 * Uses alpha = 0.5 (centripetal) to avoid cusps and self-intersections.
 */
public final class CatmullRomInterpolator {

    private static final float ALPHA = 0.5f;
    private static final float TENSION = 0.5f; // 0.0 = Catmull-Rom puro, 1.0 = lineal

    public static double[] interpolate(List<CinematicKeyframe> keyframes, int segment, double t) {
        int n = keyframes.size();

        if (segment < 0)      { segment = 0;     t = 0.0; }
        if (segment >= n - 1) { segment = n - 2; t = 1.0; }

        CinematicKeyframe p0 = keyframes.get(Math.max(segment - 1, 0));
        CinematicKeyframe p1 = keyframes.get(segment);
        CinematicKeyframe p2 = keyframes.get(segment + 1);
        CinematicKeyframe p3 = keyframes.get(Math.min(segment + 2, n - 1));

        double dt01 = Math.pow(dist3D(p0, p1), ALPHA);
        double dt12 = Math.pow(dist3D(p1, p2), ALPHA);
        double dt23 = Math.pow(dist3D(p2, p3), ALPHA);

        if (dt01 < 1e-6) dt01 = 1.0;
        if (dt12 < 1e-6) dt12 = 1.0;
        if (dt23 < 1e-6) dt23 = 1.0;

        double x = catmullRom(p0.x, p1.x, p2.x, p3.x, t, dt01, dt12, dt23);
        double y = catmullRom(p0.y, p1.y, p2.y, p3.y, t, dt01, dt12, dt23);
        double z = catmullRom(p0.z, p1.z, p2.z, p3.z, t, dt01, dt12, dt23);

        double st = smootherstep(t);
        float yaw   = lerpAngle(p1.yaw,   p2.yaw,   (float) st);
        float pitch = lerpAngle(p1.pitch, p2.pitch, (float) st);
        float fov   = lerp(p1.fov, p2.fov, (float) st);

        return new double[]{x, y, z, yaw, pitch, fov};
    }

    private static double catmullRom(double v0, double v1, double v2, double v3, double u,
                                     double dt01, double dt12, double dt23) {
        double t0 = 0.0;
        double t1 = t0 + dt01;
        double t2 = t1 + dt12;
        double t3 = t2 + dt23;

        double tParam = t1 + u * (t2 - t1);

        double a1 = (t1 - tParam) / (t1 - t0) * v0 + (tParam - t0) / (t1 - t0) * v1;
        double a2 = (t2 - tParam) / (t2 - t1) * v1 + (tParam - t1) / (t2 - t1) * v2;
        double a3 = (t3 - tParam) / (t3 - t2) * v2 + (tParam - t2) / (t3 - t2) * v3;

        double b1 = (t2 - tParam) / (t2 - t0) * a1 + (tParam - t0) / (t2 - t0) * a2;
        double b2 = (t3 - tParam) / (t3 - t1) * a2 + (tParam - t1) / (t3 - t1) * a3;

        double splineResult = (t2 - tParam) / (t2 - t1) * b1 + (tParam - t1) / (t2 - t1) * b2;

        // Aplicar tensión: mezclar entre Catmull-Rom y lerp lineal
        // TENSION=0 → curva completa, TENSION=1 → completamente lineal (sin overshoot)
        double linearResult = v1 + u * (v2 - v1);
        return splineResult * (1.0 - TENSION) + linearResult * TENSION;
    }

    private static double smootherstep(double t) {
        t = Math.max(0.0, Math.min(1.0, t));
        return t * t * t * (t * (t * 6.0 - 15.0) + 10.0);
    }

    private static float lerpAngle(float a, float b, float t) {
        float diff = ((b - a) % 360.0f + 540.0f) % 360.0f - 180.0f;
        return a + diff * t;
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static double dist3D(CinematicKeyframe a, CinematicKeyframe b) {
        double dx = b.x - a.x;
        double dy = b.y - a.y;
        double dz = b.z - a.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}