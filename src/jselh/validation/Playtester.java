package jselh.validation;

import java.util.*;
import engine.core.*;
import engine.helper.GameStatus;

/** Records actions as they are returned, avoiding mutable event-array aliasing. */
public final class Playtester {
    public record Run(String status, double completion, int jumps, int frames, long millis, Trace trace) {
        public boolean won() { return status.equals("WIN"); }
    }
    public Run test(String level) {
        new StructureValidator().require(level);
        List<Integer> masks = new ArrayList<>();
        MarioAgent delegate = new agents.robinBaumgarten.Agent();
        MarioAgent recorder = new MarioAgent() {
            public void initialize(MarioForwardModel model, MarioTimer timer) { delegate.initialize(model, timer); }
            public boolean[] getActions(MarioForwardModel model, MarioTimer timer) {
                boolean[] actions = delegate.getActions(model, timer);
                masks.add(Trace.encode(actions)); return actions;
            }
            public String getAgentName() { return delegate.getAgentName(); }
        };
        long start = System.nanoTime();
        MarioResult result = new MarioGame().runGame(recorder, level, 200, 0, false);
        return new Run(result.getGameStatus().name(), result.getCompletionPercentage(), result.getNumJumps(),
                masks.size(), (System.nanoTime()-start)/1_000_000, new Trace(Trace.hash(level), masks));
    }
    public void replay(String level, Trace trace) {
        new StructureValidator().require(level);
        if (!Trace.hash(level).equals(trace.hash())) throw new IllegalArgumentException("Trace hash mismatch");
        ReplayAgent agent = new ReplayAgent(trace);
        MarioResult result = new MarioGame().runGame(agent, level, 200, 0, false);
        if (result.getGameStatus() != GameStatus.WIN || agent.framesUsed() != trace.masks().size())
            throw new IllegalStateException("Replay failed or trace contains extra actions: " + result.getGameStatus());
    }
}
