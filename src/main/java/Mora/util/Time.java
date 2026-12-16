package Mora.util;

public final class Time {
    private static final long START_TIME = System.nanoTime();

    private Time() {
    }

    public static double getTime() {
        return (System.nanoTime() - START_TIME) * 1E-9;
    }
}
