package Mora;

import Mora.renderer.Renderer2D;
import Mora.util.Time;

import java.util.Random;

public class RenderTestScene extends Scene {

    private static final int PARTICLE_COUNT = 100_000;

    private final float[] x = new float[PARTICLE_COUNT];
    private final float[] y = new float[PARTICLE_COUNT];

    private final float[] vx = new float[PARTICLE_COUNT];
    private final float[] vy = new float[PARTICLE_COUNT];

    private Renderer2D renderer;

    private int frameCount;
    private double sampleStart;

    @Override
    public void init() {
        renderer = new Renderer2D(120_000);

        Random random = new Random(42);

        int width = Window.get().getWidth();
        int height = Window.get().getHeight();

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            x[i] = random.nextFloat() * width;
            y[i] = random.nextFloat() * height;

            vx[i] = (random.nextFloat() - 0.5f) * 200;
            vy[i] = (random.nextFloat() - 0.5f) * 200;
        }

        sampleStart = Time.getTime();
    }

    @Override
    public void update(float dt) {

        int width = Window.get().getWidth();
        int height = Window.get().getHeight();

        for (int i = 0; i < PARTICLE_COUNT; i++) {

            x[i] += vx[i] * dt;
            y[i] += vy[i] * dt;

            if (x[i] < 0) {
                x[i] = 0;
                vx[i] = Math.abs(vx[i]);

            } else if (x[i] > width) {
                x[i] = width;
                vx[i] = -Math.abs(vx[i]);
            }

            if (y[i] < 0) {
                y[i] = 0;
                vy[i] = Math.abs(vy[i]);

            } else if (y[i] > height) {
                y[i] = height;
                vy[i] = -Math.abs(vy[i]);
            }
        }
    }

    @Override
    public void render() {
        int width = Window.get().getWidth();
        int height = Window.get().getHeight();

        renderer.beginPoints(width, height, 3.0f);

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float t = (i % 100) / 99.0f;

            renderer.drawPoint(
                    x[i], y[i],
                    0.35f + t * 0.35f,
                    0.80f - t * 0.30f,
                    1.0f,
                    1.0f
            );
        }

        renderer.end();

        renderer.beginTriangles(width, height);

        renderer.drawRect(
                12, 12, 36, 6,
                0.3f, 0.7f, 1.0f, 1.0f
        );

        renderer.drawRect(
                52, 12, 36, 6,
                0.6f, 0.4f, 1.0f, 1.0f
        );

        renderer.end();

        frameCount++;

        double now = Time.getTime();
        double elapsed = now - sampleStart;

        if (elapsed >= 2.0) {
            double fps = frameCount / elapsed;

            System.out.printf(
                    "Particles: %,d | FPS: %.1f | Frame: %.2f ms%n",
                    PARTICLE_COUNT,
                    fps,
                    1000.0 / fps
            );

            frameCount = 0;
            sampleStart = now;
        }
    }

    @Override
    public void dispose() {
        if (renderer != null) {
            renderer.close();
        }
    }
}