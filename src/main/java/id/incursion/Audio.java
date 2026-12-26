package id.incursion;

import java.io.*;
import java.nio.*;
import java.nio.file.*;
import java.util.*;
import javax.sound.sampled.*;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.libc.LibCStdlib;

/** Pemutar WAV/OGG tanpa mengubah pitch. Semua klip dimuat sebelum animasi dimulai. */
public final class Audio {
    private final Map<String, byte[]> data = new HashMap<>();
    private final List<Clip> clips = new ArrayList<>();
    private final List<Clip> paused = new ArrayList<>();
    private final Map<String, Clip> ready = new HashMap<>();

    /** File buatan sendiri di folder config menggantikan bawaan mod. */
    private byte[] bytes(String name) throws IOException {
        for (String ext : new String[] {".wav", ".ogg"}) {
            Path p = Cfg.dir.resolve(name + ext);
            if (Files.exists(p)) return Files.readAllBytes(p);
        }
        String res = Arrays.asList(Timeline.VOICES).contains(name) ? name : "sfx_" + name;
        try (InputStream in = Audio.class.getResourceAsStream("/assets/incursion/sounds/" + res + ".wav")) {
            if (in == null) throw new IOException("audio tidak ada: " + name);
            return in.readAllBytes();
        }
    }

    public Clip open(String name) throws Exception {
        byte[] b = data.computeIfAbsent(name, n -> {
            try { return bytes(n); } catch (IOException e) { throw new UncheckedIOException(e); }
        });
        Clip clip = AudioSystem.getClip();
        if (b.length > 4 && b[0] == 'O' && b[1] == 'g' && b[2] == 'g') openOgg(clip, b);
        else try (AudioInputStream in = AudioSystem.getAudioInputStream(new ByteArrayInputStream(b))) {
            AudioFormat f = in.getFormat();
            AudioFormat pcm = new AudioFormat(f.getSampleRate(), 16, f.getChannels(), true, false);
            try (AudioInputStream conv = AudioSystem.getAudioInputStream(pcm, in)) { clip.open(conv); }
        }
        clips.add(clip);
        return clip;
    }

    private static void openOgg(Clip clip, byte[] b) throws Exception {
        ByteBuffer mem = MemoryUtil.memAlloc(b.length);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            mem.put(b).flip();
            IntBuffer ch = stack.mallocInt(1), rate = stack.mallocInt(1);
            ShortBuffer pcm = STBVorbis.stb_vorbis_decode_memory(mem, ch, rate);
            if (pcm == null) throw new IOException("OGG tidak valid");
            byte[] out = new byte[pcm.remaining() * 2];
            ByteBuffer.wrap(out).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(pcm.duplicate());
            LibCStdlib.free(pcm);
            clip.open(new AudioFormat(rate.get(0), 16, ch.get(0), true, false), out, 0, out.length);
        } finally {
            MemoryUtil.memFree(mem);
        }
    }

    public void prepare(String key, String name, float volume) {
        try {
            Clip c = open(name);
            if (c.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                FloatControl g = (FloatControl) c.getControl(FloatControl.Type.MASTER_GAIN);
                float db = (float) (20 * Math.log10(Math.max(0.0001f, volume)));
                g.setValue(Math.max(g.getMinimum(), Math.min(g.getMaximum(), db)));
            }
            ready.put(key, c);
        } catch (Exception e) {
            System.err.println("[incursion] gagal memuat " + name + ": " + e);
        }
    }

    public void play(String key) {
        Clip c = ready.get(key);
        if (c != null) { c.setFramePosition(0); c.start(); }
    }

    public void pause() {
        for (Clip c : clips) if (c.isRunning()) { c.stop(); paused.add(c); }
    }

    public void resume() {
        paused.forEach(Clip::start);
        paused.clear();
    }

    public void close() {
        clips.forEach(Clip::close);
        clips.clear();
        ready.clear();
        paused.clear();
        data.clear();
    }
}
