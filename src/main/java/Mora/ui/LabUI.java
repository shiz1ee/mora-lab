package Mora.ui;

import imgui.ImGui;
import imgui.gl3.ImGuiImplGl3;
import imgui.glfw.ImGuiImplGlfw;

public class LabUI implements AutoCloseable {

    private final ImGuiImplGlfw glfw = new ImGuiImplGlfw();
    private final ImGuiImplGl3 gl3 = new ImGuiImplGl3();

    private boolean contextCreated;
    private boolean glfwInitialized;
    private boolean glInitialized ;

    private boolean paused;

    private final float[] pointSize = {3.0f};

    public void init(long windowHandle) {
        ImGui.createContext();
        contextCreated = true;

        ImGui.getIO().setIniFilename(null);

        ImGui.styleColorsDark();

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

    public void drawTestPanel(int particleCount) {
        if (ImGui.begin("MORA LAB")) {

            ImGui.text("Particle Sandbox");
            ImGui.separator();
            ImGui.text("Particles: " + particleCount);

            ImGui.text(
                    "FPS: " + Math.round(
                            ImGui.getIO().getFramerate()
                    )
            );

            ImGui.spacing();

            ImGui.sliderFloat(
                    "Particle size",
                    pointSize,
                    1.0f,
                    12.0f
            );

            ImGui.spacing();

            if (ImGui.button(paused ? "Resume" : "Pause")) {
                paused = !paused;
            }
        }

        ImGui.end();
    }

    public boolean isPaused() {
        return paused;
    }

    public float getPointSize() {
        return pointSize[0];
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

}
