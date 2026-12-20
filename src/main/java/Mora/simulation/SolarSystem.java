package Mora.simulation;

import Mora.renderer.Renderer2D;
import Mora.ui.WorkspaceLayout;

import java.util.ArrayList;
import java.util.Random;

import static java.lang.Math.*;

public class SolarSystem {
    private static final double MU = 600000;
    private static final double STEP = 1.0 / 60;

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


    private final int perBand;

    private int ticks;

    private static final java.util.Comparator<Rock> BY_X =
            java.util.Comparator.comparingDouble(b -> b.x);

    private class Rock {
        double x, y;
        double vx, vy;
        double phase;
        double capture;

        int mass = 1;

        double radius() {
            return max(
                    1.25,
                    12 * sqrt((double) mass / perBand)
            );

        }
    }


    private final ArrayList<ArrayList<Rock>> bands =
            new ArrayList<>();

    private double time;
    private double pending;
    private double tx, ty;
    private double tvx, tvy;

    public SolarSystem(
            WorkspaceLayout layout,
            int total
    ) {

        perBand = total / 8;

        Random rng = new Random();

        double w = layout.getViewportWidth()
                / scale(layout);

        double h = layout.getViewportHeight()
                / scale(layout);

        for (int i = 0; i < 8; i++) {

            var group = new ArrayList<Rock>();

            bands.add(group);

            for (int j = 0; j < perBand; j++) {

                Rock b = new Rock();

                b.x = (rng.nextDouble() - 0.5) * w;
                b.y = (rng.nextDouble() - 0.5) * h;

                double r = max(
                        45,
                        hypot(b.x, b.y)
                );

                double spin = sqrt(MU / r)
                        * (0.55 + rng.nextDouble() * 0.35);

                b.vx = -spin * b.y / r
                        + rng.nextGaussian() * 4;

                b.vy = spin * b.x / r
                        + rng.nextGaussian() * 4;

                b.capture = 4 + rng.nextDouble() * 11;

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
            float pull,
            float speed
    ) {
        double px = (
                mx - layout.getViewportWidth() * 0.5
        ) / scale(layout);

        double py = (
                my - layout.getViewportHeight() * 0.5
        ) / scale(layout);

        pending += min(dt, 0.1) * speed;

        while (pending >= STEP) {
            for (int i = 0; i < 8; i++) {
                var group = bands.get(i);

                double n = sqrt(MU / pow(A[i], 3));

                double w = group.size() == 1
                        ? max(0.85, 1.55 * n + 0.08)
                        : 2.6 * n + 0.32;

                for (Rock b : group) {
                    double age = time - b.capture;
                    double blend = min(1, max(0, age / 3));

                    double core = max(35, 0.78 * A[i] * blend);
                    double dist = hypot(b.x, b.y);
                    double r = max(core, dist);

                    double sun = MU / (r * r);

                    double dx = px - b.x;
                    double dy = py - b.y;

                    double d = hypot(dx, dy);

                    double falloff = max(
                            0.0,
                            1.0 - d * d / (180.0 * 180.0)
                    );

                    double field = pull * falloff * falloff;

                    double mouse = 320.0 * field / max(d, 32.0);

                    double drag = 2.5 * max(0.0, field);

                    double ax = -sun * b.x / r
                            + dx * mouse
                            - drag * b.vx;

                    double ay = -sun * b.y / r
                            + dy * mouse
                            - drag * b.vy;

                    if (age < 0) {
                        b.phase = IEEEremainder(
                                atan2(b.y, b.x) - n * time - i * 2.4,
                                2 * PI
                        );
                    } else {
                        target(i, b.phase);

                        double k = w * blend
                                * (1.0 - 0.45 * abs(field));
                        ax += k * k * (tx - b.x)
                                + 1.6 * k * (tvx - b.vx);

                        ay += k * k * (ty - b.y)
                                + 1.6 * k * (tvy - b.vy);

                        b.phase *= 0.9958;
                    }

                    b.vx += ax * STEP;
                    b.vy += ay * STEP;

                    b.x += b.vx * STEP;
                    b.y += b.vy * STEP;
                }

                if (ticks % 2 == 0 && group.size() > 1) {
                    merge(group);
                }
            }

            ticks++;
            time += STEP;
            pending -= STEP;
        }
    }

    private void merge(ArrayList<Rock> group) {

        group.sort(BY_X);

        for (int i = 0; i < group.size(); i++) {

            Rock a = group.get(i);

            if (a.mass == 0) {
                continue;
            }

            for (int j = i + 1; j < group.size(); j++) {

                Rock b = group.get(j);

                double dx = b.x - a.x;
                if (dx > 24) {
                    break;
                }

                if (b.mass == 0) {
                    continue;
                }

                double dy = b.y - a.y;

                double reach = a.radius() + b.radius();

                if (dx * dx + dy * dy > reach * reach) {
                    continue;
                }

                a.mass += b.mass;

                double f = (double) b.mass / a.mass;

                a.x += dx * f;
                a.y += dy * f;

                a.vx += (b.vx - a.vx) * f;
                a.vy += (b.vy - a.vy) * f;

                a.phase += (b.phase - a.phase) * f;

                a.capture = min(a.capture, b.capture);

                b.mass = 0;

                break;
            }
        }

        group.removeIf(b -> b.mass == 0);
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

        if (guides && time >= 18) {

            float fade = (float) min(
                    1,
                    (time - 18) / 6
            );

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
                            0.19f * fade,
                            0.25f * fade,
                            0.34f * fade,
                            1.0f
                    );
                }
            }

            renderer.end();
        }

        renderer.beginPoints(width, height, 1.5f);

        for (int j = 0; j < min(240, (time - 16) * 24); j++) {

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

        for (int level = 0; level <= 6; level++) {
            renderer.beginPoints(
                    width,
                    height,
                    max(
                            2.0f,
                            4 * s * level
                    )
            );

            for (int i = 0; i < 8; i++) {
                int c = COLORS[i];

                for (Rock b : bands.get(i)) {

                    int sizeLevel = b.mass == 1
                            ? 0
                            : (int) round(b.radius() / 2);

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
