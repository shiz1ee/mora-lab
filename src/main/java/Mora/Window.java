package Mora;

import Mora.util.Time;
import org.lwjgl.*;
import org.lwjgl.glfw.*;
import org.lwjgl.opengl.*;
import org.lwjgl.system.*;
import Mora.ui.LabUI;

import java.nio.*;

import static org.lwjgl.glfw.Callbacks.*;
import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.opengl.GL11.*;
import static org.lwjgl.system.MemoryStack.*;
import static org.lwjgl.system.MemoryUtil.*;

public class Window {
    private int width, height;
    private String title;
    private boolean vsync = true;
    private int refreshRate = 60;
    private long glfwWindow;

    public float r, g, b, a;
    private static Window window = null;

    private Scene currentScene;
    private final LabUI ui = new LabUI();

    private Window() {
        this.width = 1280;
        this.height = 720;
        this.title = "MORA LAB";
        r = 0.035f;
        g = 0.045f;
        b = 0.065f;
        a = 1.0f;

    }

    public static Window get() {

        if (Window.window == null) {
            Window.window = new Window();
        }

        return Window.window;
    }
    //LWJGL getting started
    public void run() {
        System.out.println("Starting MORA LAB");
        System.out.println("LWJGL: " + Version.getVersion());

        try {
            init();
            loop();
        } finally {
            if (currentScene != null) {
                currentScene.dispose();
            }

            ui.close();

            if (glfwWindow != NULL) {
                glfwFreeCallbacks(glfwWindow);
                glfwDestroyWindow(glfwWindow);
            }

            glfwTerminate();

            GLFWErrorCallback callback =
                    glfwSetErrorCallback(null);

            if (callback != null) {
                callback.free();
            }

            System.out.println("MORA LAB Closed.");
        }


    }

    public void init() {
        //stup error callback
        GLFWErrorCallback.createPrint(System.err).set();

        //initialize JLFW
        if (!glfwInit()) {
            throw new IllegalStateException("Unable to initialize GLFW.");
        }
        // configure GLFW
        glfwDefaultWindowHints();
        glfwWindowHint(GLFW_VISIBLE, GLFW_FALSE);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_TRUE);
        glfwWindowHint(GLFW_MAXIMIZED, GLFW_FALSE);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MAJOR, 3);
        glfwWindowHint(GLFW_CONTEXT_VERSION_MINOR, 3);
        glfwWindowHint(GLFW_OPENGL_PROFILE, GLFW_OPENGL_CORE_PROFILE);

        //creating the window
        glfwWindow = glfwCreateWindow(this.width, this.height, this.title, NULL, NULL);
        if (glfwWindow == NULL) {
            throw new IllegalStateException("failed to create the GLFW window.");
        }

        glfwSetWindowSizeLimits(
                glfwWindow,
                760,
                480,
                GLFW_DONT_CARE,
                GLFW_DONT_CARE
        );


        glfwSetCursorPosCallback(glfwWindow, MouseListener::mousePosCallback);
        glfwSetMouseButtonCallback(glfwWindow, MouseListener::mouceButtonCallback);
        glfwSetScrollCallback(glfwWindow, MouseListener::mouseScrollCallback);
        glfwSetKeyCallback(glfwWindow, KeyListener::keyCallback);

        //make OpenGl context current
        glfwMakeContextCurrent(glfwWindow);
        //enable vsync
        glfwSwapInterval(1);

        GLFWVidMode mode = glfwGetVideoMode(glfwGetPrimaryMonitor());
        if (mode != null) {
            refreshRate = mode.refreshRate();
        }

        //make window visible
        glfwShowWindow(glfwWindow);


        // This line is critical for LWJGL's interoperation with GLFW's
        // OpenGL context, or any context that is managed externally.
        // LWJGL detects the context that is current in the current thread,
        // creates the GLCapabilities instance and makes the OpenGL
        // bindings available for use.
        GL.createCapabilities(); //IMPORTANT

        glfwSetFramebufferSizeCallback(
                glfwWindow,
                (window, width, height) -> {
                    glViewport(0, 0, width, height);
                }
        );

        glfwSetWindowSizeCallback(
                glfwWindow,
                (handle, newWidth, newHeight) -> {
                    this.width = newWidth;
                    this.height = newHeight;
                }
        );

        try (MemoryStack stack = stackPush()) {
            IntBuffer framebufferWidth = stack.mallocInt(1);
            IntBuffer framebufferHeight = stack.mallocInt(1);

            glfwGetFramebufferSize(
                    glfwWindow,
                    framebufferWidth,
                    framebufferHeight
            );

            glViewport(
                    0,
                    0,
                    framebufferWidth.get(0),
                    framebufferHeight.get(0)
            );

            IntBuffer windowWidth = stack.mallocInt(1);
            IntBuffer windowHeight = stack.mallocInt(1);

            glfwGetWindowSize(
                    glfwWindow,
                    windowWidth,
                    windowHeight
            );

            this.width = windowWidth.get(0);
            this.height = windowHeight.get(0);
        }

        System.out.println("OpenGl: " + glGetString(GL_VERSION));
        System.out.println("Renderer: " + glGetString(GL_RENDERER));

        ui.init(glfwWindow);

        currentScene = new ParticleScene();
        currentScene.init();
    }

    public void loop() {

        double previousTime = Time.getTime();

        while (!glfwWindowShouldClose(glfwWindow)) {

            glfwPollEvents();

            if (glfwGetWindowAttrib(
                    glfwWindow, GLFW_ICONIFIED
            ) == GLFW_TRUE) {
                glfwWaitEvents();
                previousTime = Time.getTime();
                continue;
            }

            double currentTime = Time.getTime();

            float dt = (float) Math.min(
                    currentTime - previousTime,
                    0.1
            );

            previousTime = currentTime;

            ui.beginFrame();

            currentScene.drawUI(ui);

            if (!ui.isPaused()) {
                currentScene.update(dt);
            }

            glClearColor(r, g, b, a);
            glClear(GL_COLOR_BUFFER_BIT);

            currentScene.render();

            ui.endFrame();

            glfwSwapBuffers(glfwWindow);

            MouseListener.endFrame();

            double targetFps = vsync ? refreshRate : 120;
            double remaining = 1.0 / targetFps - (Time.getTime() - currentTime);

            if (remaining > 0) {
                try {
                    Thread.sleep((long) (remaining * 1000));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }

    }

    public boolean isVsync() {
        return vsync;
    }

    public void setVsync(boolean enabled) {
        vsync = enabled;
        glfwSwapInterval(enabled ? 1 : 0);
    }

    public int getWidth() {
        return Math.max(width, 1);
    }

    public int getHeight() {
        return Math.max(height, 1);
    }
}
