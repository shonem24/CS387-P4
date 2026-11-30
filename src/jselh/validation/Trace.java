package jselh.validation;

import java.io.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import engine.helper.MarioActions;

/** Versioned per-frame button masks bound to the exact UTF-8 level bytes. */
public record Trace(String hash, List<Integer> masks) {
    public Trace { masks = List.copyOf(masks); }
    public static String hash(String text) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    public static int encode(boolean[] actions) {
        int mask = 0;
        for (int i = 0; i < actions.length; i++) if (actions[i]) mask |= 1 << i;
        return mask;
    }
    public static boolean[] decode(int mask) {
        boolean[] actions = new boolean[MarioActions.numberOfActions()];
        for (int i = 0; i < actions.length; i++) actions[i] = (mask & (1 << i)) != 0;
        return actions;
    }
    public void write(Path path) throws IOException {
        List<String> lines = new ArrayList<>();
        lines.add("JSELH-TRACE-1 " + hash + " 200 0");
        for (int mask : masks) lines.add(Integer.toString(mask));
        Files.write(path, lines, StandardCharsets.UTF_8);
    }
    public static Trace read(Path path, String level) throws IOException {
        List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !lines.get(0).equals("JSELH-TRACE-1 " + hash(level) + " 200 0"))
            throw new IllegalArgumentException("Trace header or level hash mismatch");
        List<Integer> masks = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            int mask = Integer.parseInt(lines.get(i));
            if (mask < 0 || mask >= 1 << MarioActions.numberOfActions()) throw new IllegalArgumentException("Invalid action mask");
            masks.add(mask);
        }
        if (masks.isEmpty() || masks.size() > 7000) throw new IllegalArgumentException("Invalid trace length");
        return new Trace(hash(level), masks);
    }
}
