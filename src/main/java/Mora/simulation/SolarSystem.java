package Mora.simulation;

import Mora.renderer.Renderer2D;
import Mora.ui.WorkspaceLayout;

import java.util.ArrayList;
import java.util.Random;

import static java.lang.Math.*;

public class SolarSystem {
    private static final double MU = 600000;
    private static final double STEP = 1.0 / 120;

    private static final int[] COLORS = {
            0xb5a798,
            0xf8bd69,
            0x5bbaff,
            0xe47250,
            0xe9af83,
            0xf3d28c,
            0x63d6cb,
            0x638fff
    };

    private static final double[] A = {
            96, 138, 180, 222,
            306, 352, 398, 444
    };

    private static final double[] E = {
            0.19, 0.007, 0.017, 0.093,
            0.049, 0.056, 0.047, 0.009
    };

    private static class Rock {
        double x, y;
        double vx, vy;
        double phase;

        int mass = 1;

        double radius() {
            return 1.7 * sqrt(mass);

        }
    }

    private final ArrayList<ArrayList<Rock>> bands =
            new ArrayList<>();

    private double time;
    private double pending;
    private double tx, ty;
    private double tvx, tvy;

    public SolarSystem() {
        Random rng = new Random(42);

        for (int i = 0; i < 8; i++) {
            var group = new ArrayList<Rock>();

            bands.add(group);

            for (int j = 0; j < 48; j++) {
                Rock b = new Rock();

                b.phase = 2 * PI * (j / 48.0 - 0.5);

                target(i, b.phase);

                b.x = tx + rng.nextGaussian() * 7;
                b.y = ty + rng.nextGaussian() * 7;

                b.vx = tvx + rng.nextGaussian() * 5;
                b.vy = tvy + rng.nextGaussian() * 5;

                group.add(b);
            }
        }
    }

    private void target(int i, double phase) {
        double a = A[i];
        double e = E[i];

        double n = sqrt(MU / (a * a * a));

        double m = n * time + i * 2.4 + phase;

        double u = m;

        for (int j = 0; j < 5; j++) {
            u -= (u - e * sin(u) - m)
                    / (1 - e * cos(u));
        }

        double f = sqrt(1 - e * e);

        double speed = a * n
                / (1 - e * cos(u));

        tx = a * (cos(u) - e);
        ty = a * f * sin(u);

        tvx = -speed * sin(u);
        tvy = speed * f * cos(u);
    }

    public int count() {
        int total = 0;
        for (var group : bands) {
            total += group.size();
        }

        return total;
    }

    private float scale(WorkspaceLayout layout) {

        return min(
                layout.getViewportWidth(),
                layout.getViewportHeight()
        ) / 1000.0f;
    }

    public void update(
            float dt,
            WorkspaceLayout layout,
            float mx,
            float my,
            float pull
    ) {
        double px = (
                mx - layout.getViewportWidth() * 0.5
                ) / scale(layout);

        double py = (
                my - layout.getViewportHeight() * 0.5
                ) / scale(layout);

        pending += min(dt, 0.1);

        while (pending >= STEP) {
            for (int i = 0; i < 8; i++) {
                var group = bands.get(i);

                double w =
                        (group.size() == 1 ? 1.55 : 2.6)
                        * sqrt(MU / pow(A[i], 3))
                        + (group.size() == 1 ? 0.08 : 0.32);

                for (Rock b :  group) {
                    target(i, b.phase);

                    double r = max(35, hypot(b.x, b.y));

                    double sun = MU / (r * r);

                    double dx = px - b.x;
                    double dy = py - b.y;

                    double d = hypot(dx, dy);

                    double mouse = pull * sun
                            / (max(d, 8)
                            * (1 + d * d / 22500));

                    double ax =
                            -sun * b.x / r + dx * mouse;
                    double ay =
                            -sun * b.y / r + dy * mouse;

                    ax += w * w * (tx - b.x)
                            + 1.6 * w * (tvx - b.vx);

                    ay += w * w * (ty - b.y)
                            + 1.6 * w * (tvy - b.vy);

                    b.vx += ax * STEP;
                    b.vy += ay * STEP;

                    b.x += b.vx * STEP;
                    b.y += b.vy * STEP;

                    b.phase *= 0.996;
                }

                merge(group);
            }

            time += STEP;
            pending -= STEP;
        }
    }

