package Mora;

import Mora.renderer.Renderer2D;
import Mora.ui.LabUI;
import Mora.simulation.ParticleSettings;
import Mora.ui.WorkspaceLayout;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_LEFT;
import static org.lwjgl.glfw.GLFW.GLFW_MOUSE_BUTTON_RIGHT;
import static org.lwjgl.opengl.GL11.*;
import Mora.simulation.SolarSystem;
import java.util.Random;

public class ParticleScene extends Scene {

    private static final int PARTICLE_COUNT =
            ParticleSettings.MAX_PARTICLES;

    private final ParticleSettings settings =
            new ParticleSettings();

    private WorkspaceLayout layout;
    private SolarSystem solar;
    private boolean inCanvas;
    private boolean sunOn;
    private boolean wasLeft;
    private boolean launch;
    private boolean push;

    private float sunX;
    private float sunY;
    private static final float MAX_SPEED = 1600.0f;

    private final float[] x = new float[PARTICLE_COUNT];
    private final float[] y = new float[PARTICLE_COUNT];

    private final float[] vx = new float[PARTICLE_COUNT];
    private final float[] vy = new float[PARTICLE_COUNT];
    private final int[] next = new int[PARTICLE_COUNT];
    private final int[] viewport = new int[4];
    private int[] head = new int[0];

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

