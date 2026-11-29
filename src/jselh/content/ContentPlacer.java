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
				case COINS -> coins(map, segment.x()+3, 5, 11);
				case BLOCKS -> blocks(map, segment, random);
				default -> { }
			}
		}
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
