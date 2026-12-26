package id.incursion;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Random;
import java.util.function.Consumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

/** Menggambar satu frame pada waktu t. Semua koordinat lokal terhadap karakter. */
public final class Stage {
    private static final double GROUND = -40;
    private static final int RED = 0xFF3218, ORANGE = 0xFF9A1E, BLUE = 0x2486FF, FOAM = 0xBFE8FF, GOLD = 0xFFD24A;
    private static final Vector3f SUN = new Vector3f(-0.55f, 0.45f, -0.7f).normalize();
    private static final Identifier WHITE = tex("white");

    private final SubmitNodeCollector out;
    private final PoseStack pose;
    private final Timeline tl;
    private final double t;
    private final double[] cam;
    private final int q;

    public Stage(SubmitNodeCollector out, PoseStack pose, Timeline tl, double t, double[] cam, int quality) {
        this.out = out; this.pose = pose; this.tl = tl; this.t = t; this.cam = cam; this.q = quality;
    }

    private static Identifier tex(String n) { return Identifier.fromNamespaceAndPath("incursion", "textures/" + n + ".png"); }

    private void submit(RenderType type, Consumer<Draw> body) {
        out.submitCustomGeometry(pose, type, (p, buffer) -> body.accept(new Draw(p, buffer)));
    }

    private void solid(Identifier id, Consumer<Draw> body) { submit(RenderTypes.entityCutout(id), body); }

    private void glow(Identifier id, Consumer<Draw> body) { submit(RenderTypes.entityTranslucentEmissive(id), body); }

    private int pick(int low, int med, int high, int ultra) { return new int[] {low, med, high, ultra}[q]; }

    private boolean after(int scene, double f) { return t >= tl.at(scene, f); }

    // ---------------------------------------------------------------- karakter

    private Actor hero() {
        Actor a = new Actor();
        a.slim = Skins.mc.slim();
        a.scale = Cfg.get("scale");
        a.y = Math.sin(t * 1.6) * 0.14 - 1.2 * (1 - tl.ramp(t, 0, 0, 0.3));
        double raise = tl.ramp(t, 0, 0.02, 0.2);
        a.lPitch = a.rPitch = -Math.toRadians(103) * raise;
        double toSea = tl.ramp(t, 1, 0.02, 0.2), toBoth = tl.ramp(t, 3, 0, 0.15);
        a.lYaw = Math.toRadians(52) * toSea * (1 - toBoth) + Math.toRadians(6);
        a.rYaw = -Math.toRadians(52) * tl.ramp(t, 2, 0.02, 0.2) * (1 - toBoth) - Math.toRadians(6);
        if (after(1, 0) && !after(2, 0)) a.headYaw = Math.toRadians(30) * tl.ramp(t, 1, 0.1, 0.3);
        if (after(2, 0) && !after(3, 0)) a.headYaw = -Math.toRadians(30) * tl.ramp(t, 2, 0.1, 0.3);
        // Menoleh ke perempuan di bawah, lalu kembali menatap planet.
        double look = tl.ramp(t, 4, 0.78, 0.92) * (1 - tl.ramp(t, 5, 0.0, 0.1));
        a.headPitch = Math.toRadians(45) * look - Math.toRadians(8) * (1 - look);
        double strain = tl.ramp(t, 3, 0.15, 0.6) * (1 - tl.ramp(t, 5, 0.3, 0.5));
        a.x = Math.sin(t * 31) * 0.025 * strain;
        a.legs = 0.12 + Math.sin(t * 1.3) * 0.05;
        return a;
    }

    private Actor girl() {
        Actor a = new Actor();
        a.slim = Skins.girl.slim();
        a.x = Math.sin(t * 23) * 0.012;
        a.y = GROUND; a.z = 30; a.facing = Math.PI;
        a.scale = 0.95;
        a.headPitch = -0.12;
        a.lPitch = a.rPitch = -1.15;
        a.lYaw = -0.6; a.rYaw = 0.6;
        return a;
    }

