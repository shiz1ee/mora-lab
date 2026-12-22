package Mora.simulation;

import Mora.renderer.Renderer2D;
import Mora.ui.WorkspaceLayout;

import javax.swing.*;
import java.util.Arrays;

public class GameOfLife {

    private static final int W = 120;
    private static final int H = 96;

    private int[][] cells = new int[H + 2][W + 2];
    private int[][] next = new int[H + 2][W + 2];

    public final int[] rate = {10};

    private double pending;
    private long generation;
    private int population;

    private int lastX;
    private int lastY;
    private int brush;

    private float size;
    private float ox;
    private float oy;

    public int population() {
        return population;
    }

    private void set(int x, int y, int value) {
        population += value - cells[y][x];

        cells[y][x] = value;
    }

    public void clear() {
        for (int[] row : cells) {
            Arrays.fill(row, 0);
        }

        generation = 0;
        population = 0;
        pending = 0;
    }

    public void randomize() {
        clear();

        for (int y = 1; y <= H; y++) {
            for (int x = 1; x <= W; x++) {
                if (Math.random() < 0.25) {
                    set(x, y, 1);
                }
            }
        }
    }

    public void step() {
        population = 0;

        for (int y = 1; y <= H; y++) {
            for (int x = 1; x <= W; x++) {

                int n = 0;

                for (int j = y - 1; j <= y + 1; j++) {
                    n += cells[j][x - 1]
                            + cells[j][x]
                            + cells[j][x + 1];
                }

                n -= cells[y][x];

                boolean alive = cells[y][x] == 1;

                next[y][x] =
                        n == 3 || (alive && n == 2)
                                ? 1
                                : 0;

                population += next[y][x];
            }
        }

        int[][] old = cells;
        cells = next;
        next = old;

        generation++;
    }

    public void update(float dt) {
        pending += dt * Math.clamp(
                rate[0],
                1,
                60
        );

        while (pending >= 1) {
            step();

            pending --;
        }
    }

    public void load(String... rows) {
        clear();

        int x0 = 1 + (W - rows[0].length()) / 2;
        int y0 = 1 + (H - rows.length) / 2;

        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < rows[y].length(); x++) {

                if (rows[y].charAt(x) == '#') {
                    set(x0 + x, y0 + y, 1);
                }
            }
        }
    }

    public void pulsar() {
        String a = "..###...###..";
        String b = "#....#.#....#";

        load(
                a,
                "",
                b,
                b,
                b,
                a,
                "",
                a,
                b,
                b,
                b,
                "",
                a
        );
    }

    public void gun() {
        load(
                "........................#...........",
                "......................#.#",
                "............##......##............##",
                "...........#...#....##............##",
                "##........#.....#...##",
                "##........#...#.##....#.#",
                "..........#.....#.......#",
                "...........#...#",
                "............##"
        );
    }

    public GameOfLife() {
        gun();
    }

    public void paint(
            WorkspaceLayout layout,
            float mx,
            float my,
            boolean left,
            boolean right
    ) {
        float w = layout.getViewportWidth();
        float h = layout.getViewportHeight();

        size = Math.min(w / W, h / H);

        ox = (w - W * size) / 2;
        oy = (h - H * size) / 2;

        int x = 1 + (int) Math.floor((mx - ox) / size);
        int y = 1 + (int) Math.floor((my - oy) / size);

        int tool = right ? -1 : left ? 1 : 0;

        if (tool == 0
            || x  < 1
            || x > W
            || y < 1
            || y > H) {
            brush = 0;
            return;
        }

        if (brush != tool) {
            lastX = x;
            lastY = y;
            brush = tool;
        }

        int dx = x - lastX;
        int dy = y - lastY;

        int steps = Math.max(
                1,
                Math.max(Math.abs(dx), Math.abs(dy))
        );

        for (int i = 1; i <= steps; i++) {
            float t = (float) i / steps;

            set(
                    lastX + Math.round(dx * t),
                    lastY + Math.round(dy * t),
                    tool == 1 ? 1 : 0
            );
        }

        lastX = x;
        lastY = y;
    }

    public void draw(
            Renderer2D renderer,
            WorkspaceLayout layout,
            int width,
            int height
    ) {
        float left = layout.getLeftWidth() + ox;

        float side = size >= 4
                ? size - 1
                : size;

        renderer.beginTriangles(width, height);

        for (int y = 1; y <= H; y++) {
            for (int x = 1; x <= W; x++) {

                boolean on = cells[y][x] == 1;

                renderer.drawRect(
                        left + (x - 1) * size,
                        oy + (y - 1) * size,

                        side,
                        side,

                        on ? 0.34f : 0.09f,
                        on ? 0.84f : 0.11f,
                        on ? 0.72f : 0.15f,

                        1.0f
                );
            }
        }

        renderer.end();
    }

    public long generation() {
        return generation;
    }

}

