package id.incursion;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

/** Konfigurasi teks di config/incursion/incursion.properties. */
public final class Cfg {
    public static Path dir;
    private static final Properties P = new Properties();

    public static void load(Path d) {
        dir = d;
        P.clear();
        try {
            Files.createDirectories(d);
            Path f = d.resolve("incursion.properties");
            if (Files.exists(f)) try (InputStream in = Files.newInputStream(f)) { P.load(in); }
        } catch (IOException e) { e.printStackTrace(); }
        // Tulis semua kunci agar bisa diedit tanpa mengubah source code.
        for (int i = 0; i < Timeline.BASE.length; i++) P.putIfAbsent("scene." + (i + 1), "" + Timeline.BASE[i]);
        for (String v : Timeline.VOICES) { P.putIfAbsent("offset." + v, "0"); P.putIfAbsent("vol." + v, "1"); }
        String[][] def = {{"quality", "0"}, {"length", "1"}, {"vol.voice", "1"}, {"vol.environment", "0.6"},
                {"vol.magic", "0.6"}, {"vol.impact", "0.7"}, {"vol.ambience", "0.4"}, {"shake", "1"},
                {"scale", "1"}, {"aura", "1"}, {"sialan", "1"}};
        for (String[] kv : def) P.putIfAbsent(kv[0], kv[1]);
        save();
    }

    public static float get(String k) {
        try { return Float.parseFloat(P.getProperty(k, "0").trim()); } catch (NumberFormatException e) { return 0; }
    }

    public static void set(String k, float v) { P.setProperty(k, "" + v); save(); }

    public static void cycle(String k, float... values) {
        float cur = get(k);
        int next = 0;
        for (int i = 0; i < values.length; i++) if (Math.abs(values[i] - cur) < 0.001f) next = (i + 1) % values.length;
        set(k, values[next]);
    }

    public static void reset() {
        try { Files.deleteIfExists(dir.resolve("incursion.properties")); } catch (IOException e) { e.printStackTrace(); }
        load(dir);
    }

    private static void save() {
        try (OutputStream out = Files.newOutputStream(dir.resolve("incursion.properties"))) { P.store(out, "Incursion"); }
        catch (IOException e) { e.printStackTrace(); }
    }
}
