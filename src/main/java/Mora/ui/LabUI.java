package Mora.ui;

import imgui.ImGui;
import imgui.gl3.ImGuiImplGl3;
import imgui.glfw.ImGuiImplGlfw;
import Mora.Window;
import Mora.simulation.ParticleSettings;

import imgui.flag.ImGuiWindowFlags;
import imgui.flag.ImGuiCol;

public class LabUI implements AutoCloseable {

    private final ImGuiImplGlfw glfw = new ImGuiImplGlfw();
    private final ImGuiImplGl3 gl3 = new ImGuiImplGl3();

    private boolean contextCreated;
    private boolean glfwInitialized;
    private boolean glInitialized ;

    private boolean paused;

    private final WorkspaceLayout layout =
            new WorkspaceLayout();

    private static final int PANEL_FLAGS =
            ImGuiWindowFlags.NoTitleBar
            | ImGuiWindowFlags.NoResize
            | ImGuiWindowFlags.NoMove
            | ImGuiWindowFlags.NoCollapse
            | ImGuiWindowFlags.NoSavedSettings;

    public void init(long windowHandle) {
        ImGui.createContext();
        contextCreated = true;

        ImGui.getIO().setIniFilename(null);

        ImGui.styleColorsDark();
        applyTheme();

        glfwInitialized = glfw.init(windowHandle, true);

        if (!glfwInitialized) {
            throw new IllegalStateException(
                    "Faied to initialize ImGui GLFW"
            );

        }

        glInitialized = gl3.init("#version 330 core");

        if (!glInitialized) {
            throw new IllegalStateException(
                    "Failed to initialize ImGui OpenGL"
            );
        }
    }

    public void beginFrame() {
        gl3.newFrame();
        glfw.newFrame();
        ImGui.newFrame();
    }

    public void endFrame() {
        ImGui.render();
        gl3.renderDrawData(ImGui.getDrawData());
    }

    public boolean isPaused() {
        return paused;
    }

    public void drawWorkspace(ParticleSettings settings) {

        int width = Window.get().getWidth();
        int height = Window.get().getHeight();

        layout.update(width, height);

        drawSidebar(settings);
        drawParameters(settings, width);
        drawStatusBar(settings, width);
    }

    public WorkspaceLayout getLayout() {
        return layout;
    }

    private void drawSidebar(ParticleSettings settings) {
        ImGui.setNextWindowPos(0, 0);

        ImGui.setNextWindowSize(
                layout.getLeftWidth(),
                layout.getViewportHeight()
        );

        if (ImGui.begin("##Sidebar", PANEL_FLAGS)) {
            ImGui.textColored(
                    0.50f, 0.75f, 1.0f, 1.0f,
                    "MORA LAB"
            );

            ImGui.textDisabled("Simulation Lab");

            ImGui.spacing();
            ImGui.separator();
            ImGui.spacing();

            ImGui.textDisabled("WORKSPACE");

            ImGui.text("Particle Sandbox");

            ImGui.spacing();
            ImGui.separator();
            ImGui.spacing();

            ImGui.textDisabled("PRESETS");

            float width = ImGui.getContentRegionAvailX();

            if (ImGui.button("Default", width, 28)) {
                settings.resetDefaults();
            }

            if (ImGui.button("Zero Gravity", width, 28)) {
                settings.gravity[0] = 0.0f;
                settings.damping[0] = 0.0f;
                settings.resetRequested = true;
            }

            if (ImGui.button("Rain", width, 28)) {
                settings.gravity[0] = 500.0f;
                settings.damping[0] = 0.15f;
                settings.resetRequested = true;
            }

            ImGui.spacing();
            ImGui.separator();
            ImGui.spacing();

            ImGui.textDisabled("CONTROLS");

            ImGui.text("LMB Attract");
            ImGui.text("RMB Repel");
        }

        ImGui.end();
    }

    private void drawParameters(
            ParticleSettings settings,
            int windowWidth
    ) {
        ImGui.setNextWindowPos(
                windowWidth - layout.getRightWidth(),
                0
        );

        ImGui.setNextWindowSize(
                layout.getRightWidth(),
                layout.getViewportHeight()
        );

        if (ImGui.begin("##Parameters", PANEL_FLAGS)) {
            ImGui.text("PARAMETERS");

            ImGui.separator();
            ImGui.spacing();

            ImGui.text("Particle count");

            ImGui.setNextItemWidth(-1.0f);

            ImGui.sliderInt(
                    "##Count",
                    settings.count,
                    100,
                    ParticleSettings.MAX_PARTICLES
            );

            ImGui.text("Particle size");

            ImGui.setNextItemWidth(-1.0f);

            ImGui.sliderFloat(
                    "##Size",
                    settings.size,
                    1.0f,
                    12.0f
            );

            ImGui.text("Gravity");

            ImGui.setNextItemWidth(-1.0f);

            ImGui.sliderFloat(
                    "##Gravity",
                    settings.gravity,
                    -1000.0f,
                    1000.0f
            );

            ImGui.text("Damping");

            ImGui.setNextItemWidth(-1.0f);

            ImGui.sliderFloat(
                    "##Damping",
                    settings.damping,
                    0.0f,
                    3.0f
            );

            ImGui.text("Mouse force");

            ImGui.setNextItemWidth(-1.0f);

            ImGui.sliderFloat(
                    "##Force",
                    settings.mouseForce,
                    0.0f,
                    5000.0f
            );

            ImGui.spacing();
            ImGui.separator();
            ImGui.spacing();

            float width = ImGui.getContentRegionAvailX();

            if (ImGui.button(
                    paused ? "Resume" : "Pause",
                    width,
                    30
            )) {
                paused = !paused;
            }

            if (ImGui.button("Reset", width, 30)) {
                settings.resetRequested = true;
            }
        }

        ImGui.end();
    }