    private void merge(ArrayList<Rock> group) {
        for (int i = 0; i < group.size(); i++) {
            Rock a = group.get(i);

            for (int j = group.size() - 1; j > i; j--) {
                Rock b = group.get(j);

                double dx = b.x - a.x;
                double dy = b.y - a.y;

                double reach = a.radius() + b.radius();

                if (dx * dx + dy * dy > reach * reach) {
                    continue;
                }

                a.mass += b.mass;

                double f = (double) b.mass / a.mass;

                a.x += dy * f;
                a.y += dy + f;

                a.vx += (b.vx - a.vx) * f;
                a.vy += (b.vy - a.vy) * f;

                a.phase += (b.phase - a.phase) * f;

                group.remove(j);
            }
        }
    }

    public void draw(
            Renderer2D renderer,
            WorkspaceLayout layout,
            int width,
            int height,
            boolean guides
    ) {
        float s = scale(layout);

        float cx = layout.getLeftWidth()
                + layout.getViewportWidth() * 0.5f;
        float cy = layout.getViewportHeight() * 0.5f;

        if (guides) {
            renderer.beginPoints(width, height, 1.4f);

            for (int i = 0; i < 8; i++) {
                for (int j = 0; j < 360; j++) {
                    double u = toRadians(j);

                    float dx = (float) (
                            A[i] * (cos(u) - E[i])
                    );
                    float dy = (float) (
                            A[i]
                            * sqrt(1 - E[i] * E[i])
                            * sin(u)
                    );

                    renderer.drawPoint(
                            cx + s * dx,
                            cy + s * dy,
                            0.19f, 0.25f, 0.34f, 1.0f
                    );
                }
            }

            renderer.end();
        }

        renderer.beginPoints(width, height, 1.5f);

        for (int j = 0; j < 240; j++) {

            double a = 262 + 8 * sin(j * 31.7);

            double u = j * 2.4
                    + time * sqrt(MU / (a * a * a));

            renderer.drawPoint(
                    cx + (float) (s * a * cos(u)),
                    cy + (float) (s * a * sin(u)),
                    0.41f, 0.37f, 0.32f, 1.0f
            );
        }

        renderer.end();

        for (int level = 0; level <= 5; level++) {
            renderer.beginPoints(
                    width,
                    height,
                    max(
                            2.0f,
                            s * 3.4f * (float) sqrt(1 << level)
                    )
            );

            for (int i = 0; i <  8; i++) {
                int c = COLORS[i];

                for (Rock b : bands.get(i)) {

                    int sizeLevel =
                            31 - Integer.numberOfLeadingZeros(
                                    b.mass
                            );

                    if (sizeLevel != level) {
                        continue;
                    }

                    renderer.drawPoint(
                            cx + s * (float) b.x,
                            cy + s * (float) b.y,

                            (c >> 16) / 255.0f,
                            ((c >> 8) & 255) / 255.0f,
                            (c & 255) / 255.0f,

                            1.0f
                    );
                }
            }

            renderer.end();
        }

        renderer.beginPoints(width, height, 48 * s);

        renderer.drawPoint(
                cx, cy,
                0.74f, 0.32f, 0.08f, 1.0f
        );

        renderer.end();

        renderer.beginPoints(width, height, 39 * s);

        renderer.drawPoint(
                cx, cy,
                1.0f, 0.83f, 0.41f, 1.0f
        );

        renderer.end();
    }
}
