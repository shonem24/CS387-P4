package jselh.validation;

import java.util.*;

/** Conservative checks for our generated tile vocabulary, not a physics solvability proof. */
public final class StructureValidator {
    public List<String> check(String level) {
        List<String> errors = new ArrayList<>();
        String[] rows = level.split("\n", -1);
        if (rows.length == 17 && rows[16].isEmpty()) rows = Arrays.copyOf(rows, 16);
        if (rows.length != 16) return List.of("Expected exactly 16 rows");
        int width = rows[0].length();
        if (width < 80 || width > 500) errors.add("Width must be 80..500");
        for (String row : rows) if (row.length() != width) return List.of("Ragged map");
        int starts = 0, exits = 0;
        for (int y = 0; y < 16; y++) for (int x = 0; x < width; x++) {
            char c = rows[y].charAt(x);
            if ("-X#MFS!@og".indexOf(c) < 0) errors.add("Unsupported tile at " + x + "," + y);
            if (c == 'M') { starts++; if (x != 2 || y != 13) errors.add("Unsafe start"); }
            if (c == 'F') { exits++; if (x != width-3 || y != 13) errors.add("Unsafe exit"); }
            if (c == '#' && y < 11) errors.add("Obstacle exceeds three tiles");
            if (c == 'S' || c == '!' || c == '@') {
                if (y != 10) errors.add("Blocks must preserve overhead clearance");
                for (int i = Math.max(0,x-3); i <= Math.min(width-1,x+3); i++)
                    if (rows[14].charAt(i) != 'X') errors.add("Block near gap");
            }
            if (c == 'g') {
                if (y != 13 || rows[14].charAt(x) != 'X') errors.add("Unsupported enemy");
                for (int i = Math.max(0,x-4); i <= Math.min(width-1,x+4); i++)
                    if (rows[14].charAt(i) != 'X') errors.add("Enemy near gap");
            }
            if ((x < 12 || x >= width-12) && c != '-' && c != 'X' && c != 'M' && c != 'F') errors.add("Unsafe boundary area");
            if (y >= 14 && c != 'X' && c != '-') errors.add("Invalid foundation tile");
        }
        if (starts != 1 || exits != 1) errors.add("Need one start and one exit");
        int gap = 0;
        for (int x = 0; x < width; x++) {
            if (rows[14].charAt(x) != rows[15].charAt(x)) errors.add("Broken foundation");
            if (rows[14].charAt(x) == '-') {
                gap++;
                if (x < 12 || x >= width-12) errors.add("Gap in boundary area");
            } else {
                if (gap > 3) errors.add("Gap wider than three tiles");
                if (gap > 0) {
                    int start = x-gap;
                    for (int i = Math.max(0,start-3); i < Math.min(width,x+3); i++) {
                        for (int y = 7; y <= 13; y++) {
                            char c = rows[y].charAt(i);
                            if ("X#S!@g".indexOf(c) >= 0) errors.add("Blocked gap approach/landing");
                        }
                    }
                }
                gap = 0;
            }
        }
        if (gap > 0) errors.add("Open exit foundation");
        return List.copyOf(new LinkedHashSet<>(errors));
    }
    public void require(String level) {
        List<String> errors = check(level);
        if (!errors.isEmpty()) throw new IllegalArgumentException(String.join("; ", errors));
    }
}
