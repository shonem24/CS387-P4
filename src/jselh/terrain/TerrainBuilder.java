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
                default -> { }
            }
        }
        map.set(2, 13, 'M'); map.set(map.width()-3, 13, 'F');
        return map;
    }



}
