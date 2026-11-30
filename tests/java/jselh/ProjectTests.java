package jselh;

import java.nio.file.*;
import java.util.*;
import engine.core.*;
import jselh.planning.*;
import jselh.planning.Planner.*;
import jselh.terrain.*;
import jselh.content.*;
import jselh.validation.*;
import jselh.tooling.*;
import levelGenerators.jselh.LevelGenerator;

/** Behavioral regression tests, no external test runner required. */
public final class ProjectTests {
    private static int checks;
    private static void check(boolean condition, String name) {
        checks++; if (!condition) throw new AssertionError(name);
    }
    private static void rejects(Runnable body, String name) {
        boolean rejected = false;
        try { body.run(); } catch (IllegalArgumentException e) { rejected = true; }
        check(rejected, name);
    }
    public static void main(String[] args) throws Exception {
        planning(); terrain(); content(); validation(); tooling();
        if (args.length > 0 && args[0].equals("--engine")) engine();
        System.out.println("PASS: "+checks+" checks");
    }
    private static void planning() {
        rejects(() -> new Config(0, Config.Difficulty.EASY, 50), "Reject narrow map");
        LevelGenerator generator = new LevelGenerator();
        Set<String> hashes = new HashSet<>();
        for (Config.Difficulty difficulty : Config.Difficulty.values()) for (int seed = 0; seed < 100; seed++) {
            Config config = new Config(seed,difficulty,150);
            var segments = new Planner().plan(config);
            check(segments.equals(new Planner().plan(config)), "Seeded segment determinism");
            for (int i = 1; i < segments.size(); i++) {
                check(segments.get(i).kind() != segments.get(i-1).kind(), "No consecutive pattern repetition");
                check(segments.get(i).x() - (segments.get(i-1).x()+12) >= difficulty.recovery(), "Recovery spacing");
            }
            String level = generator.generate(config);
            check(level.equals(generator.generate(config)), "Seeded tile determinism");
            check(new StructureValidator().check(level).isEmpty(), "Valid generated map: "+seed+" "+difficulty);
            hashes.add(Trace.hash(level));
        }
        check(hashes.size() == 300, "300 distinct candidate maps");
        for (int width : new int[]{80,500})
            check(new StructureValidator().check(generator.generate(new Config(5,Config.Difficulty.HARD,width))).isEmpty(), "Boundary width "+width);
        rejects(() -> generator.getGeneratedLevel(new MarioLevelModel(150,15),new MarioTimer(1000)), "Framework height restriction");
    }
    private static void terrain() {
        List<Segment> segments = List.of(new Segment(12,12,Kind.GAP,3,0), new Segment(36,12,Kind.OBSTACLE,3,0), new Segment(60,12,Kind.STAIRS,3,0));
        TileMap map = new TerrainBuilder().build(new Config(0,Config.Difficulty.HARD,150),segments);
        check(map.get(16,14)=='-' && map.get(18,15)=='-', "Gap removes foundation");
        check(map.get(41,11)=='#' && map.get(41,10)=='-', "Three tile obstacle");
        check(map.get(66,11)=='#' && map.get(64,12)=='-', "Stair profile");
        check(map.reserved(13) && map.reserved(21), "Gap approach reserved");
        rejects(() -> map.set(150,0,'X'), "Out of range writes fail");
    }
    private static void content() {
        Config config = new Config(7,Config.Difficulty.HARD,150);
        List<Segment> segments = List.of(new Segment(12,12,Kind.ENEMY,1,7),new Segment(36,12,Kind.BLOCKS,1,7));
        TileMap map = new TerrainBuilder().build(config,segments);
        new ContentPlacer().populate(map,config,segments);
        check(Metrics.of(map.text()).enemies()==2, "Hard enemy count");
        check(Metrics.of(map.text()).coins()==6, "Reward patterns");
        check("@!".indexOf(map.get(41,10))>=0, "Question block placement");
        TileMap reserved = new TerrainBuilder().build(config,segments);
        reserved.reserve(12,24);
        new ContentPlacer().populate(reserved,config,segments);
        check(Metrics.of(reserved.text()).enemies()==0, "Reserved terrain excludes enemies");
    }
    private static void validation() throws Exception {
        StructureValidator validator = new StructureValidator();
        String flat = new TerrainBuilder().build(new Config(0,Config.Difficulty.EASY,150),List.of()).text();
        check(validator.check(flat).isEmpty(), "Flat fixture valid");
        check(!validator.check(flat.replace('M','-')).isEmpty(), "Reject missing start");
        check(!validator.check(flat.replace('F','M')).isEmpty(), "Reject duplicate start");
        check(!validator.check(flat.replaceFirst("-","z")).isEmpty(), "Reject unsupported tile");
        check(!validator.check(flat.substring(1)).isEmpty(), "Reject ragged map");
        char[] impossible = flat.toCharArray();
        for (int x=30;x<40;x++) for(int y=14;y<16;y++) impossible[y*151+x]='-';
        check(!validator.check(new String(impossible)).isEmpty(), "Reject impossible ten tile gap");
        for(int mask=0; mask<32; mask++) check(Trace.encode(Trace.decode(mask))==mask,"Action mask round trip");
        Path traceFile=Files.createTempFile("jselh-test-", ".trace");
        try {
            new Trace(Trace.hash(flat),List.of(1,2,3)).write(traceFile);
            check(Trace.read(traceFile,flat).masks().equals(List.of(1,2,3)),"Trace persistence");
            boolean mismatch=false;
            try { Trace.read(traceFile,flat.replaceFirst("-","o")); } catch(IllegalArgumentException e) {mismatch=true;}
            check(mismatch,"Reject trace hash mismatch");
        } finally {Files.deleteIfExists(traceFile);}
    }
    private static void tooling() {
        String flat = new TerrainBuilder().build(new Config(0,Config.Difficulty.EASY,150),List.of()).text();
        check(Metrics.of(flat).hazardDensity()==0,"Flat hazard metric");
        check(Metrics.distance(flat,flat)==0,"Identical layout distance");
        String changed=flat.replaceFirst("-","o");
        check(Math.abs(Metrics.distance(flat,changed)-1.0/2400)<1e-10,"One tile distance normalization");
        rejects(() -> Metrics.distance(flat,""),"Incompatible distance input");
    }
    private static void engine() throws Exception {
        String map=new LevelGenerator().generate(new Config(42,Config.Difficulty.HARD,150));
        Playtester tester=new Playtester();
        Playtester.Run result=tester.test(map);
        check(result.won(),"Engine smoke WIN");
        tester.replay(map,result.trace());
        check(!result.trace().masks().isEmpty(),"Recorded winning actions");
        Path evidence=Path.of("experiments/corpus");
        if(Files.exists(evidence.resolve("manifest.csv"))) check(new Experiments().verify(Path.of("levels/JSELH"),evidence)==24,"24 corpus replays");
    }
}
