package jselh.terrain;

import java.util.*;

/** Tile coordinates use x rightwards and y downwards. Reserved columns protect traversal. */
public final class TileMap {
    public static final int HEIGHT = 16, FLOOR = 14;
    private final char[][] rows;
    private final boolean[] reserved;
    public TileMap(int width) {
        rows = new char[HEIGHT][width]; reserved = new boolean[width];
        for (char[] row : rows) Arrays.fill(row, '-');
    }
    public int width() { return reserved.length; }
    public char get(int x, int y) { check(x, y); return rows[y][x]; }
    public void set(int x, int y, char tile) { check(x, y); rows[y][x] = tile; }
    private void check(int x, int y) {
        if (x < 0 || x >= width() || y < 0 || y >= HEIGHT) throw new IllegalArgumentException("Tile outside map: " + x + "," + y);
    }
    public void reserve(int start, int end) {
        for (int x = Math.max(0, start); x < Math.min(width(), end); x++) reserved[x] = true;
    }
    public boolean reserved(int x) { return x < 0 || x >= width() || reserved[x]; }
    public boolean flat(int x) {
        return x >= 0 && x < width() && get(x, FLOOR) == 'X' && get(x, FLOOR-1) == '-';
    }
    public String text() {
        StringBuilder out = new StringBuilder();
        for (char[] row : rows) out.append(row).append('\n');
        return out.toString();
    }
}