    private void crowd() {
        Random r = new Random(11);
        int n = pick(8, 14, 20, 26);
        for (int i = 0; i < n; i++) {
            Actor a = new Actor();
            double x = (r.nextBoolean() ? 1 : -1) * (2.2 + r.nextDouble() * 8), z = 30 + r.nextDouble() * 10 - 2;
            double phase = r.nextDouble() * 7, speed = 3 + r.nextDouble() * 4;
            a.x = x + Math.sin(t * 0.9 + phase) * 0.8; a.z = z; a.y = GROUND;
            a.facing = Math.PI + Math.sin(t * 0.7 + phase) * 0.8;
            a.headPitch = -0.45;
            a.lPitch = -1.6 + Math.sin(t * speed + phase) * 1.2;
            a.rPitch = -1.6 - Math.sin(t * speed + phase) * 1.2;
            a.legs = Math.sin(t * speed + phase) * 0.6;
            int shirt = 0xFF000000 | r.nextInt(0x909090) + 0x303030, pants = 0xFF000000 | r.nextInt(0x505050) + 0x202020;
            solid(WHITE, d -> a.flat(d, shirt, pants, 0xFFC99873, 0));
            solid(WHITE, d -> {
                d.m.set(a.head());
                d.box(-4, 6, -4, 8, 2, 8, -1, 0, 0.3, Draw.mix(0xFF2A1A10, 0xFF8A5A28, phase / 7));
                d.rect(-2.5, 3, -1, 4, 4.4, 0xFF201810);
                d.rect(1, 3, 2.5, 4, 4.4, 0xFF201810);
                d.rect(-1, 0.8, 1, 2.2, 4.4, 0xFF3A1010);
                d.m.identity();
            });
        }
    }

    /** Mata (merah/biru lalu emas), alis, mulut, dan keringat di wajah skin. */
    private void face(Actor a) {
        double grow = tl.ramp(t, 0, 0.45, 0.65), gold = tl.ramp(t, 5, 0.06, 0.34);
        double weary = tl.ramp(t, 3, 0.4, 0.65) * (1 - tl.ramp(t, 4, 0.9, 1.0));
        glow(WHITE, d -> {
            d.m.set(a.head());
            if (grow > 0) for (int side = -1; side <= 1; side += 2) {
                // Piksel pupil skin Lightbone: x = +-(1..2), y = 2..4 pada wajah. +x = mata kiri.
                int color = Draw.mix(side > 0 ? 0xFF000000 | RED : 0xFF000000 | BLUE, 0xFF000000 | GOLD, gold);
                double cx = side * 1.5, cy = 3, pulse = 1 + 0.12 * Math.sin(t * 8);
                d.rect(cx - 0.5 * grow, cy - grow, cx + 0.5 * grow, cy + grow, 4.56, color);
                d.rect(cx - 0.18 * grow, cy - 0.35 * grow, cx + 0.18 * grow, cy + 0.35 * grow, 4.6,
                        Draw.mix(color, 0xFFFFFFFF, 0.75));
                d.rect(cx - 1.1 * pulse, cy - 1.5 * pulse, cx + 1.1 * pulse, cy + 1.5 * pulse, 4.58,
                        Draw.alpha(color, 0.3 * grow));
            }
            d.m.identity();
        });
        if (weary > 0.05) solid(WHITE, d -> {
            d.m.set(a.head());
            for (int side = -1; side <= 1; side += 2)
                for (int k = 0; k < 4; k++) {
                    double x = side * (0.6 + k * 0.55), y = 4.1 + k * 0.28 * weary;
                    d.rect(x - 0.3, y, x + 0.3, y + 0.45, 4.62, 0xFF3A2412);
                }
            d.rect(-1, 0.7, 1, 0.7 + 0.9 * weary, 4.62, 0xFF3A1414);
            d.m.identity();
        });
        if (weary > 0.05) glow(WHITE, d -> {
            d.m.set(a.head());
            for (int i = 0; i < 3; i++) {
                double f = (t * 0.55 + i * 0.37) % 1;
                d.shard((i - 1) * 3.2, 6.8 - f * 6, 4.9, 0.28, 0, Draw.argb(weary * 0.9, 0.7, 0.9, 1));
            }
            d.m.identity();
        });
    }

