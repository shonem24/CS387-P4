package jselh.terrain;

import java.util.List;
import jselh.planning.*;
import jselh.planning.Planner.*;

/** Solid geometry is built before rewards/enemies. Challenge interiors have safe shoulders. */
public final class TerrainBuilder {
    public TileMap build(Config config, List<Segment> segments) {
        TileMap map = new TileMap(config.width());
        for (int x = 0; x < map.width(); x++)
            for (int y = TileMap.FLOOR; y < TileMap.HEIGHT; y++) map.set(x, y, 'X');
        map.reserve(0, 12); map.reserve(map.width()-12, map.width());
        for (Segment s : segments) {
            switch (s.kind()) {
                case GAP -> gap(map, s.x()+4, s.size());
                case OBSTACLE -> obstacle(map, s.x()+5, s.size());
                case STAIRS -> stairs(map, s.x()+4, s.size());
                default -> { }
            }
        }
        map.set(2, 13, 'M'); map.set(map.width()-3, 13, 'F');
        return map;
    }
    private void gap(TileMap map, int x, int width) {
        for (int i = x; i < x+width; i++)
            for (int y = TileMap.FLOOR; y < TileMap.HEIGHT; y++) map.set(i, y, '-');
        map.reserve(x-4, x+width+4);
    }
    private void obstacle(TileMap map, int x, int height) {
        for (int i = x; i < x+2; i++)
            for (int y = TileMap.FLOOR-height; y < TileMap.FLOOR; y++) map.set(i, y, '#');
        map.reserve(x-3, x+5);
    }
    private void stairs(TileMap map, int x, int peak) {
        for (int i = 0; i < peak*2; i++) {
            int height = Math.min(i+1, peak*2-i);
            for (int y = TileMap.FLOOR-height; y < TileMap.FLOOR; y++) map.set(x+i, y, '#');
        }
        map.reserve(x-3, x+peak*2+3);
    }
}
