package Mora.ui;

import imgui.ImGui;
import imgui.gl3.ImGuiImplGl3;
import imgui.glfw.ImGuiImplGlfw;
import Mora.Window;
import Mora.simulation.ParticleSettings;
import imgui.flag.ImGuiInputTextFlags;
import imgui.type.ImFloat;
import imgui.type.ImInt;
import Mora.KeyListener;

import java.io.IOException;
import java.io.InputStream;

import static org.lwjgl.glfw.GLFW.GLFW_KEY_P;

import Mora.simulation.GameOfLife;

import imgui.flag.ImGuiWindowFlags;
import imgui.flag.ImGuiCol;
import Mora.simulation.SimulationMode;

public class LabUI implements AutoCloseable {

    private final ImGuiImplGlfw glfw = new ImGuiImplGlfw();
    private final ImGuiImplGl3 gl3 = new ImGuiImplGl3();

    private boolean contextCreated;
    private boolean glfwInitialized;
    private boolean glInitialized;

    private boolean paused;
    private boolean wasPausePressed;

    private final ImInt countInput = new ImInt();
    private final ImInt rateInput = new ImInt();
    private final ImFloat sizeInput = new ImFloat();
    private final ImFloat gravityInput = new ImFloat();
    private final ImFloat dampingInput = new ImFloat();
    private final ImFloat forceInput = new ImFloat();
    private final ImFloat brightnessInput = new ImFloat();

    private static final float INPUT_WIDTH = 80.0f;
    private static final float BUTTON_HEIGHT = 30.0f;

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
        loadFont();

        glfwInitialized = glfw.init(windowHandle, true);

        if (!glfwInitialized) {
            throw new IllegalStateException(
                    "Failed to initialize ImGui GLFW"
            );

        }

        glInitialized = gl3.init("#version 330 core");

