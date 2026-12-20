package Mora;

import Mora.renderer.Renderer2D;
import Mora.ui.LabUI;
import Mora.simulation.ParticleSettings;
import Mora.ui.WorkspaceLayout;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;

import java.util.Random;

public class ParticleScene extends Scene {

    private static final int PARTICLE_COUNT =
            ParticleSettings.MAX_PARTICLES;

    private final ParticleSettings settings =
            new ParticleSettings();

    private WorkspaceLayout layout;
    private boolean mouseCaptured;
    private static final float FORCE_RADIUS = 300.0f;
    private static final float MAX_SPEED = 1600.0f;

    private final float[] x = new float[PARTICLE_COUNT];
    private final float[] y = new float[PARTICLE_COUNT];

    private final float[] vx = new float[PARTICLE_COUNT];
    private final float[] vy = new float[PARTICLE_COUNT];

    private Renderer2D renderer;

    @Override
    public void init() {
        renderer = new Renderer2D(120_000);

        layout = new WorkspaceLayout();

        layout.update(
                Window.get().getWidth(),
                Window.get().getHeight()
        );

        resetParticles();
    }

    private void resetParticles() {
        Random random = new Random();

        int width = layout.getViewportWidth();
        int height = layout.getViewportHeight();

        for (int i = 0; i < settings.count[0]; i++) {

            x[i] = random.nextFloat() * width;
            y[i] = random.nextFloat() * height;

            vx[i] = (random.nextFloat() - 0.5f) * 200;
            vy[i] = (random.nextFloat() - 0.5f) * 200;
        }
    }

    private void resizeParticles(
            int previousWidth,
            int previousHeight
    ) {
        float scaleX =
                (float) layout.getViewportWidth()
                        / Math.max(previousWidth, 1);

        float scaleY =
                (float) layout.getViewportHeight()
                        / Math.max(previousHeight, 1);

        for (int i = 0; i < PARTICLE_COUNT; i++) {
            x[i] *= scaleX;
            y[i] *= scaleY;
        }
    }

    @Override
    public void update(float dt) {

        int width = layout.getViewportWidth();
        int height = layout.getViewportHeight();

        float mouseX = MouseListener.getX()
                - layout.getLeftWidth();

        float mouseY = MouseListener.getY();

        boolean insideViewport =
                mouseX >= 0 && mouseX < width
                && mouseY >= 0 && mouseY < height;

        boolean attract = MouseListener.mouseButtonDown(
                GLFW_MOUSE_BUTTON_LEFT
        );

        boolean repel = MouseListener.mouseButtonDown(
                GLFW_MOUSE_BUTTON_RIGHT
        );

        float force = 0.0f;

        if (insideViewport && !mouseCaptured) {
            if (attract && !repel) {
                force = settings.mouseForce[0];
            } else if (repel && !attract) {
                force = -settings.mouseForce[0];
            }
        }

        float damping = (float) Math.exp(
                -settings.damping[0] * dt
        );

        float radiusSquared = FORCE_RADIUS * FORCE_RADIUS;

        for (int i = 0; i < settings.count[0]; i++) {
            if (force != 0.0f) {
                float dx = mouseX - x[i];
                float dy = mouseY - y[i];

                float distanceSquared = dx * dx + dy * dy;

                if (distanceSquared > 1.0f
                        && distanceSquared < radiusSquared) {

                    float distance =
                            (float) Math.sqrt(distanceSquared);

                    float falloff =
                            1.0f - distance / FORCE_RADIUS;

                    float strength = force * falloff * dt;

                    vx[i] += dx / distance * strength;
                    vy[i] += dy / distance * strength;
                }
            }

            vy[i] += settings.gravity[0] * dt;

            vx[i] *= damping;
            vy[i] *= damping;

            float speedSquared =
                    vx[i] * vx[i] + vy[i] * vy[i];

            if (speedSquared > MAX_SPEED * MAX_SPEED) {
                float scale = MAX_SPEED
                        / (float) Math.sqrt(speedSquared);

                vx[i] *= scale;
                vy[i] *= scale;
            }

            x[i] += vx[i] * dt;
            y[i] += vy[i] * dt;

            float radius = settings.size[0] * 0.5f;

            if (x[i] < radius) {
                x[i] = radius;
                vx[i] = Math.abs(vx[i]);
            } else if (x[i] > width - radius) {
                x[i] = width - radius;
                vx[i] = -Math.abs(vx[i]);
            }

            if (y[i] < radius) {
                y[i] = radius;
                vy[i] = Math.abs(vy[i]);
            } else if (y[i] > height - radius) {
                y[i] = height - radius;
                vy[i] = -Math.abs(vy[i]);
            }
        }
    }

    @Override
    public void drawUI(LabUI ui) {

        int previousWidth = layout.getViewportWidth();
        int previousHeight = layout.getViewportHeight();

        ui.drawWorkspace(settings);

        layout = ui.getLayout();

        mouseCaptured = ui.wantsMouse();

        settings.count[0] = Math.max(
                100,
                Math.min(settings.count[0], PARTICLE_COUNT)
        );

        if (settings.resetRequested) {
            resetParticles();
            settings.resetRequested = false;
        } else if (
                previousWidth != layout.getViewportWidth()
                || previousHeight != layout.getViewportHeight()
        ) {
            resizeParticles(previousWidth, previousHeight);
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
    }

    @Override
    public void dispose() {
        if (renderer != null) {
            renderer.close();
        }
    }
}