    private void drawStatusBar(
            ParticleSettings settings,
            int windowWidth
    ) {
        ImGui.setWindowPos(
                0,
                layout.getViewportHeight()
        );

        ImGui.setNextWindowSize(
                windowWidth,
                layout.getStatusHeight()
        );

        int flags = PANEL_FLAGS
                | ImGuiWindowFlags.NoScrollbar
                | ImGuiWindowFlags.NoScrollWithMouse;

        if (ImGui.begin("##StatusBar", flags)) {
            float fps = ImGui.getIO().getFramerate();

            if (paused) {
                ImGui.textColored(
                        1.0f, 0.76f, 0.35f, 1.0f,
                        "PAUSED"
                );
            } else {
                ImGui.textColored(
                        0.40f, 0.85f, 0.65f, 1.0f,
                        "RUNNING"
                );
            }

            ImGui.sameLine(110);

            ImGui.text("FPS " + Math.round(fps));

            ImGui.sameLine(220);

            float frameTime = 1000.0f / Math.max(fps, 1.0f);

            ImGui.text(
                    "Frame "
                            + Math.round(frameTime * 100) / 100.0f
                            + " ms"
            );

            ImGui.sameLine(390);

            ImGui.text("Particles " + settings.count[0]);

            ImGui.sameLine(570);

            ImGui.textDisabled("OpenGL 3.3");
        }

        ImGui.end();
    }

    public boolean wantsMouse() {
        return ImGui.getIO().getWantCaptureMouse();
    }

    public boolean wantsKeyboard() {
        return ImGui.getIO().getWantCaptureKeyboard();
    }

    @Override
    public void close() {

        if (glInitialized) {
            gl3.shutdown();
            glInitialized = false;
        }

        if (glfwInitialized) {
            glfw.shutdown();
            glfwInitialized = false;
        }

        if (contextCreated) {
            ImGui.destroyContext();
            contextCreated = false;
        }
    }

    private void applyTheme() {
        var style = ImGui.getStyle();

        style.setWindowRounding(0.0f);
        style.setFrameRounding(3.0f);
        style.setGrabRounding(3.0f);

        style.setWindowBorderSize(1.0f);
        style.setFrameBorderSize(0.0f);

        style.setWindowPadding(12.0f, 8.0f);
        style.setFramePadding(8.0f, 5.0f);
        style.setItemSpacing(8.0f, 8.0f);

        style.setColor(
                ImGuiCol.WindowBg,
                0.075f, 0.090f, 0.120f, 1.0f
        );

        style.setColor(
                ImGuiCol.WindowBg,
                0.075f, 0.090f, 0.120f, 1.0f
        );

        style.setColor(
                ImGuiCol.Border,
                0.16f, 0.19f, 0.24f, 1.0f
        );

        style.setColor(
                ImGuiCol.Text,
                0.85f, 0.89f, 0.95f, 1.0f
        );

        style.setColor(
                ImGuiCol.TextDisabled,
                0.48f, 0.55f, 0.65f, 1.0f
        );
        style.setColor(
                ImGuiCol.FrameBg,
                0.12f, 0.15f, 0.20f, 1.0f
        );

        style.setColor(
                ImGuiCol.FrameBgHovered,
                0.16f, 0.22f, 0.30f, 1.0f
        );

        style.setColor(
                ImGuiCol.FrameBgActive,
                0.19f, 0.28f, 0.38f, 1.0f
        );

        style.setColor(
                ImGuiCol.Button,
                0.13f, 0.19f, 0.27f, 1.0f
        );

        style.setColor(
                ImGuiCol.ButtonHovered,
                0.20f, 0.32f, 0.46f, 1.0f
        );

        style.setColor(
                ImGuiCol.ButtonActive,
                0.27f, 0.42f, 0.60f, 1.0f
        );

        style.setColor(
                ImGuiCol.SliderGrab,
                0.36f, 0.66f, 0.95f, 1.0f
        );

        style.setColor(
                ImGuiCol.SliderGrabActive,
                0.58f, 0.80f, 1.0f, 1.0f
        );
    }
}