        if (!glInitialized) {
            throw new IllegalStateException(
                    "Failed to initialize ImGui OpenGL"
            );
        }
    }

    private void loadFont() {
        try (InputStream in = LabUI.class.getResourceAsStream(
                "/fonts/Inter-Regular.ttf")) {

            if (in == null) {
                throw new IllegalStateException("Font file not found");
            }

            ImGui.getIO().getFonts()
                    .addFontFromMemoryTTF(in.readAllBytes(), 16.0f);

        } catch (IOException e) {
            throw new IllegalStateException("Could not read font", e);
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

    private void handleShortcuts() {
        boolean pausePressed =
                KeyListener.isKeyPressed(GLFW_KEY_P);

        if (pausePressed
                && !wasPausePressed
                && !wantsKeyboard()) {

            paused = !paused;
        }

        wasPausePressed = pausePressed;
    }

    public void drawWorkspace(ParticleSettings settings) {
        handleShortcuts();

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

    private void drawSimulationSelector(
            ParticleSettings settings
    ) {
        ImGui.textDisabled("SIMULATIONS");

        ImGui.spacing();

        float width = ImGui.getContentRegionAvailX();

        for (SimulationMode mode : SimulationMode.values()) {
            boolean active = settings.mode == mode;

            if (active) {
                ImGui.pushStyleColor(
                        ImGuiCol.Button,
                        0.18f,
                        0.34f,
                        0.53f,
                        1.0f
                );
            }

            if (ImGui.button(
                    mode.getDisplayName(),
                    width,
                    30
            )) {
                if (!active) {
                    settings.switchMode(mode);
                    paused = settings.isLife();
                }
            }

            if (active) {
                ImGui.popStyleColor();
            }
        }
    }

    private void drawLifePresets(
            GameOfLife g,
            float width
    ) {
        ImGui.textDisabled("PATTERNS");

        if (ImGui.button("Glider", width, BUTTON_HEIGHT)) {
            g.load(".#.", "..#", "###");
            paused = true;
        }

        if (ImGui.button("Blinker", width, BUTTON_HEIGHT)) {
            g.load("###");
            paused = true;
        }

        if (ImGui.button("Pulsar", width, BUTTON_HEIGHT)) {
            g.pulsar();
            paused = true;
        }

        if (ImGui.button("Gosper gun", width, BUTTON_HEIGHT)) {
            g.gun();
            paused = true;
        }

        if (ImGui.button("Randomize", width, BUTTON_HEIGHT)) {
            g.randomize();
            paused = true;
        }

        if (ImGui.button("Clear", width, BUTTON_HEIGHT)) {
            g.clear();
            paused = true;
        }
    }

    private void drawSidebar(ParticleSettings settings) {
        ImGui.setNextWindowPos(0, 0);

        ImGui.setNextWindowSize(
                layout.getLeftWidth(),
                layout.getViewportHeight()
        );

        if (ImGui.begin("##Sidebar", PANEL_FLAGS)) {
            ImGui.pushFont(ImGui.getFont(), 24.0f);
            ImGui.textColored(
                    0.50f, 0.75f, 1.0f, 1.0f,
                    "MORA LAB"
            );
            ImGui.popFont();

            ImGui.textDisabled("Simulation Lab");

            ImGui.spacing();
            ImGui.separator();
            ImGui.spacing();

            drawSimulationSelector(settings);

            ImGui.spacing();
            ImGui.separator();
            ImGui.spacing();

            float width = ImGui.getContentRegionAvailX();

            if (settings.isLife()) {
                drawLifePresets(settings.life, width);

            } else if (ImGui.button("Respawn", width, BUTTON_HEIGHT)) {
                settings.resetRequested = true;
                paused = false;
            }

            ImGui.spacing();

            if (settings.isSandbox()) {

                ImGui.textDisabled("PRESETS");

                ImGui.spacing();

                if (ImGui.button("Zero Gravity", width, BUTTON_HEIGHT)) {
                    settings.gravity[0] = 0.0f;
                    settings.damping[0] = 0.0f;
                    settings.resetRequested = true;

                }

                if (ImGui.button("Rain", width, BUTTON_HEIGHT)) {
                    settings.gravity[0] = 500.0f;
                    settings.damping[0] = 0.15f;
                    settings.resetRequested = true;

                }

                if (ImGui.button("Black Hole", width, BUTTON_HEIGHT)) {
                    settings.count[0] = 8000;
                    settings.size[0] = 2.0f;
                    settings.gravity[0] = 0.0f;
                    settings.damping[0] = 0.80f;
                    settings.mouseForce[0] = 5000.0f;

                    settings.color[0] = 0.75f;
                    settings.color[1] = 0.40f;
                    settings.color[2] = 1.0f;

                    settings.brightness[0] = 0.75f;

                    settings.resetRequested = true;
                    settings.orbitRequested = true;


                    paused = false;
                }

                if (ImGui.button("Snowfall", width, BUTTON_HEIGHT)) {
                    settings.count[0] = 2500;
                    settings.size[0] = 3.0f;
                    settings.gravity[0] = 80.0f;
                    settings.damping[0] = 1.5f;
                    settings.mouseForce[0] = 500.0f;

                    settings.color[0] = 0.85f;
                    settings.color[1] = 0.93f;
                    settings.color[2] = 1.0f;

                    settings.brightness[0] = 0.65f;

                    settings.resetRequested = true;
                    settings.orbitRequested = false;

                    paused = false;
                }
            }

            ImGui.spacing();
            ImGui.separator();
            ImGui.spacing();

            ImGui.textDisabled("CONTROLS");

            ImGui.text(
                    settings.isLife()
                            ? "LMB Draw"
                            : "LMB Toggle pull"
            );
            ImGui.text(
                    settings.isLife()
                            ? "RMB Erase"
                            : "RMB Hold repel"
            );

            ImGui.text("P   Pause / Resume");
        }

        ImGui.end();
    }

    private void parameterTooltip(String label) {
        if (!ImGui.isItemHovered()) {
            return;
        }

        String description = switch (label) {

            case "Particle count" -> "Number of active particless.";
            case "Particle Size" -> "Controls particle diameter and collision distance.";
            case "Gravity" -> "Positive values pull down. negative values pull up.";
            case "Damping" -> "Controls how quickly particles lose momentum.";
            case "Gravity well Strength" -> "Controls cursor attraction and repulsion strength.";
            case "Brightness" -> "Adjusts particle color intensity.";

            default -> "";
        };

        if (!description.isEmpty()) {
            ImGui.setTooltip(description);
        }
    }

    private void floatParameter(
            String label,
            float[] value,
            ImFloat input,
            float min,
            float max
    ) {
        ImGui.pushID(label);
        ImGui.text(label);
        parameterTooltip(label);

        float available = ImGui.getContentRegionAvailX();

        ImGui.setNextItemWidth(
                Math.max(40.0f, available - INPUT_WIDTH - 8.0f)
        );

        ImGui.sliderFloat(
                "##Slider",
                value,
                min,
                max,
                ""
        );

        ImGui.sameLine();

        input.set(value[0]);

        ImGui.setNextItemWidth(INPUT_WIDTH);

        if (ImGui.inputFloat(
                "##Value",
                input,
                0.0f,
                0.0f,
                "%.3f",
                ImGuiInputTextFlags.AutoSelectAll
        )) {
            float number = input.get();

            if (Float.isFinite(number)) {
                value[0] = Math.max(
                        min,
                        Math.min(number, max)
                );
            }
        }

        ImGui.popID();
    }

    private void intParameter(
            String label,
            int[] value,
            ImInt input,
            int min,
            int max
    ) {
        ImGui.pushID(label);

        ImGui.text(label);
        parameterTooltip(label);

        float available = ImGui.getContentRegionAvailX();

        ImGui.setNextItemWidth(
                Math.max(40.0f, available - INPUT_WIDTH - 8.0f)
        );

        ImGui.sliderInt(
                "##Slider",
                value,
                min,
                max,
                ""
        );

        ImGui.sameLine();

        input.set(value[0]);

        ImGui.setNextItemWidth(INPUT_WIDTH);

        if (ImGui.inputInt(
                "##Value",
                input,
                0,
                0,
                ImGuiInputTextFlags.AutoSelectAll
        )) {

            value[0] = Math.max(
                    min,
                    Math.min(input.get(), max)
            );
        }

        ImGui.popID();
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
            ImGui.pushStyleColor(ImGuiCol.Text, 0.48f, 0.55f, 0.65f, 1.0f);
            ImGui.textWrapped(settings.mode.getDescription());
            ImGui.popStyleColor();
            ImGui.spacing();

            if (settings.isLife()) {
                GameOfLife g = settings.life;

                intParameter(
                        "Generations / sec",
                        g.rate,
                        rateInput,
                        1,
                        60
                );

                if (ImGui.button(
                        "Step once",
                        ImGui.getContentRegionAvailX(),
                        30
                )) {
                    paused = true;
                    g.step();
                }

                ImGui.text("Generation " + g.generation());
                ImGui.text("Live cells " + g.population());

                ImGui.separator();
            } else if (settings.isSolar()) {
                ImGui.text("Bodies: " + settings.bodies);
                if (ImGui.button(
                        "Start with " + settings.fragments + "##density", ImGui.getContentRegionAvailX(), BUTTON_HEIGHT
                )) {
                    settings.fragments = switch (settings.fragments) {
                        case 1024 -> 4096;
                        case 4096 -> 8192;
                        case 8192 -> 16384;

                        default -> 1024;
                    };


                    settings.resetRequested = true;

                    paused = false;
                }

                ImGui.textDisabled("Click to cycle + restart");

                ImGui.spacing();

                if (ImGui.button(
                        "Speed " + settings.speed + "x##rate", ImGui.getContentRegionAvailX(), BUTTON_HEIGHT
                )) {
                    settings.speed = settings.speed == 2.0f
                            ? 0.5f
                            : settings.speed * 2;
                }

                ImGui.textDisabled("Paths fade in after 18s");

                ImGui.spacing();

                floatParameter(
                        "Gravity well strength",
                        settings.mouseForce,
                        forceInput,
                        0.0f,
                        5000.0f
                );

                ImGui.textDisabled("Local gravity field");

                ImGui.spacing();

                if (ImGui.button(
                        settings.guides
                                ? "Hide paths"
                                : "Show paths", ImGui.getContentRegionAvailX(), BUTTON_HEIGHT
                )) {
                    settings.guides = !settings.guides;
                }

                ImGui.spacing();
                ImGui.separator();
            } else {

                intParameter(
                        "Particle count",
                        settings.count,
                        countInput,
                        100,
                        ParticleSettings.MAX_PARTICLES
                );

                floatParameter(
                        "Particle size",
                        settings.size,
                        sizeInput,
                        1.0f,
                        12.0f
                );

                floatParameter(
                        "Gravity",
                        settings.gravity,
                        gravityInput,
                        -1000.0f,
                        1000.0f
                );

                floatParameter(
                        "Damping",
                        settings.damping,
                        dampingInput,
                        0.0f,
                        3.0f
                );

                floatParameter(
                        "Gravity well strength",
                        settings.mouseForce,
                        forceInput,
                        0.0f,
                        5000.0f
                );

                ImGui.spacing();
                ImGui.separator();
                ImGui.spacing();

                ImGui.textDisabled("APPEARANCE");
                ImGui.text("Particle colour");

                ImGui.setNextItemWidth(-1.0f);

                ImGui.colorEdit3(
                        "##ParticleColor",
                        settings.color
                );

                floatParameter(
                        "Brightness",
                        settings.brightness,
                        brightnessInput,
                        0.05f,
                        1.0f
                );

                ImGui.spacing();
                ImGui.separator();
                ImGui.spacing();

            }
            float width = ImGui.getContentRegionAvailX();

            if (ImGui.button(
                    paused ? "Resume" : "Pause",
                    width,
                    30
            )) {
                paused = !paused;
            }

            if (ImGui.button("Reset", width, BUTTON_HEIGHT)) {

                if (settings.isLife()) {
                    settings.life.rate[0] = 10;
                    settings.life.gun();

                    paused = true;
                } else {
                    settings.resetDefaults();
                    paused = false;
                }
            }
        }

        ImGui.spacing();
        if (ImGui.checkbox("Vsync", Window.get().isVsync())) {
            Window.get().setVsync(!Window.get().isVsync());
        }

        ImGui.end();
    }

    private void drawStatusBar(
            ParticleSettings settings,
            int windowWidth
    ) {
        ImGui.setNextWindowPos(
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

            ImGui.text(
                    switch (settings.mode) {
                        case LIFE ->
                                "Cells " + settings.life.population();

                        case SOLAR_SYSTEM ->
                                "Bodies " + settings.bodies;

                        case PARTICLE_SANDBOX ->
                                "Particles " + settings.count[0];
                    }
            );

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

        style.setWindowPadding(14.0f, 8.0f);
        style.setFramePadding(8.0f, 6.0f);
        style.setItemSpacing(8.0f, 7.0f);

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
