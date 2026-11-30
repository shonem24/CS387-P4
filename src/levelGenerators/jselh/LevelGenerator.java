package levelGenerators.jselh;

import engine.core.*;
import jselh.planning.*;
import jselh.terrain.*;
import jselh.content.*;

/** Framework adapter. Engine validation is provided separately by the CLI. */
public final class LevelGenerator implements MarioLevelGenerator {
    private final long seed;
    private final Config.Difficulty difficulty;
    public LevelGenerator() { this(0, Config.Difficulty.MEDIUM); }
    public LevelGenerator(long seed, Config.Difficulty difficulty) { this.seed = seed; this.difficulty = difficulty; }
    public String generate(Config config) {
        var segments = new Planner().plan(config);
        TileMap map = new TerrainBuilder().build(config, segments);
        new ContentPlacer().populate(map, config, segments);
        return map.text();
    }
    @Override public String getGeneratedLevel(MarioLevelModel model, MarioTimer timer) {
        if (model.getHeight() != 16) throw new IllegalArgumentException("JSELH requires 16 rows");
        if (timer.getRemainingTime() <= 0) throw new IllegalArgumentException("Generation timer expired");
        return generate(new Config(seed, difficulty, model.getWidth()));
    }
    @Override public String getGeneratorName() { return "JSELH seeded constructive generator"; }
}
