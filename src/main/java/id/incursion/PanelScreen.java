package id.incursion;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** INCURSION CONTROL PANEL. Seret file PNG/WAV/OGG ke jendela game untuk mengimpor. */
public final class PanelScreen extends Screen {
    private static final String[] QUALITY = {"LOW", "MEDIUM", "HIGH", "ULTRA"};
    private static final Audio PREVIEW = new Audio();
    private static int slot;
    private static boolean girlSkin;
    private String status = "Seret PNG / WAV / OGG ke sini untuk impor";

    public PanelScreen() { super(Component.literal("Incursion Control Panel")); }

    private Button button(int col, int row, int span, String text, Runnable action) {
        int x = width / 2 - 154 + col * 156, y = Math.max(2, height / 2 - 120) + row * 20;
        return addRenderableWidget(Button.builder(Component.literal(text), b -> {
            action.run();
            if (!text.equals("EXIT")) rebuildWidgets();
        }).bounds(x, y, span == 2 ? 308 : 152, 18).build());
    }

    private void volume(int col, int row, String label, String key) {
        button(col, row, 1, label + ": " + Math.round(Cfg.get(key) * 100) + "%",
                () -> Cfg.cycle(key, 0, 0.2f, 0.4f, 0.6f, 0.7f, 0.85f, 1));
    }

    private static String onOff(String key) { return Cfg.get(key) > 0 ? "ON" : "OFF"; }

    @Override
    protected void init() {
        button(0, 0, 2, "§6INCURSION CONTROL PANEL", () -> {}).active = false;
        addRenderableWidget(Button.builder(Component.literal("§cSTART INCURSION"), b -> launch(false))
                .bounds(width / 2 - 154, Math.max(2, height / 2 - 120) + 20, 152, 18).build());
        addRenderableWidget(Button.builder(Component.literal("§9PREVIEW ANIMATION"), b -> launch(true))
                .bounds(width / 2 + 2, Math.max(2, height / 2 - 120) + 20, 152, 18).build());
        button(0, 2, 1, "Kualitas: " + QUALITY[(int) Cfg.get("quality") & 3], () -> Cfg.cycle("quality", 0, 1, 2, 3));
        button(1, 2, 1, "Durasi: " + Cfg.get("length") + "x", () -> Cfg.cycle("length", 1, 1.25f, 1.5f));
        volume(0, 3, "Suara", "vol.voice");
        volume(1, 3, "Lingkungan", "vol.environment");
        volume(0, 4, "Sihir", "vol.magic");
        volume(1, 4, "Benturan", "vol.impact");
        volume(0, 5, "Ambience", "vol.ambience");
        button(1, 5, 1, "Kamera guncang: " + onOff("shake"), () -> Cfg.cycle("shake", 0, 1));
        button(0, 6, 1, "Ukuran karakter: " + Cfg.get("scale"), () -> Cfg.cycle("scale", 0.8f, 1, 1.25f, 1.5f));
        button(1, 6, 1, "Aura: " + Cfg.get("aura"), () -> Cfg.cycle("aura", 0.5f, 1, 1.5f));
        button(0, 7, 1, "Dialog sialan: " + onOff("sialan"), () -> Cfg.cycle("sialan", 0, 1));
        button(1, 7, 1, "PNG diimpor ke: " + (girlSkin ? "Cewek" : "MC"), () -> girlSkin = !girlSkin);
        button(0, 8, 1, "Slot audio: " + Timeline.VOICES[slot], () -> slot = (slot + 1) % Timeline.VOICES.length);
        button(1, 8, 1, "Putar slot ini", this::preview);
        button(0, 9, 1, "Stop preview", PREVIEW::close);
        button(1, 9, 1, "Reset skin", () -> { delete("skin_mc.png"); delete("skin_girl.png"); });
        button(0, 10, 1, "Reset audio", () -> {
            for (String v : Timeline.VOICES) { delete(v + ".wav"); delete(v + ".ogg"); }
        });
        button(1, 10, 1, "Reset konfigurasi", Cfg::reset);
        button(0, 11, 2, "EXIT", this::onClose);
        button(0, 12, 2, "§7" + status, () -> {}).active = false;
    }

    private void launch(boolean preview) {
        PREVIEW.close();
        minecraft.gui.setScreen(null);
        Cinematic.start(preview);
    }

    private void preview() {
        PREVIEW.close();
        String name = Timeline.VOICES[slot];
        PREVIEW.prepare("p", name, Cfg.get("vol.voice") * Cfg.get("vol." + name));
        PREVIEW.play("p");
    }

    private void delete(String file) {
        try { Files.deleteIfExists(Cfg.dir.resolve(file)); status = "Kembali ke bawaan"; }
        catch (IOException e) { status = "Gagal: " + e.getMessage(); }
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        Path file = files.getFirst();
        String name = file.getFileName().toString().toLowerCase();
        try {
            if (name.endsWith(".png")) {
                if (!Skins.valid(file)) status = "Skin harus 64x64";
                else {
                    Files.copy(file, Cfg.dir.resolve(girlSkin ? "skin_girl.png" : "skin_mc.png"),
                            StandardCopyOption.REPLACE_EXISTING);
                    status = "Skin " + (girlSkin ? "cewek" : "MC") + " terpasang";
                }
            } else if (name.endsWith(".wav") || name.endsWith(".ogg")) {
                String ext = name.substring(name.length() - 4), key = Timeline.VOICES[slot];
                Path temp = Cfg.dir.resolve("impor" + ext), target = Cfg.dir.resolve(key + ext);
                Files.copy(file, temp, StandardCopyOption.REPLACE_EXISTING);
                Audio check = new Audio();
                try {
                    check.open("impor");
                    Files.deleteIfExists(Cfg.dir.resolve(key + ".wav"));
                    Files.deleteIfExists(Cfg.dir.resolve(key + ".ogg"));
                    Files.move(temp, target);
                    status = "Audio " + key + " terpasang";
                } catch (Exception e) {
                    status = "File audio tidak valid";
                } finally {
                    check.close();
                    Files.deleteIfExists(temp);
                }
            } else status = "Hanya PNG, WAV, atau OGG";
        } catch (IOException e) { status = "Gagal: " + e.getMessage(); }
        rebuildWidgets();
    }

    @Override
    public void onClose() {
        PREVIEW.close();
        minecraft.gui.setScreen(null);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
