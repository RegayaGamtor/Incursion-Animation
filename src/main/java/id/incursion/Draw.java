package id.incursion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Pembuat geometri 3D. */
public final class Draw {
    private final PoseStack.Pose pose;
    private final VertexConsumer out;
    private final Vector3f tmp = new Vector3f();
    public final Matrix4f m = new Matrix4f();

    public Draw(PoseStack.Pose pose, VertexConsumer out) { this.pose = pose; this.out = out; }

    public static int argb(double a, double r, double g, double b) {
        return c(a) << 24 | c(r) << 16 | c(g) << 8 | c(b);
    }

    private static int c(double v) { return (int) (Math.max(0, Math.min(1, v)) * 255); }

    public static int alpha(int rgb, double a) { return c(a) << 24 | rgb & 0xFFFFFF; }

    public static int mix(int x, int y, double f) {
        int r = 0;
        for (int s = 0; s < 32; s += 8) {
            double p = (x >>> s) & 255, q = (y >>> s) & 255;
            r |= ((int) (p + (q - p) * Math.max(0, Math.min(1, f)))) << s;
        }
        return r;
    }

    public void v(double x, double y, double z, double u, double vv, int color) {
        m.transformPosition((float) x, (float) y, (float) z, tmp);
        out.addVertex(pose, tmp.x, tmp.y, tmp.z).setColor(color).setUv((float) u, (float) vv)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(0xF000F0).setNormal(0, 1, 0);
    }

    public void v(Vector3f p, int color) { v(p.x, p.y, p.z, 0.5, 0.5, color); }

    public void quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, int color) {
        v(a, color); v(b, color); v(c, color); v(d, color);
    }

    /** Persegi menghadap +z. */
    public void rect(double x0, double y0, double x1, double y1, double z, int color) {
        v(x0, y1, z, 0.5, 0.5, color); v(x0, y0, z, 0.5, 0.5, color);
        v(x1, y0, z, 0.5, 0.5, color); v(x1, y1, z, 0.5, 0.5, color);
    }

    /** Kotak dengan UV skin Minecraft 64x64. u<0 berarti warna polos. */
    public void box(double x0, double y0, double z0, double w, double h, double d, int u, int vv, double grow, int color) {
        double x1 = x0 + w + grow, y1 = y0 + h + grow, z1 = z0 + d + grow;
        x0 -= grow; y0 -= grow; z0 -= grow;
        face(u + d, vv + d, w, h, color, u, x0, y1, z1, x0, y0, z1, x1, y0, z1, x1, y1, z1);
        face(u + 2 * d + w, vv + d, w, h, color, u, x1, y1, z0, x1, y0, z0, x0, y0, z0, x0, y1, z0);
        face(u, vv + d, d, h, color, u, x0, y1, z0, x0, y0, z0, x0, y0, z1, x0, y1, z1);
        face(u + d + w, vv + d, d, h, color, u, x1, y1, z1, x1, y0, z1, x1, y0, z0, x1, y1, z0);
        face(u + d, vv, w, d, color, u, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        face(u + d + w, vv, w, d, color, u, x0, y0, z1, x0, y0, z0, x1, y0, z0, x1, y0, z1);
    }

    private void face(double u, double vv, double w, double h, int color, int base, double... p) {
        double u0 = u / 64, v0 = vv / 64, u1 = (u + w) / 64, v1 = (vv + h) / 64;
        if (base < 0) { u0 = u1 = v0 = v1 = 0.5; }
        v(p[0], p[1], p[2], u0, v0, color); v(p[3], p[4], p[5], u0, v1, color);
        v(p[6], p[7], p[8], u1, v1, color); v(p[9], p[10], p[11], u1, v0, color);
    }

    public interface Shade { int color(float nx, float ny, float nz, double x, double y, double z); }

    public void sphere(double cx, double cy, double cz, double r, int lon, int lat, double spin, boolean inside, Shade s) {
        for (int i = 0; i < lon; i++) for (int j = 0; j < lat; j++) {
            int[][] corner = {{i, j + 1}, {i, j}, {i + 1, j}, {i + 1, j + 1}};
            for (int k = 0; k < 4; k++) {
                int[] c = corner[inside ? 3 - k : k];
                double a = c[0] * 2 * Math.PI / lon + spin, b = c[1] * Math.PI / lat - Math.PI / 2;
                float nx = (float) (Math.cos(b) * Math.sin(a)), ny = (float) Math.sin(b), nz = (float) (Math.cos(b) * Math.cos(a));
                double x = cx + r * nx, y = cy + r * ny, z = cz + r * nz;
                v(x, y, z, (double) c[0] / lon, 1 - (double) c[1] / lat, s.color(nx, ny, nz, x, y, z));
            }
        }
    }

    public interface Path { Vector3f at(double s); }
    public interface Along { double value(double s); }
    public interface Tint { int color(double s, int side); }

    /** Tabung 3D mengikuti lintasan, untuk aliran api, air, dan cahaya. */
    public void tube(Path path, double from, double to, int n, int sides, Along radius, Tint tint) {
        if (to - from <= 0.001) return;
        Vector3f[] prev = null;
        double ps = from;
        for (int i = 0; i <= n; i++) {
            double s = from + (to - from) * i / n;
            Vector3f p = path.at(s);
            Vector3f t = path.at(s + 0.01).sub(path.at(s - 0.01)).normalize();
            Vector3f side = new Vector3f(t).cross(Math.abs(t.y) > 0.95 ? 1 : 0, Math.abs(t.y) > 0.95 ? 0 : 1, 0).normalize();
            Vector3f up = new Vector3f(side).cross(t);
            Vector3f[] ring = new Vector3f[sides + 1];
            float r = (float) radius.value(s);
            for (int k = 0; k <= sides; k++) {
                double a = k * 2 * Math.PI / sides;
                ring[k] = new Vector3f(p).add(new Vector3f(side).mul((float) Math.cos(a) * r))
                        .add(new Vector3f(up).mul((float) Math.sin(a) * r));
            }
            if (prev != null) for (int k = 0; k < sides; k++) {
                v(prev[k], tint.color(ps, k)); v(ring[k], tint.color(s, k));
                v(ring[k + 1], tint.color(s, k + 1)); v(prev[k + 1], tint.color(ps, k + 1));
            }
            prev = ring;
            ps = s;
        }
    }

    /** Partikel 3D (oktahedron berputar), bukan sprite datar. */
    public void shard(double x, double y, double z, double size, double spin, int color) {
        float c = (float) (Math.cos(spin) * size), s = (float) (Math.sin(spin) * size), h = (float) (size * 1.4);
        Vector3f o = new Vector3f((float) x, (float) y, (float) z);
        Vector3f[] ring = {new Vector3f(o).add(c, 0, s), new Vector3f(o).add(-s, 0, c),
                new Vector3f(o).add(-c, 0, -s), new Vector3f(o).add(s, 0, -c)};
        Vector3f top = new Vector3f(o).add(0, h, 0), bot = new Vector3f(o).add(0, -h, 0);
        for (int i = 0; i < 4; i++) {
            Vector3f a = ring[i], b = ring[(i + 1) % 4];
            quad(top, b, a, a, color);
            quad(bot, a, b, b, color);
        }
    }

    public static Vector3f bezier(double s, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
        float t = (float) s, u = 1 - t;
        return new Vector3f(a).mul(u * u * u).add(new Vector3f(b).mul(3 * u * u * t))
                .add(new Vector3f(c).mul(3 * u * t * t)).add(new Vector3f(d).mul(t * t * t));
    }
}
