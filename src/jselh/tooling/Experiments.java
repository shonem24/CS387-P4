package jselh.tooling;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import jselh.planning.*;
import jselh.validation.*;
import levelGenerators.jselh.LevelGenerator;

/** Fixed experiments are separate from the acceptance-filtered submission corpus. */
public final class Experiments {
    public static final String HEADER = "difficulty,seed,trial,structural,status,completion,jumps,frames,millis,gaps,gap_tiles,enemies,coins,blocks,hazard_density,sha256";
    public void evaluate(Path out, int candidates, int trials) throws IOException {
        if (candidates < 1 || candidates > 1000 || trials < 1 || trials > 10) throw new IllegalArgumentException("Invalid experiment size");
        if (Files.exists(out.resolve("trials.csv"))) throw new IllegalArgumentException("Trial data exists; use a fresh output directory");
        Files.createDirectories(out.resolve("maps"));
        try (PrintWriter csv = new PrintWriter(Files.newBufferedWriter(out.resolve("trials.csv")))) {
            csv.println(HEADER);
            for (Config.Difficulty difficulty : Config.Difficulty.values()) for (int seed = 0; seed < candidates; seed++) {
                Config config = new Config(seed, difficulty, 150);
                String map = new LevelGenerator().generate(config);
                Files.writeString(out.resolve("maps/"+difficulty.label()+"-"+seed+".txt"), map);
                boolean valid = new StructureValidator().check(map).isEmpty();
                Metrics m = Metrics.of(map);
                for (int trial = 1; trial <= trials; trial++) {
                    Playtester.Run run = valid ? new Playtester().test(map) : null;
                    csv.printf(Locale.ROOT, "%s,%d,%d,%s,%s,%.8f,%d,%d,%d,%d,%d,%d,%d,%d,%.8f,%s%n",
                        difficulty.label(), seed, trial, valid, run == null ? "INVALID" : run.status(),
                        run == null ? 0 : run.completion(), run == null ? 0 : run.jumps(), run == null ? 0 : run.frames(),
                        run == null ? 0 : run.millis(), m.gaps(), m.gapTiles(), m.enemies(), m.coins(), m.blocks(), m.hazardDensity(), Trace.hash(map));
                    csv.flush();
                    System.out.println(difficulty.label()+" seed="+seed+" trial="+trial+" "+(run == null ? "INVALID" : run.status()));
                }
            }
        }
        Files.writeString(out.resolve("environment.txt"), "generator="+Config.VERSION+"\njava="+System.getProperty("java.version")+
            "\nos="+System.getProperty("os.name")+" "+System.getProperty("os.arch")+
            "\nagent=agents.robinBaumgarten.Agent\nagent_budget_ms=40\ngame_seconds=200\nmario_state=0\nvisuals=false\nseeds=0.."+(candidates-1)+"\ntrials="+trials+"\n");
    }
    public void corpus(Path levels, Path evidence, int perDifficulty, int maxAttempts) throws IOException {
        if (perDifficulty < 1 || maxAttempts < perDifficulty || maxAttempts > 1000) throw new IllegalArgumentException("Invalid corpus bounds");
        Files.createDirectories(levels); Files.createDirectories(evidence.resolve("traces"));
        if (Files.exists(evidence.resolve("manifest.csv"))) throw new IllegalArgumentException("Corpus manifest exists; use a new evidence directory");
        try (PrintWriter manifest = new PrintWriter(Files.newBufferedWriter(evidence.resolve("manifest.csv")));
             PrintWriter attempts = new PrintWriter(Files.newBufferedWriter(evidence.resolve("attempts.csv")))) {
            manifest.println("file,difficulty,seed,width,version,sha256,trace");
            attempts.println("difficulty,seed,status,completion,millis");
            Set<String> hashes = new HashSet<>();
            for (Config.Difficulty difficulty : Config.Difficulty.values()) {
                int accepted = 0;
                for (int attempt = 0; attempt < maxAttempts && accepted < perDifficulty; attempt++) {
                    long seed = 10000L+difficulty.ordinal()*1000L+attempt;
                    String map = new LevelGenerator().generate(new Config(seed, difficulty, 150));
                    new StructureValidator().require(map);
                    Playtester.Run run = new Playtester().test(map);
                    attempts.printf(Locale.ROOT,"%s,%d,%s,%.8f,%d%n", difficulty.label(), seed, run.status(), run.completion(), run.millis());
                    attempts.flush();
                    System.out.println("corpus "+difficulty.label()+" seed="+seed+" "+run.status());
                    if (!run.won() || !hashes.add(Trace.hash(map))) continue;
                    new Playtester().replay(map, run.trace());
                    String name = difficulty.label()+"-"+String.format(Locale.ROOT,"%02d", ++accepted);
                    Path levelFile = levels.resolve(name+".txt");
                    if (Files.exists(levelFile)) throw new IllegalArgumentException("Refusing to overwrite "+levelFile);
                    Files.writeString(levelFile, map);
                    run.trace().write(evidence.resolve("traces/"+name+".trace"));
                    manifest.printf("%s.txt,%s,%d,150,%s,%s,traces/%s.trace%n", name, difficulty.label(), seed, Config.VERSION, Trace.hash(map), name);
                    manifest.flush();
                }
                if (accepted < perDifficulty) throw new IllegalStateException("Corpus incomplete for "+difficulty+": "+accepted+" accepted");
            }
        }
    }
    public int verify(Path levels, Path evidence) throws IOException {
        List<String> lines = Files.readAllLines(evidence.resolve("manifest.csv"));
        if (lines.size() < 2 || !lines.get(0).equals("file,difficulty,seed,width,version,sha256,trace"))
            throw new IllegalArgumentException("Missing or unsupported corpus manifest");
        Set<String> hashes = new HashSet<>();
        int count = 0;
        for (String line : lines.subList(1, lines.size())) {
            String[] cells = line.split(",", -1);
            if (cells.length != 7 || !cells[4].equals(Config.VERSION)) throw new IllegalArgumentException("Bad manifest row or version");
            String map = Files.readString(levels.resolve(cells[0]));
            String generated = new LevelGenerator().generate(new Config(Long.parseLong(cells[2]), Config.Difficulty.parse(cells[1]), Integer.parseInt(cells[3])));
            if (!map.equals(generated) || !Trace.hash(map).equals(cells[5]) || !hashes.add(cells[5]))
                throw new IllegalStateException("Regeneration, hash, or uniqueness failed: "+cells[0]);
            new Playtester().replay(map, Trace.read(evidence.resolve(cells[6]), map));
            System.out.println("Verified "+cells[0]); count++;
        }
        return count;
    }
}