    private void fear(Actor a) {
        solid(WHITE, d -> {
            d.m.set(a.head());
            d.rect(-0.8, 0.5, 0.8, 1.7, 4.56, 0xFF4A1820);
            d.m.identity();
        });
        glow(WHITE, d -> {
            d.m.set(a.head());
            for (int side = -1; side <= 1; side += 2) {
                double f = (t * 0.45 + (side > 0 ? 0.5 : 0)) % 1;
                d.shard(side * 2.6, 2.4 - f * 2.4, 4.8, 0.25, 0, 0xD0BFE8FF);
            }
            d.m.identity();
        });
    }

    // ---------------------------------------------------------------- planet

    private void planet(String name, double cx, double cy, double cz, double r, double spin) {
        int lon = pick(36, 52, 72, 96), lat = lon / 2;
        solid(tex(name), d -> d.sphere(cx, cy, cz, r, lon, lat, spin, false, (nx, ny, nz, x, y, z) -> {
            double lambert = nx * SUN.x + ny * SUN.y + nz * SUN.z;
            double day = Timeline.smooth((lambert + 0.25) / 1.1);
            double dusk = Math.exp(-lambert * lambert * 18) * 0.18;
            return Draw.argb(1, 0.09 + day + dusk, 0.1 + day + dusk * 0.4, 0.16 + day);
        }));
        glow(tex("clouds"), d -> d.sphere(cx, cy, cz, r * 1.012, lon, lat, spin * 1.7, false,
                (nx, ny, nz, x, y, z) -> {
                    double day = Math.max(0.1, nx * SUN.x + ny * SUN.y + nz * SUN.z + 0.25);
                    return Draw.argb(0.85, day, day, day);
                }));
        for (int layer = 0; layer < 2; layer++) {
            boolean outer = layer == 1;
            glow(WHITE, d -> d.sphere(cx, cy, cz, r * (outer ? 1.09 : 1.022), lon, lat, 0, false,
                    (nx, ny, nz, x, y, z) -> {
                        double vx = cam[0] - x, vy = cam[1] - y, vz = cam[2] - z;
                        double e = Math.abs(nx * vx + ny * vy + nz * vz) / Math.sqrt(vx * vx + vy * vy + vz * vz);
                        double lit = Math.max(0.2, nx * SUN.x + ny * SUN.y + nz * SUN.z + 0.5);
                        double a = outer ? 3.4 * e * Math.pow(1 - e, 3) : Math.pow(1 - e, 2.2);
                        return Draw.argb(a * lit, 0.3, 0.62, 1);
                    }));
        }
    }

    // ---------------------------------------------------------------- lingkungan

    private static Vector3f v(double x, double y, double z) { return new Vector3f((float) x, (float) y, (float) z); }