        for (int i = 0; i < PARTICLE_COUNT; i++) {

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

        if (settings.isLife()) {
            settings.life.update(dt);
            return;
        }

        int width = layout.getViewportWidth();
        int height = layout.getViewportHeight();

        if (solar != null) {
            float sign = !inCanvas ? 0
                    : push ? -1
                    : sunOn ? 1 : 0;

            float pull = sign * Math.clamp(
                    settings.mouseForce[0] / 5000.0f,
                    0.0f,
                    1.0f
            );

            solar.update(
                    dt,
                    layout,
                    sunX,
                    sunY,
                    pull,
                    settings.speed
            );

            settings.bodies = solar.count();

            return;
        }

        float damping = (float) Math.exp(
                -settings.damping[0] * dt
        );

        float force = settings.mouseForce[0] * 100.0f;

        for (int i = 0; i < settings.count[0]; i++) {
            if ((sunOn || push) && force > 0) {
                float dx = sunX - x[i];
                float dy = sunY - y[i];

                float distanceSquared = dx * dx + dy * dy;

                float k = force / (distanceSquared + 6400.0f);

                if (launch && !push) {
                    float orbit = (float) Math.sqrt(k)
                            * (0.45f + 0.05f * (i % 11));

                    vx[i] = vx[i] * 0.4f - dy * orbit;
                    vy[i] = vy[i] * 0.4f + dx * orbit;
                }

                float pull = (push ? -k : k) * dt;

                vx[i] += dx * pull;
                vy[i] += dy * pull;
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

        launch = false;

        collide(width, height);
    }

    private void collide(int width, int height) {
        float size = settings.size[0];

        int cell = Math.max(
                6,
                (int) Math.ceil(size)
        );

        int cols = width / cell + 3;
        int rows = height / cell + 3;

        if (head.length < cols * rows) {
            head = new int[cols * rows];
        }

        java.util.Arrays.fill(
                head,
                0,
                cols * rows,
                -1
        );

        for (int i = 0; i < settings.count[0]; i++) {
            int bin = (1 + (int) y[i] / cell) * cols
                    + 1 + (int) x[i] / cell;

            for (int row = -1; row <= 1; row++) {
                for (int col = -1; col <= 1; col++) {
                    int j = head[bin + row * cols + col];

                    for (int n = 0;
                        j >= 0 && n < 8;
                        n++, j = next[j]) {
                        float dx = x[i] - x[j];
                        float dy = y[i] - y[j];

                        float d2 = dx * dx + dy * dy;

                        if (d2 >= size * size
                                || d2 < 0.0001f) {
                            continue;
                        }

                        float dot =
                                (vx[i] - vx[j]) * dx
                                + (vy[i] - vy[j]) * dy;

                        if (dot >= 0) {
                            continue;
                        }

                        float impulse = 0.98f * dot / d2;

                        vx[i] -= impulse * dx;
                        vy[i] -= impulse * dy;

                        vx[j] += impulse * dx;
                        vy[j] += impulse * dy;
                    }
                }
            }

            next[i] = head[bin];
            head[bin] = i;
        }
    }

    @Override
    public void drawUI(LabUI ui) {

        int previousWidth = layout.getViewportWidth();
        int previousHeight = layout.getViewportHeight();

        ui.drawWorkspace(settings);

        layout = ui.getLayout();

        float mx = MouseListener.getX()
                - layout.getLeftWidth();

        float my = MouseListener.getY();

        boolean inside = !ui.wantsMouse()
                && mx >= 0
                && mx < layout.getViewportWidth()
                && my >= 0
                && my < layout.getViewportHeight();
        inCanvas = inside;

        boolean left = MouseListener.mouseButtonDown(
                GLFW_MOUSE_BUTTON_LEFT
        );

        if (settings.isLife()) {
            solar = null;
            settings.resetRequested = false;

            wasLeft = left;

            boolean right = MouseListener.mouseButtonDown(
                    GLFW_MOUSE_BUTTON_RIGHT
            );

            settings.life.paint(
                    layout,
                    mx,
                    my,
                    inside && left,
                    inside && right
            );
            return;
        }

        if (inside && left && !wasLeft) {
            sunOn = !sunOn;
            launch = sunOn;
        }

        wasLeft = left;

        push = inside && MouseListener.mouseButtonDown(
                GLFW_MOUSE_BUTTON_RIGHT
        );

        if (inside) {
            sunX = mx;
            sunY = my;
        }

        settings.count[0] = Math.max(
                100,
                Math.min(settings.count[0], PARTICLE_COUNT)
        );

        if (settings.resetRequested) {

            sunOn = false;
            launch = false;
            push = false;

            if (settings.isSolar()) {
                solar = new SolarSystem(
                        layout,
                        settings.fragments
                );

                settings.bodies = solar.count();
            } else {
                solar = null;

                resetParticles();
            }

            if (settings.isSandbox() && settings.orbitRequested) {
                sunX = layout.getViewportWidth() * 0.5f;
                sunY = layout.getViewportHeight() * 0.5f;

                sunOn = true;
                launch = true;
            }

            settings.orbitRequested = false;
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

        glGetIntegerv(GL_VIEWPORT, viewport);

        float scaleX = (float) viewport[2] / width;
        float scaleY = (float) viewport[3] / height;

        int clipX = Math.round(
                layout.getLeftWidth() * scaleX
        );
        int clipY = Math.round(
                layout.getStatusHeight() * scaleY
        );
        int clipRight = Math.round(
                (width - layout.getRightWidth()) * scaleX
        );

        glEnable(GL_SCISSOR_TEST);

        glScissor(
                clipX,
                clipY,
                Math.max(0, clipRight - clipX),
                Math.max(0, viewport[3] - clipY)
        );

        if (settings.isLife()) {
            settings.life.draw(
                    renderer,
                    layout,
                    width,
                    height
            );

            glDisable(GL_SCISSOR_TEST);

            return;
        }

        if (solar != null) {
            solar.draw(
                    renderer,
                    layout,
                    width,
                    height,
                    settings.guides
            );

            if (inCanvas) {
                drawGravityIndicator(width, height);
            }

            glDisable(GL_SCISSOR_TEST);

            return;
        }

        renderer.beginPoints(
                width,
                height,
                settings.size[0]
        );

        float light = settings.brightness[0]* Math.min(
                1.0f,
                3.0f / settings.size[0]
        );

        for (int i = 0; i < settings.count[0]; i++) {

            float variation = 0.75f
                    + (i % 100) / 396.0f;

            float intensity = light * variation;

            renderer.drawPoint(
                    x[i] + layout.getLeftWidth(),
                    y[i],

                    settings.color[0] * intensity,
                    settings.color[1] * intensity,
                    settings.color[2] * intensity,

                    1.0f
            );
            float t = (i % 100) / 99.0f;
        }
        renderer.end();
        drawGravityIndicator(width, height);
        glDisable(GL_SCISSOR_TEST);
    }

    private void drawGravityIndicator(
            int width,
            int height
    ) {
        if (!sunOn && !push) {
            return;
        }

        float cx = sunX + layout.getLeftWidth();
        float cy = sunY;

        float red = push ? 1.0f : 0.95f;
        float green = push ? 0.35f : 0.82f;
        float blue = push ? 0.30f : 0.45f;

        renderer.beginTriangles(width, height);

        renderer.drawRect(
                cx - 12, cy -1,
                8, 2,
                red, green, blue, 1.0f
        );

        renderer.drawRect(
                cx + 4, cy - 1,
                8, 2,
                red, green, blue, 1.0f
        );

        renderer.drawRect(
                cx - 1, cy - 12,
                2, 8,
                red, green, blue, 1.0f
        );

        renderer.drawRect(
                cx - 1, cy + 4,
                2, 8,
                red, green, blue, 1.0f
        );

        renderer.end();
    }

    @Override
    public void dispose() {
        if (renderer != null) {
            renderer.close();
        }
    }
}