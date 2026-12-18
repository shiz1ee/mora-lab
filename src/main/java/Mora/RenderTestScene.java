package Mora;

import Mora.renderer.Renderer2D;
import Mora.util.Time;
import Mora.ui.LabUI;
import Mora.simulation.ParticleSettings;
import Mora.ui.WorkspaceLayout;

import java.util.Random;

public class RenderTestScene extends Scene {

    private static final int PARTICLE_COUNT =
            ParticleSettings.MAX_PARTICLES;

    private final ParticleSettings settings =
            new ParticleSettings();

    private WorkspaceLayout layout;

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

        layout = new WorkspaceLayout();

        layout.update(
                Window.get().getWidth(),
                Window.get().getHeight()
        );;

        resetParticles();

        sampleStart = Time.getTime();
    }

    private void resetParticles() {
        Random random = new Random();

        int width = layout.getViewportWidth();
        int height = layout.getViewportHeight();

        for (int i = 0; i < PARTICLE_COUNT; i++) {

            x[i] = random.nextFloat() * width;
            y[i] = random.nextFloat() * height;

            vx[i] = (random.nextFloat() - 0.5f) * 200;
            vy[i] = (random.nextFloat() - 0.5f) * 200;
        }
    }

    @Override
    public void update(float dt) {

        int width = layout.getViewportWidth();
        int height = layout.getViewportHeight();

        float damping = (float) Math.exp(
                -settings.damping[0] * dt
        );

        for (int i = 0; i < PARTICLE_COUNT; i++) {

            vy[i] += settings.gravity[0] * dt;

            vx[i] *= damping;
            vy[i] *= damping;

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
    public void drawUI(LabUI ui) {

        ui.drawWorkspace(settings);

        layout = ui.getLayout();

        settings.count[0] = Math.max(
                100,
                Math.min(settings.count[0], PARTICLE_COUNT)
        );

        if (settings.resetRequested) {
            resetParticles();
            settings.resetRequested = false;
        }
    }

    @Override
    public void render() {
        int width = Window.get().getWidth();
        int height = Window.get().getHeight();

        renderer.beginPoints(
                width,
                height,
                settings.size[0]
        );

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            float t = (i % 100) / 99.0f;

            renderer.drawPoint(
                    x[i] + layout.getLeftWidth(), y[i],
                    0.35f + t * 0.35f,
                    0.80f - t * 0.30f,
                    1.0f,
                    1.0f
            );
        }

        renderer.end();

        frameCount++;

        double now = Time.getTime();
        double elapsed = now - sampleStart;

        if (elapsed >= 2.0) {
            double fps = frameCount / elapsed;

            System.out.printf(
                    "Particles: %,d | FPS: %.1f | Frame: %.2f ms%n",
                    settings.count[0],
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