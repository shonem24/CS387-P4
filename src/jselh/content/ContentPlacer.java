package jselh.content;

import java.util.*;
import jselh.planning.*;
import jselh.planning.Planner.*;
import jselh.terrain.*;

// Anything you can bump into only lives in its own stretch of the level,
// and never lands on tiles with geometry already claimed.

public final class ContentPlacer {
    public void populate(TileMap map, Config config, List<Segment> segments) {
        for (Segment segment : segments) {
            Random random = new Random(segment.detailSeed());
            switch (segment.kind()) {
                case ENEMY -> enemies(map, segment, config.difficulty(), random);
                case COINS -> coins(map, segment.x()+3, 5, 11);
                case BLOCKS -> blocks(map, segment, random);
                case GAP -> coins(map, segment.x()+4, segment.size(), 10);
                case OBSTACLE, STAIRS -> coins(map, segment.x()+5, 2, 9);
            }
        }
    }

    // Puts a few goombas on flat ground, and put also some coins near them as a reward for the risk
    private void enemies(TileMap map, Segment s, Config.Difficulty difficulty, Random random) {
        int count = difficulty == Config.Difficulty.HARD ? 2 : 1;
        int start = s.x()+4+random.nextInt(2);
        for (int i = 0; i < count; i++) {
            int x = start+i*4;
            if (canPlace(map, x, 13) && map.flat(x)) map.set(x, 13, 'g');
        }
        coins(map, s.x()+5, 3, 10);
    }
    private void coins(TileMap map, int x, int count, int y) {
        for (int i = 0; i < count; i++) if (map.get(x+i, y) == '-') map.set(x+i, y, 'o');
    }
    //Puts a short block row in the segment, with a random power-up in the middle and coins above
    private void blocks(TileMap map, Segment segment, Random random) {
        int start = segment.x()+4;
        for (int i = 0; i < 3; i++) {
            int x = start+i;
            if (canPlace(map, x, 10)) map.set(x, 10, i == 1 ? (random.nextBoolean() ? '@' : '!') : 'S');
        }
        coins(map, start, 3, 8);
    }
    //checks if the spot is empty, non reserved, and has solid floor nearby
    private boolean canPlace(TileMap map, int x, int y) {
        if (map.reserved(x) || map.get(x, y) != '-') return false;
        for (int i = x-3; i <= x+3; i++) {
            if (i < 0 || i >= map.width() || map.get(i, TileMap.FLOOR) != 'X') return false;
        }
        return true;
    }
}