    private void volcano() {
        double bx = 48, bz = 42, h = 30;
        int sides = pick(20, 28, 36, 48), rings = pick(7, 10, 14, 18);
        solid(WHITE, d -> {
            for (int j = 0; j < rings; j++) for (int i = 0; i < sides; i++) {
                int[][] c = {{i, j + 1}, {i, j}, {i + 1, j}, {i + 1, j + 1}};
                for (int[] p : c) {
                    double f = (double) p[1] / rings, a = p[0] % sides * 2 * Math.PI / sides;
                    double rough = 1 + 0.13 * Math.sin(a * 7 + p[1] * 2.3) + 0.08 * Math.sin(a * 13 - p[1]);
                    double r = (25 - 20 * Math.pow(f, 0.72)) * rough;
                    double shade = 0.1 + 0.1 * Math.max(0, -Math.sin(a)) + 0.04 * Math.sin(a * 17 + p[1] * 5);
                    d.v(bx + r * Math.sin(a), GROUND + h * f, bz + r * Math.cos(a), 0.5, 0.5,
                            Draw.argb(1, shade * 1.25, shade, shade * 0.95));
                }
            }
        });
        double wake = tl.ramp(t, 1, 0.08, 0.35);
        glow(WHITE, d -> {
            double top = GROUND + h - 0.4, heat = 0.3 + 0.7 * wake;
            d.sphere(bx, top, bz, 4.2, 16, 8, t * 0.4, false,
                    (nx, ny, nz, x, y, z) -> Draw.argb(1, 1, 0.35 + 0.25 * Math.sin(x * 2 + t * 5), 0.03));
            for (int k = 0; k < 7; k++) {
                double a = k * 0.9;
                d.tube(s -> {
                    double wig = a + 0.18 * Math.sin(s * 9 + a * 3), r = 25.6 - 20 * Math.pow(1 - s, 0.72);
                    return v(bx + r * Math.sin(wig), GROUND + h * (1 - s), bz + r * Math.cos(wig));
                }, 0, 0.85, pick(8, 12, 16, 22), 5, s -> 0.75 * (1 - s * 0.6),
                        (s, side) -> Draw.argb(heat * (1 - s * 0.5), 1, 0.3 + 0.3 * Math.sin(s * 22 - t * 6), 0.02));
            }
            if (wake > 0) for (int i = 0; i < pick(50, 100, 170, 260); i++) {
                double f = (t * 0.32 + i * 0.6180339) % 1, a = i * 2.39996, spread = 3 + (i % 9);
                double x = bx + Math.sin(a) * spread * f, z = bz + Math.cos(a) * spread * f;
                double y = top + f * (18 + i % 13) - f * f * 15;
                d.shard(x, y, z, 0.28 + (i % 4) * 0.1, t * 6 + i,
                        Draw.argb((1 - f) * wake, 1, 0.25 + (i % 5) * 0.12, 0.02));
            }
            if (wake > 0) for (int i = 0; i < pick(10, 18, 28, 40); i++) {
                double f = (t * 0.09 + i * 0.137) % 1;
                d.shard(bx + Math.sin(i * 2.4) * 4 + f * 6, top + 3 + f * 24, bz + Math.cos(i * 2.4) * 4,
                        1.5 + f * 3, t + i, Draw.argb(0.45 * (1 - f) * wake, 0.13, 0.09, 0.08));
            }
        });
    }

