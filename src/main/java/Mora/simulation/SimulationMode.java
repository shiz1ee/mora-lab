package Mora.simulation;

public enum SimulationMode {

    PARTICLE_SANDBOX("Particle Sandbox"),
    SOLAR_SYSTEM("Solar System"),
    LIFE("Game of Life");

    private final String displayName;

    SimulationMode(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
