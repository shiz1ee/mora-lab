package Mora.simulation;

public enum SimulationMode {

    PARTICLE_SANDBOX("Particle Sandbox",
            "Play with gravity, damping and a cursor gravity well."),
    SOLAR_SYSTEM("Solar System",
            "Watch fragments collide and form planets."),
    LIFE("Game of Life",
            "Conway's cellular automaton. Draw cells and watch them evolve.");

    private final String displayName;
    private final String description;

    SimulationMode(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return  description;
    }
}
