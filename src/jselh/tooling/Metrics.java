package jselh.tooling;

/** Level metrics, independent of A* behavior. Densities are per column. */
public record Metrics(int gaps, int gapTiles, int enemies, int coins, int blocks, double hazardDensity) {
    public static Metrics of(String level) {
        String[] rows = level.split("\n");
        int gaps = 0, tiles = 0, enemies = 0, coins = 0, blocks = 0;
        boolean inGap = false;
        for (int x = 0; x < rows[0].length(); x++) {
            boolean gap = rows[14].charAt(x) == '-';
            if (gap && !inGap) gaps++;
            if (gap) tiles++;
            inGap = gap;
        }
        for (char c : level.toCharArray()) {
            if (c == 'g') enemies++;
            if (c == 'o') coins++;
            if ("S!@#".indexOf(c) >= 0) blocks++;
        }
        return new Metrics(gaps, tiles, enemies, coins, blocks, (tiles+enemies)/(double)rows[0].length());
    }
    public static double distance(String a, String b) {
        if (a.length() != b.length()) throw new IllegalArgumentException("Different map sizes");
        int different = 0, tiles = 0;
        for (int i = 0; i < a.length(); i++) if (a.charAt(i) != '\n') {
            tiles++; if (a.charAt(i) != b.charAt(i)) different++;
        }
        return different / (double)tiles;
    }
}
