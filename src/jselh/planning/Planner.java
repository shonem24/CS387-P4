package jselh.planning;

import java.util.*;

/** An ordered grammar: START (CHALLENGE RECOVERY)* FINISH. */
public final class Planner {
    public enum Kind { GAP, OBSTACLE, STAIRS, COINS, ENEMY, BLOCKS }
    public record Segment(int x, int width, Kind kind, int size, long detailSeed) {}
    public List<Segment> plan(Config config) {
        Random random = new Random(config.seed());
        List<Segment> segments = new ArrayList<>();
        Kind previous = null;
        for (int x = 12; x + 12 <= config.width() - 12;) {
            Kind kind;
            do { kind = choose(random, config.difficulty()); } while (kind == previous);
            int limit = kind == Kind.GAP ? config.difficulty().maxGap() : config.difficulty().maxObstacle();
            segments.add(new Segment(x, 12, kind, 1 + random.nextInt(limit), random.nextLong()));
            x += 12 + config.difficulty().recovery() + random.nextInt(3);
            previous = kind;
        }
        return List.copyOf(segments);
    }
    private Kind choose(Random r, Config.Difficulty d) {
        // Easier profiles repeat reward patterns more often; harder ones favor traversal.
        Kind[] pool = switch (d) {
            case EASY -> new Kind[]{Kind.GAP, Kind.OBSTACLE, Kind.STAIRS, Kind.COINS, Kind.COINS, Kind.ENEMY, Kind.BLOCKS, Kind.BLOCKS};
            case MEDIUM -> Kind.values();
            case HARD -> new Kind[]{Kind.GAP, Kind.GAP, Kind.OBSTACLE, Kind.STAIRS, Kind.STAIRS, Kind.COINS, Kind.ENEMY, Kind.ENEMY, Kind.BLOCKS};
        };
        return pool[r.nextInt(pool.length)];
    }
}
