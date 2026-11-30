package jselh.tooling;

import java.nio.file.*;
import java.util.*;
import engine.core.MarioGame;
import jselh.planning.*;
import jselh.validation.*;
import levelGenerators.jselh.LevelGenerator;

/** Repository-root CLI. Unknown options fail instead of silently changing an experiment. */
public final class Main {
    private static final String LEVELS = "levels/JSELH";
    public static void main(String[] args) {
        try { execute(args); }
        catch (Exception e) { System.err.println("ERROR: "+e.getMessage()); System.exit(1); }
    }
    private static void execute(String[] args) throws Exception {
        if (args.length == 0 || args[0].equals("help")) {
            System.out.println("JSELH commands (options are --name value):\n"+
                " generate --seed 42 --difficulty medium --width 150 --out level.txt [--raw true]\n"+
                " validate --level level.txt [--trace result.trace]\n"+
                " replay --level level.txt --trace result.trace\n"+
                " play --level level.txt [--agent human|astar]\n"+
                " evaluate --out experiments/rerun [--candidates 20 --trials 3]\n"+
                " corpus --levels "+LEVELS+" --evidence experiments/corpus [--count 8 --attempts 100]\n"+
                " verify --levels "+LEVELS+" --evidence experiments/corpus");
            return;
        }
        Map<String,String> options = new HashMap<>();
        for (int i = 1; i < args.length; i += 2) {
            if (!args[i].startsWith("--") || i+1 >= args.length || options.put(args[i].substring(2), args[i+1]) != null)
                throw new IllegalArgumentException("Expected unique --option value pairs");
        }
        String allowed = switch (args[0]) {
            case "generate" -> "seed difficulty width out raw";
            case "validate" -> "level trace";
            case "replay" -> "level trace";
            case "play" -> "level agent";
            case "evaluate" -> "out candidates trials";
            case "corpus" -> "levels evidence count attempts";
            case "verify" -> "levels evidence";
            default -> throw new IllegalArgumentException("Unknown command: "+args[0]);
        };
        for (String key : options.keySet()) if (!List.of(allowed.split(" ")).contains(key)) throw new IllegalArgumentException("Unknown option --"+key);
        switch (args[0]) {
            case "generate" -> {
                Config config = new Config(Long.parseLong(options.getOrDefault("seed", "0")),
                    Config.Difficulty.parse(options.getOrDefault("difficulty", "medium")), integer(options, "width", 150));
                Path out = Path.of(required(options,"out"));
                boolean raw = bool(options.getOrDefault("raw", "false"));
                String map = new LevelGenerator().generate(config);
                new StructureValidator().require(map);
                if (!raw) {
                    Playtester.Run run = new Playtester().test(map);
                    System.out.println("Validation: "+run.status()+" completion="+run.completion());
                    if (!run.won()) throw new IllegalStateException("Not exporting failed candidate; try another explicit seed");
                    new Playtester().replay(map, run.trace());
                    safeWrite(out, map);
                    run.trace().write(Path.of(out+".trace"));
                } else { safeWrite(out, map); System.out.println("RAW candidate: engine playability has not been checked"); }
                System.out.println("Wrote "+out+" sha256="+Trace.hash(map));
            }
            case "validate" -> {
                String map = Files.readString(Path.of(required(options,"level")));
                Playtester.Run run = new Playtester().test(map);
                System.out.println(run.status()+" completion="+run.completion()+" frames="+run.frames());
                if (!run.won()) throw new IllegalStateException("Agent did not win");
                new Playtester().replay(map, run.trace());
                if (options.containsKey("trace")) run.trace().write(Path.of(options.get("trace")));
            }
            case "replay" -> {
                String map = Files.readString(Path.of(required(options,"level")));
                new Playtester().replay(map, Trace.read(Path.of(required(options,"trace")), map));
                System.out.println("Replay WIN");
            }
            case "play" -> {
                Path levelPath = Path.of(required(options,"level"));
                if (!levelPath.isAbsolute()) levelPath = Path.of(System.getProperty("jselh.root", ".")).resolve(levelPath);
                String map = Files.readString(levelPath);
                new StructureValidator().require(map);
                String agent = options.getOrDefault("agent", "human");
                if (agent.equals("human")) new MarioGame().playGame(map, 200, 0);
                else if (agent.equals("astar")) new MarioGame().runGame(new agents.robinBaumgarten.Agent(), map, 200, 0, true);
                else throw new IllegalArgumentException("Agent must be human or astar");
            }
            case "evaluate" -> new Experiments().evaluate(Path.of(required(options,"out")), integer(options,"candidates",20), integer(options,"trials",3));
            case "corpus" -> new Experiments().corpus(Path.of(options.getOrDefault("levels",LEVELS)),
                Path.of(options.getOrDefault("evidence","experiments/corpus")), integer(options,"count",8), integer(options,"attempts",100));
            case "verify" -> System.out.println("Verified corpus size: "+new Experiments().verify(Path.of(options.getOrDefault("levels",LEVELS)), Path.of(options.getOrDefault("evidence","experiments/corpus"))));
        }
    }
    private static void safeWrite(Path path, String text) throws Exception {
        if (Files.exists(path) || Files.exists(Path.of(path+".trace"))) throw new IllegalArgumentException("Output already exists: "+path);
        if (path.toAbsolutePath().getParent() != null) Files.createDirectories(path.toAbsolutePath().getParent());
        Files.writeString(path, text);
    }
    private static String required(Map<String,String> options, String key) {
        if (!options.containsKey(key)) throw new IllegalArgumentException("Missing --"+key);
        return options.get(key);
    }
    private static int integer(Map<String,String> options, String key, int fallback) { return Integer.parseInt(options.getOrDefault(key,Integer.toString(fallback))); }
    private static boolean bool(String text) {
        if (!text.equals("true") && !text.equals("false")) throw new IllegalArgumentException("Boolean must be true or false");
        return Boolean.parseBoolean(text);
    }
}
