package jselh.validation;

import engine.core.*;

public final class ReplayAgent implements MarioAgent {
    private final Trace trace;
    private int frame;
    public ReplayAgent(Trace trace) { this.trace = trace; }
    @Override public void initialize(MarioForwardModel model, MarioTimer timer) { frame = 0; }
    @Override public boolean[] getActions(MarioForwardModel model, MarioTimer timer) {
        if (frame >= trace.masks().size()) throw new IllegalStateException("Trace ended before game finished");
        return Trace.decode(trace.masks().get(frame++));
    }
    @Override public String getAgentName() { return "JSELH recorded-action replay"; }
    public int framesUsed() { return frame; }
}
