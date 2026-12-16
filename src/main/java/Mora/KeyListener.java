package Mora;

import static org.lwjgl.glfw.GLFW.*;

public class KeyListener {
    private static KeyListener instance;

    private final boolean[] keyPressed =
            new boolean[GLFW_KEY_LAST + 1];

    private KeyListener() {
    }

    public static KeyListener get() {
        if (instance == null) {
            instance = new KeyListener();
        }

        return instance;
    }

    public static void keyCallback(
            long window, int key, int scancode,
            int action, int mods
    ) {
        if (key < 0 || key >= get().keyPressed.length) {
            return;
        }

        if (action == GLFW_PRESS) {
            get().keyPressed[key] = true;
        } else if (action == GLFW_RELEASE) {
            get().keyPressed[key] = false;
        }
    }

    public static boolean isKeyPressed(int keycode) {
        return keycode >= 0
                && keycode < get().keyPressed.length
                && get().keyPressed[keycode];
    }
}