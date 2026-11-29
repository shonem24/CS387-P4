package jselh.content;

import java.util.*;
import jselh.planning.*;
import jselh.planning.Planner.*;
import jselh.terrain.*;

/** Anything you can bump into only lives in its own stretch of the level,
 *  and never lands on tiles with geometry already claimed. */
public final class ContentPlacer {
	public void populate(TileMap map, Config config, List<Segment> segments) {
		for (Segment segment : segments) {
			Random random = new Random(segment.detailSeed());
			switch (segment.kind()) {
				case COINS -> coins(map, segment.x()+3, 5, 11);
				default -> { }
			}
		}
	}

	private void coins(TileMap map, int x, int count, int y) {
		for (int i = 0; i < count; i++) if (map.get(x+i, y) == '-') map.set(x+i, y, 'o');
	}
}
