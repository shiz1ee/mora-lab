package Mora.simulation;

public class ParticleSettings {
    public final int[] count = {10_000};

    public final float[] size = {3.0f};
    public final float[] gravity = {0.0f};
    public final float[] damping = {0.05f};
    public final float[] mouseForce = {2500.0f};
    public final float[] color = {
            0.55f, 0.75f, 1.0f
    };
    public final float[] brightness = {0.70f};
    public boolean orbitRequested;
    public SimulationMode mode =
            SimulationMode.PARTICLE_SANDBOX;
    public boolean guides = true;
    public int bodies;

    public int fragments = 4096;
    public float speed = 1.0f;
    public static final int MAX_PARTICLES = 100_000;

    public boolean resetRequested;

    public final GameOfLife life = new GameOfLife();

    public boolean isLife() {
        return mode == SimulationMode.LIFE;
    }

    public boolean isSolar() {
        return mode == SimulationMode.SOLAR_SYSTEM;
    }
    public boolean isSandbox() {
        return mode == SimulationMode.PARTICLE_SANDBOX;
    }

    public void switchMode(SimulationMode newMode) {
        if (mode == newMode) {
            return;
        }

        mode = newMode;

        orbitRequested = false;
        resetRequested = true;
    }

    public void resetDefaults() {
        count[0] = 10_000;

        size[0] = 3.0f;
        gravity[0] = 0.0f;
        damping[0] = 0.05f;
        mouseForce[0] = 2500.0f;

        color[0] = 0.55f;
        color[1] = 0.75f;
        color[2] = 1.0f;

        brightness[0] = 0.70f;

        fragments = 4096;
        speed = 1.0f;
        guides = true;

        orbitRequested = false;

        resetRequested = true;
    }
}
