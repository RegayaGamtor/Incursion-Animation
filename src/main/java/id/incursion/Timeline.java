package id.incursion;

import java.util.*;

/** Satu sumber waktu untuk adegan, kamera, efek, dan audio. */
public final class Timeline {
    public static final float[] BASE = {9, 8, 8, 10, 11, 12, 14};
    public static final String[] VOICES = {"menghela_nafas", "api", "air", "sialan", "aaaaa"};
    public static final float BLACK = 2;

    public final double[] start = new double[8];

    public record Cue(double at, String sound, String group) {}

    public Timeline(float[] durations, float length) {
        for (int i = 0; i < 7; i++) start[i + 1] = start[i] + Math.max(2, durations[i]) * length;
    }

    public double end() { return start[7]; }

    /** Waktu absolut dari (adegan 0..6, pecahan 0..1). */
    public double at(int scene, double f) { return start[scene] + (start[scene + 1] - start[scene]) * f; }

    /** 0 sebelum titik a, 1 sesudah titik b, halus di antaranya. */
    public double ramp(double t, int scene, double a, double b) {
        return smooth((t - at(scene, a)) / (at(scene, b) - at(scene, a)));
    }

    public double release() { return at(5, 7.0 / 12); }

    public static double smooth(double x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * x * (x * (x * 6 - 15) + 10);
    }

    public List<Cue> cues() {
        List<Cue> c = new ArrayList<>();
        c.add(new Cue(at(0, 0) + 1.0, "menghela_nafas", "voice"));
        c.add(new Cue(at(1, 0) + 1.0, "api", "voice"));
        c.add(new Cue(at(2, 0) + 1.0, "air", "voice"));
        c.add(new Cue(at(3, 0) + 3.0, "sialan", "voice"));
        c.add(new Cue(release(), "aaaaa", "voice"));
        Object[][] fx = {
            {0, 0.0, "rumble", "ambience"}, {0, 0.0, "ambience", "ambience"}, {0, 0.45, "charge", "magic"},
            {1, 0.1, "volcano", "environment"}, {1, 0.2, "lava", "environment"}, {1, 0.25, "fire_cast", "magic"},
            {2, 0.1, "ocean", "environment"}, {2, 0.3, "water_cast", "magic"},
            {3, 0.25, "impact", "impact"}, {3, 0.6, "impact", "impact"}, {4, 0.0, "rumble", "ambience"},
            {5, 0.08, "awaken", "magic"}, {5, 0.25, "charge", "magic"}, {5, 7.0 / 12, "release", "magic"},
            {5, 0.72, "impact", "impact"}, {6, 0.0, "impact", "impact"}, {6, 0.0, "rumble", "ambience"},
            {6, 0.4, "release", "magic"}};
        for (Object[] f : fx) c.add(new Cue(at((Integer) f[0], (Double) f[1]), (String) f[2], (String) f[3]));
        c.sort(Comparator.comparingDouble(Cue::at));
        return c;
    }
}
