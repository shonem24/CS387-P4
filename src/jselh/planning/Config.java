package jselh.planning;

/** Immutable inputs. Map content never depends on the validation agent's clock. */
public record Config(long seed, Difficulty difficulty, int width) {
    public static final String VERSION = "JSELH-1";
    public static final int HEIGHT = 16;
    public Config {
        if (difficulty == null) throw new IllegalArgumentException("Difficulty is required");
        if (width < 80 || width > 500) throw new IllegalArgumentException("Width must be 80..500");
    }
    public enum Difficulty { EASY, MEDIUM, HARD;
        public static Difficulty parse(String value) { return valueOf(value.toUpperCase(java.util.Locale.ROOT)); }
        public String label() { return name().toLowerCase(java.util.Locale.ROOT); }
        public int maxGap() { return ordinal() + 1; }
        public int maxObstacle() { return ordinal() + 1; }
        public int recovery() { return 7 - ordinal(); }
    }
}
