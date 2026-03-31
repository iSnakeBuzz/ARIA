package rip.snake.aria.client.cinematic;

import rip.snake.games.model.CinematicKeyframe;

import java.util.List;

public final class NaturalCubicSplineInterpolator {

    private NaturalCubicSplineInterpolator() {}

    public static class SplineData {
        final double[] params;
        final double[][] cx, cy, cz, cyaw, cpitch, cfov, croll;
        final float[] sourceFovs;
        final float[] sourceRolls;

        SplineData(double[] params,
                   double[][] cx, double[][] cy, double[][] cz,
                   double[][] cyaw, double[][] cpitch, double[][] cfov,
                   double[][] croll,
                   float[] sourceFovs, float[] sourceRolls) {
            this.params = params;
            this.cx = cx; this.cy = cy; this.cz = cz;
            this.cyaw = cyaw; this.cpitch = cpitch; this.cfov = cfov;
            this.croll = croll;
            this.sourceFovs = sourceFovs;
            this.sourceRolls = sourceRolls;
        }
    }

    /**
     * Precompute all spline coefficients from the keyframe list.
     * Call this once when the cinematic starts, store in CinematicController.
     */
    public static SplineData precompute(List<CinematicKeyframe> kfs) {
        int n = kfs.size();

        // Arc-length parameterization
        double[] params = new double[n];
        params[0] = 0;
        for (int i = 1; i < n; i++) {
            params[i] = params[i - 1] + dist3D(kfs.get(i - 1), kfs.get(i));
            if (params[i] - params[i - 1] < 1e-6) params[i] = params[i - 1] + 1e-6;
        }

        double[] xs = new double[n], ys = new double[n], zs = new double[n];
        double[] rawYaw = new double[n], rawPitch = new double[n], fovs = new double[n];
        double[] rolls = new double[n];

        for (int i = 0; i < n; i++) {
            CinematicKeyframe k = kfs.get(i);
            xs[i] = k.x; ys[i] = k.y; zs[i] = k.z;
            rawYaw[i] = k.yaw; rawPitch[i] = k.pitch; fovs[i] = k.fov;
            rolls[i] = k.roll;
        }

        // Unwrap angles so the spline takes the shortest rotation path
        double[] yaws   = unwrapAngles(rawYaw);
        double[] pitches = unwrapAngles(rawPitch);

        float[] sourceFovs = new float[n];
        float[] sourceRolls = new float[n];
        for (int i = 0; i < n; i++) {
            sourceFovs[i] = kfs.get(i).fov;
            sourceRolls[i] = kfs.get(i).roll;
        }

        return new SplineData(
                params,
                buildCoeffs(params, xs),
                buildCoeffs(params, ys),
                buildCoeffs(params, zs),
                buildCoeffs(params, yaws),
                buildCoeffs(params, pitches),
                buildCoeffs(params, fovs),
                buildCoeffs(params, rolls),
                sourceFovs, sourceRolls
        );
    }

    /**
     * Evaluate the spline at a given segment + local t [0, 1].
     */
    public static double[] evaluate(SplineData spline, int segment, double t) {
        int n = spline.params.length;
        if (segment < 0)      { segment = 0;     t = 0.0; }
        if (segment >= n - 1) { segment = n - 2; t = 1.0; }

        double tGlobal = spline.params[segment]
                + t * (spline.params[segment + 1] - spline.params[segment]);

        double x     = eval(spline.cx,     spline.params, segment, tGlobal);
        double y     = eval(spline.cy,     spline.params, segment, tGlobal);
        double z     = eval(spline.cz,     spline.params, segment, tGlobal);
        float  yaw   = (float) eval(spline.cyaw,   spline.params, segment, tGlobal);
        float  pitch = (float) eval(spline.cpitch, spline.params, segment, tGlobal);
        double et = (1.0 - Math.cos(t * Math.PI)) / 2.0;
        float  fov   = (float) (spline.sourceFovs[segment]
                + (spline.sourceFovs[segment + 1] - spline.sourceFovs[segment]) * et);
        float  roll  = (float) (spline.sourceRolls[segment]
                + (spline.sourceRolls[segment + 1] - spline.sourceRolls[segment]) * et);

        return new double[]{x, y, z, yaw, pitch, fov, roll};
    }

    // ─── Natural cubic spline via Thomas algorithm ───────────────────────────

    private static double[][] buildCoeffs(double[] t, double[] y) {
        int n = t.length;
        int m = n - 1;

        double[] h = new double[m];
        for (int i = 0; i < m; i++) h[i] = t[i + 1] - t[i];

        // Solve tridiagonal system for second derivatives M[]
        double[] M = solveSecondDerivatives(h, y, n);

        // Assemble [a, b, c, d] per segment
        double[][] coeffs = new double[m][4];
        for (int i = 0; i < m; i++) {
            coeffs[i][0] = y[i];
            coeffs[i][1] = (y[i + 1] - y[i]) / h[i] - h[i] * (2 * M[i] + M[i + 1]) / 6.0;
            coeffs[i][2] = M[i] / 2.0;
            coeffs[i][3] = (M[i + 1] - M[i]) / (6.0 * h[i]);
        }
        return coeffs;
    }

    private static double[] solveSecondDerivatives(double[] h, double[] y, int n) {
        double[] M = new double[n]; // natural BC: M[0] = M[n-1] = 0

        if (n <= 2) return M;

        int size = n - 2;
        double[] diag  = new double[size];
        double[] band  = new double[size - 1];
        double[] rhs   = new double[size];

        for (int i = 0; i < size; i++) {
            diag[i] = 2.0 * (h[i] + h[i + 1]);
            rhs[i]  = 6.0 * ((y[i + 2] - y[i + 1]) / h[i + 1]
                            - (y[i + 1] - y[i])     / h[i]);
        }
        for (int i = 0; i < size - 1; i++) band[i] = h[i + 1];

        // Thomas forward sweep
        double[] c = diag.clone(), d = rhs.clone();
        for (int i = 1; i < size; i++) {
            double factor = band[i - 1] / c[i - 1];
            c[i] -= factor * band[i - 1];
            d[i] -= factor * d[i - 1];
        }

        // Back substitution
        double[] sol = new double[size];
        sol[size - 1] = d[size - 1] / c[size - 1];
        for (int i = size - 2; i >= 0; i--)
            sol[i] = (d[i] - band[i] * sol[i + 1]) / c[i];

        for (int i = 0; i < size; i++) M[i + 1] = sol[i];
        return M;
    }

    private static double eval(double[][] coeffs, double[] params, int seg, double t) {
        double dt = t - params[seg];
        double[] c = coeffs[seg];
        return c[0] + c[1] * dt + c[2] * dt * dt + c[3] * dt * dt * dt;
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    /**
     * Unwrap angle array to be continuous (no 360-degree jumps).
     * Allows the spline to rotate naturally through the shortest path.
     */
    private static double[] unwrapAngles(double[] angles) {
        double[] u = angles.clone();
        for (int i = 1; i < u.length; i++) {
            double diff = u[i] - u[i - 1];
            while (diff >  180) diff -= 360;
            while (diff < -180) diff += 360;
            u[i] = u[i - 1] + diff;
        }
        return u;
    }

    private static double dist3D(CinematicKeyframe a, CinematicKeyframe b) {
        double dx = b.x - a.x, dy = b.y - a.y, dz = b.z - a.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}