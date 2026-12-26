package id.incursion;

import com.mojang.math.Axis;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Pengendali utama. Tidak mengubah world, skin akun, cuaca, waktu, atau posisi pemain. */
public final class Cinematic {
    private static final Audio AUDIO = new Audio();
    private static boolean active, paused;
    private static Timeline tl;
    private static List<Timeline.Cue> cues;
    private static double[] cam;
    private static double t, speed;
    private static long last;
    private static int next, quality;
    private static Vec3 origin;
    private static float yaw;

    public static boolean active() { return active; }

    public static void start(boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        stop();
        float[] durations = new float[7];
        for (int i = 0; i < 7; i++) durations[i] = Cfg.get("scene." + (i + 1));
        tl = new Timeline(durations, preview ? 1 : Math.max(1, Cfg.get("length")));
        speed = preview ? 2 : 1;
        quality = preview ? 0 : Math.max(0, Math.min(3, (int) Cfg.get("quality")));
        Skins.reload();
        cues = tl.cues();
        if (!preview) for (int i = 0; i < cues.size(); i++) {
            Timeline.Cue c = cues.get(i);
            if (c.sound().equals("sialan") && Cfg.get("sialan") == 0) continue;
            float volume = Cfg.get("vol." + c.group());
            if (c.group().equals("voice")) volume *= Cfg.get("vol." + c.sound());
            AUDIO.prepare("" + i, c.sound(), volume);
        }
        origin = mc.player.position().add(0, 40, 0);
        yaw = mc.player.getYRot();
        t = 0;
        next = 0;
        paused = false;
        cam = Director.sample(tl, 0, false);
        last = System.nanoTime();
        active = true;
    }

    public static void stop() {
        active = false;
        AUDIO.close();
    }

    /** Dipanggil sekali per frame dari mixin kamera. */
    public static void update() {
        long now = System.nanoTime();
        double dt = (now - last) / 1e9;
        last = now;
        if (Minecraft.getInstance().isPaused()) {
            if (!paused) AUDIO.pause();
            paused = true;
            return;
        }
        if (paused) AUDIO.resume();
        else t += dt * speed;
        paused = false;
        while (next < cues.size() && cues.get(next).at() + offset(cues.get(next)) <= t) AUDIO.play("" + next++);
        cam = Director.sample(tl, t, Cfg.get("shake") > 0);
        if (t >= tl.end() + Timeline.BLACK) stop();
    }

    private static double offset(Timeline.Cue c) {
        return c.group().equals("voice") ? Cfg.get("offset." + c.sound()) : 0;
    }

    private static Vec3 toWorld(double x, double y, double z) {
        double r = Math.toRadians(-yaw), c = Math.cos(r), s = Math.sin(r);
        return origin.add(x * c + z * s, y, -x * s + z * c);
    }

    public static Vec3 cameraPosition() { return toWorld(cam[0], cam[1], cam[2]); }

    /** {yaw, pitch} dalam derajat. */
    public static float[] cameraRotation() {
        Vec3 d = toWorld(cam[3], cam[4], cam[5]).subtract(cameraPosition());
        return new float[] {(float) Math.toDegrees(Math.atan2(-d.x, d.z)),
                (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)))};
    }

    public static void render(LevelRenderContext ctx) {
        if (!active) return;
        Vec3 camera = ctx.levelState().cameraRenderState.pos;
        var pose = ctx.poseStack();
        pose.pushPose();
        pose.translate(origin.x - camera.x, origin.y - camera.y, origin.z - camera.z);
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        new Stage(ctx.submitNodeCollector(), pose, tl, t, cam, quality).render();
        pose.popPose();
    }
}