    private void ocean() {
        double cx = -48, cz = 38, half = 32;
        int n = pick(24, 36, 52, 70);
        double rise = tl.ramp(t, 2, 0.1, 0.5);
        solid(WHITE, d -> {
            for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
                int[][] c = {{i, j}, {i, j + 1}, {i + 1, j + 1}, {i + 1, j}};
                for (int[] p : c) {
                    double x = cx - half + 2 * half * p[0] / n, z = cz - half + 2 * half * p[1] / n;
                    double dist = Math.hypot(x - cx, z - cz);
                    double wave = 0.55 * Math.sin(x * 0.35 + t * 2.1) + 0.4 * Math.sin(z * 0.5 - t * 1.6)
                            + rise * 3.2 * Math.exp(-dist / 14) * (1.3 + Math.sin(dist * 0.55 - t * 4));
                    double foam = Timeline.smooth((wave - 1.2) / 3);
                    int color = Draw.mix(Draw.argb(1, 0.02, 0.17 + wave * 0.05, 0.36 + wave * 0.08), 0xFF000000 | FOAM, foam);
                    d.v(x, GROUND + 1.6 + wave, z, 0.5, 0.5, color);
                }
            }
        });
        if (rise > 0) glow(WHITE, d -> {
            for (int k = 0; k < 4; k++) {
                double a = k * Math.PI / 2;
                d.tube(s -> {
                    double turn = a + s * 7 + t * 2.5, r = 8 * (1 - s) + 1.6;
                    return v(cx + r * Math.sin(turn), GROUND + 2 + s * 28 * rise, cz + r * Math.cos(turn));
                }, 0, 1, pick(18, 26, 36, 48), 5, s -> 1.3 * (1 - s * 0.6),
                        (s, side) -> Draw.argb(0.55, 0.2 + 0.2 * Math.sin(s * 30 - t * 8), 0.55 + 0.1 * side % 0.3, 1));
            }
            for (int i = 0; i < pick(40, 90, 150, 240); i++) {
                double f = (t * 0.4 + i * 0.6180339) % 1, a = i * 2.39996 + t, r = 3 + i % 11;
                d.shard(cx + r * Math.sin(a), GROUND + 2 + f * 22 * rise, cz + r * Math.cos(a), 0.22, i,
                        Draw.alpha(FOAM, (1 - f) * 0.9));
            }
        });
    }

    // ---------------------------------------------------------------- sihir

    /** Satu aliran elemen: lapisan inti, selubung, dan butiran. */
    private void stream(Draw.Path path, double reveal, double power, double radius, int core, int edge, int taper) {
        if (reveal <= 0) return;
        int n = pick(28, 40, 56, 80), sides = pick(6, 8, 10, 14);
        // taper 1 = tipis di pangkal, -1 = tipis di ujung (dekat tangan, supaya wajah tidak tertutup).
        Draw.Along thin = s -> taper == 0 ? 1 : 0.1 + 0.9 * Timeline.smooth((taper > 0 ? s : 1 - s) * 2.6);
        glow(WHITE, d -> {
            d.tube(path, 0, reveal, n, sides, s -> thin.value(s) * radius * power * (0.8 + 0.3 * Math.sin(s * 34 - t * 11)),
                    (s, k) -> Draw.alpha(Draw.mix(core, edge, 0.5 + 0.5 * Math.sin(s * 25 - t * 9 + k * 1.9)), 0.95 * power));
            d.tube(path, 0, reveal, n, sides, s -> thin.value(s) * radius * power * (1.8 + 0.6 * Math.sin(s * 19 - t * 7)),
                    (s, k) -> Draw.alpha(edge, (0.2 + 0.1 * Math.sin(s * 40 - t * 13 + k)) * power));
            for (int i = 0; i < pick(30, 60, 110, 180); i++) {
                double s = (i * 0.6180339 + t * 0.35) % 1;
                if (s > reveal) continue;
                Vector3f p = path.at(s);
                double a = i * 2.39996 + t * 5 + s * 20, r = thin.value(s) * radius * (1.6 + (i % 5) * 0.35);
                d.shard(p.x + Math.cos(a) * r, p.y + Math.sin(a) * r, p.z + Math.sin(a * 0.7) * r,
                        thin.value(s) * (0.07 + radius * 0.12 * (i % 3)), a, Draw.alpha(i % 3 == 0 ? core : edge, 0.85 * power));
            }
        });
    }

    private void elements(Actor hero, Vector3f planet, double pr) {
        Vector3f left = hero.hand(true), right = hero.hand(false);
        // Melemah di adegan 4, pulih saat cahaya emas menyatu.
        double power = 1 - 0.4 * tl.ramp(t, 3, 0.3, 0.8) * (1 - tl.ramp(t, 5, 0.25, 0.6))
                + 0.5 * tl.ramp(t, 5, 0.55, 0.65);
        double flicker = after(3, 0.3) && !after(5, 0.25) ? 0.92 + 0.08 * Math.sin(t * 29) : 1;
        Vector3f hitL = v(planet.x + pr * 0.25, planet.y - pr * 0.25, planet.z - pr * 0.93);
        Vector3f hitR = v(planet.x - pr * 0.25, planet.y - pr * 0.25, planet.z - pr * 0.93);
        Vector3f crater = v(48, GROUND + 30, 42), sea = v(-42, GROUND + 4, 36);
        stream(s -> Draw.bezier(s, crater, v(44, 14, 30), v(18, 6, 14), left),
                tl.ramp(t, 1, 0.2, 0.6), power * flicker, 0.55, 0xFF000000 | ORANGE, 0xFF000000 | RED, -1);
        stream(s -> Draw.bezier(s, left, v(left.x + 1, left.y + 3, 14), v(16, 18, 36), hitL),
                tl.ramp(t, 1, 0.55, 0.9), power * flicker, 0.5, 0xFF000000 | ORANGE, 0xFF000000 | RED, 1);
        stream(s -> Draw.bezier(s, sea, v(-40, 6, 30), v(-18, 4, 14), right),
                tl.ramp(t, 2, 0.2, 0.6), power * flicker, 0.55, 0xFF000000 | FOAM, 0xFF000000 | BLUE, -1);
        stream(s -> Draw.bezier(s, right, v(right.x - 1, right.y + 3, 14), v(-16, 18, 36), hitR),
                tl.ramp(t, 2, 0.55, 0.9), power * flicker, 0.5, 0xFF000000 | FOAM, 0xFF000000 | BLUE, 1);
        glow(WHITE, d -> {
            double charge = tl.ramp(t, 0, 0.45, 0.8), gold = tl.ramp(t, 5, 0.2, 0.45);
            for (int side = 0; side < 2 && charge > 0; side++) {
                Vector3f h = side == 0 ? left : right;
                int color = Draw.mix(0xFF000000 | (side == 0 ? RED : BLUE), 0xFF000000 | GOLD, gold);
                d.sphere(h.x, h.y, h.z, 0.17 * charge, 10, 6, t * 3, false, (a, b, c, x, y, z) -> Draw.alpha(color, 0.75));
                for (int i = 0; i < pick(14, 24, 36, 56); i++) {
                    double f = (t * 0.9 + i * 0.6180339) % 1, a = i * 2.39996 + t * 3, r = (1 - f) * 1.3;
                    d.shard(h.x + Math.cos(a) * r, h.y + Math.sin(a * 1.3) * r, h.z + Math.sin(a) * r,
                            0.025 + 0.03 * f, a, Draw.alpha(color, f * charge));
                }
            }
            // Ledakan kecil di titik tumbuk.
            for (int side = 0; side < 2; side++) {
                if (!after(side + 1, 0.9)) continue;
                Vector3f h = side == 0 ? hitL : hitR;
                double f = (t * 1.3 + side * 0.5) % 1;
                d.sphere(h.x, h.y, h.z, 1.5 + f * 5, 14, 8, 0, false,
                        (a, b, c, x, y, z) -> Draw.alpha(0xFF000000 | GOLD, 0.45 * (1 - f)));
            }
        });
    }

    private void goldPower(Actor hero, Vector3f planet, double pr) {
        double gold = tl.ramp(t, 5, 0.22, 0.55), intensity = Cfg.get("aura");
        if (gold <= 0) return;
        Vector3f c = v(hero.x, hero.y + 1.1, hero.z);
        glow(WHITE, d -> {
            hero.flat(d, Draw.alpha(GOLD, 0.2 * gold * intensity), Draw.alpha(GOLD, 0.2 * gold * intensity),
                    Draw.alpha(GOLD, 0.12 * gold * intensity), 0.9 + 0.3 * Math.sin(t * 9));
            for (int i = 0; i < pick(60, 110, 180, 280); i++) {
                double f = (t * 0.45 + i * 0.6180339) % 1, a = i * 2.39996, r = 0.6 + (i % 7) * 0.25;
                d.shard(c.x + Math.cos(a + t) * r, c.y - 2 + f * 6, c.z + Math.sin(a + t) * r, 0.035, a + t * 4,
                        Draw.alpha(0xFF000000 | GOLD, gold * (1 - f)));
            }
            for (int w = 0; w < 3; w++) {
                double f = (t * 0.8 + w / 3.0) % 1, r = 0.8 + f * 9 * gold;
                d.tube(s -> v(c.x + Math.cos(s * 2 * Math.PI) * r, c.y - 0.9, c.z + Math.sin(s * 2 * Math.PI) * r),
                        0, 1, 40, 4, s -> 0.09, (s, k) -> Draw.alpha(0xFF000000 | GOLD, (1 - f) * gold));
            }
            Random rnd = new Random((long) (t * 14));
            for (int b = 0; b < pick(4, 7, 10, 14); b++) {
                Vector3f[] p = new Vector3f[6];
                p[0] = c;
                Vector3f dir = v(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).normalize();
                for (int i = 1; i < 6; i++)
                    p[i] = new Vector3f(dir).mul(i * 0.9f).add(c).add((float) rnd.nextGaussian() * 0.35f,
                            (float) rnd.nextGaussian() * 0.35f, (float) rnd.nextGaussian() * 0.35f);
                d.tube(s -> {
                    double u = Math.max(0, Math.min(0.999, s)) * 5;
                    int i = (int) u;
                    return new Vector3f(p[i]).lerp(p[i + 1], (float) (u - i));
                }, 0, 1, 10, 4, s -> 0.035, (s, k) -> Draw.alpha(0xFFFFF1B0, gold * (1 - s * 0.6)));
            }
        });
        double fire = tl.ramp(t, 5, 7.0 / 12, 0.72);
        if (fire <= 0) return;
        Vector3f from = hero.hand(true).add(hero.hand(false)).mul(0.5f);
        Vector3f hit = v(planet.x, planet.y - pr * 0.2, planet.z - pr * 0.97);
        stream(s -> new Vector3f(from).lerp(hit, (float) s), fire, 1, 1.9, 0xFFFFFFF0, 0xFF000000 | GOLD, 1);
        glow(WHITE, d -> {
            for (int w = 0; w < 3; w++) {
                double f = (t * 0.7 + w / 3.0) % 1;
                d.sphere(hit.x, hit.y, hit.z, 3 + f * 18, 24, 12, 0, false,
                        (a, b, cc, x, y, z) -> Draw.alpha(0xFF000000 | GOLD, 0.4 * (1 - f) * fire));
            }
        });
    }

    // ---------------------------------------------------------------- adegan akhir

    private void stars(double radius) {
        solid(WHITE, d -> d.sphere(cam[0], cam[1], cam[2], radius, 24, 12, 0, true,
                (nx, ny, nz, x, y, z) -> 0xFF02030A));
        glow(WHITE, d -> {
            Random r = new Random(3);
            for (int i = 0; i < pick(150, 300, 450, 700); i++) {
                Vector3f dir = v(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize().mul((float) radius - 2);
                d.shard(cam[0] + dir.x, cam[1] + dir.y, cam[2] + dir.z, 0.08 + r.nextDouble() * 0.12, 0,
                        Draw.argb(0.4 + r.nextDouble() * 0.6, 0.9, 0.93, 1));
            }
        });
    }

    private void space() {
        double apart = tl.ramp(t, 6, 0.18, 1.0), y = 180;
        double x = 16 + 11 * apart, r = 13;
        stars(85);
        planet("earth", -x, y, 0, r, t * 0.05);
        planet("earth_alt", x, y, 0, r, -t * 0.04);
        double a0 = -x + r * 0.96, a1 = x - r * 0.96;
        int[] colors = {0xFF000000 | RED, 0xFF000000 | BLUE, 0xFF000000 | GOLD};
        for (int i = 0; i < 3; i++) {
            double phase = i * 2 * Math.PI / 3;
            stream(s -> {
                double a = phase + s * 9 - t * 3, amp = 3.2 * Math.sin(Math.PI * s);
                return v(a0 + (a1 - a0) * s, y + Math.cos(a) * amp, Math.sin(a) * amp);
            }, 1, 1, 0.55, Draw.mix(colors[i], 0xFFFFFFFF, 0.4), colors[i], 0);
        }
        stream(s -> v(a0 + (a1 - a0) * s, y, 0), 1, 1, 1.25, 0xFFFFFFF0, 0xFF000000 | GOLD, 0);
        glow(WHITE, d -> {
            for (int k = 0; k < 3; k++) {
                double pulse = 1 + 0.15 * Math.sin(t * 8 + k), rad = (1.8 + k * 1.4) * pulse, al = 0.75 - k * 0.22;
                d.sphere(0, y, 0, rad, 24, 14, 0, false, (a, b, c, px, py, pz) -> Draw.alpha(0xFFFFDF70, al));
            }
            for (int w = 0; w < 3; w++) {
                double f = (t * 0.55 + w / 3.0) % 1, rad = 3 + f * 22;
                d.tube(s -> v(Math.cos(s * 2 * Math.PI) * rad * 0.35, y + Math.cos(s * 2 * Math.PI) * rad, Math.sin(s * 2 * Math.PI) * rad),
                        0, 1, 56, 5, s -> 0.22 * (1 - f) + 0.02, (s, k) -> Draw.alpha(0xFFFFE090, 1 - f));
            }
        });
    }

    private void fade() {
        double alpha = Math.max(0, 1 - t / 1.2);
        if (alpha > 0) black(alpha);
    }

    private void black(double alpha) {
        Vector3f c = v(cam[0], cam[1], cam[2]), f = v(cam[3] - cam[0], cam[4] - cam[1], cam[5] - cam[2]).normalize();
        Vector3f s = new Vector3f(f).cross(0, 1, 0).normalize(), u = new Vector3f(s).cross(f);
        Vector3f m = new Vector3f(f).mul(0.2f).add(c);
        int color = Draw.argb(alpha, 0, 0, 0);
        Consumer<Draw> quad = d -> d.quad(new Vector3f(m).sub(s).add(u), new Vector3f(m).sub(s).sub(u),
                new Vector3f(m).add(s).sub(u), new Vector3f(m).add(s).add(u), color);
        if (alpha >= 1) solid(WHITE, quad); else glow(WHITE, quad);
    }

    public void render() {
        if (t >= tl.end()) { black(1); return; }
        if (after(6, 0)) { space(); return; }

        double approach = tl.ramp(t, 0, 0, 1) * 6 + tl.ramp(t, 1, 0, 1) * 5 + tl.ramp(t, 2, 0, 1) * 5
                + tl.ramp(t, 3, 0, 1) * 6 + tl.ramp(t, 4, 0, 1) * 3;
        double pushed = tl.ramp(t, 5, 7.0 / 12, 1) * 20;
        double pr = 34;
        Vector3f planet = v(0, 26, 98 - approach + pushed);
        planet("earth_alt", planet.x, planet.y, planet.z, pr, t * 0.012);
        volcano();
        ocean();

        Actor hero = hero();
        solid(Skins.mc.texture(), d -> hero.skin(d, -1));
        face(hero);

        // Aura tipis merah (kiri) dan biru (kanan).
        double charge = tl.ramp(t, 0, 0.5, 0.9) * (1 - tl.ramp(t, 5, 0.2, 0.4));
        if (charge > 0) glow(WHITE, d -> {
            for (int i = 0; i < pick(30, 50, 80, 120); i++) {
                double f = (t * 0.6 + i * 0.6180339) % 1, a = i * 2.39996 + t;
                double x = Math.cos(a) * 0.75;
                d.shard(hero.x + x, hero.y + f * 2.3, hero.z + Math.sin(a) * 0.55, 0.022, a,
                        Draw.alpha(0xFF000000 | (x > 0 ? RED : BLUE), charge * (1 - f) * Cfg.get("aura")));
            }
        });

        if (after(3, 0.9)) {
            crowd();
            Actor g = girl();
            solid(Skins.girl.texture(), d -> g.skin(d, -1));
            fear(g);
        }
        elements(hero, planet, pr);
        goldPower(hero, planet, pr);
        fade();
    }
}
