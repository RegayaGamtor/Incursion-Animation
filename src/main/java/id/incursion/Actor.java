package id.incursion;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Model pemain Minecraft (kepala, badan, lengan, kaki + lapisan kedua). */
public final class Actor {
    public double x, y, z, facing, scale = 1;
    public double headPitch, headYaw, lPitch, lYaw, rPitch, rYaw, legs;
    public boolean slim;

    public Matrix4f root() {
        return new Matrix4f().translate((float) x, (float) y, (float) z).rotateY((float) facing).scale((float) scale / 16f);
    }

    private Matrix4f joint(double px, double py, double yaw, double pitch) {
        return root().translate((float) px, (float) py, 0).rotateY((float) yaw).rotateX((float) pitch);
    }

    private double shoulder() { return slim ? 5.5 : 6; }

    public Matrix4f head() { return joint(0, 24, headYaw, headPitch); }

    /** left = true untuk tangan kiri karakter. */
    public Vector3f hand(boolean left) {
        return joint(left ? shoulder() : -shoulder(), 22, left ? lYaw : rYaw, left ? lPitch : rPitch)
                .transformPosition(new Vector3f(0, -11, 0));
    }

    /** Skin asli (tekstur 64x64). */
    public void skin(Draw d, int tint) {
        double aw = slim ? 3 : 4, s = shoulder();
        d.m.set(head());
        d.box(-4, 0, -4, 8, 8, 8, 0, 0, 0, tint);
        d.box(-4, 0, -4, 8, 8, 8, 32, 0, 0.5, tint);
        d.m.set(root());
        d.box(-4, 12, -2, 8, 12, 4, 16, 16, 0, tint);
        d.box(-4, 12, -2, 8, 12, 4, 16, 32, 0.25, tint);
        d.m.set(joint(s, 22, lYaw, lPitch));
        d.box(-aw / 2, -10, -2, aw, 12, 4, 32, 48, 0, tint);
        d.box(-aw / 2, -10, -2, aw, 12, 4, 48, 48, 0.25, tint);
        d.m.set(joint(-s, 22, rYaw, rPitch));
        d.box(-aw / 2, -10, -2, aw, 12, 4, 40, 16, 0, tint);
        d.box(-aw / 2, -10, -2, aw, 12, 4, 40, 32, 0.25, tint);
        d.m.set(joint(2, 12, 0, legs));
        d.box(-2, -12, -2, 4, 12, 4, 16, 48, 0, tint);
        d.box(-2, -12, -2, 4, 12, 4, 0, 48, 0.25, tint);
        d.m.set(joint(-2, 12, 0, -legs));
        d.box(-2, -12, -2, 4, 12, 4, 0, 16, 0, tint);
        d.box(-2, -12, -2, 4, 12, 4, 0, 32, 0.25, tint);
        d.m.identity();
    }

    /** Versi warna polos: figuran (warga) dan outline aura. */
    public void flat(Draw d, int shirt, int pants, int skin, double grow) {
        double s = shoulder();
        d.m.set(head());
        d.box(-4, 0, -4, 8, 8, 8, -1, 0, grow, skin);
        d.m.set(root());
        d.box(-4, 12, -2, 8, 12, 4, -1, 0, grow, shirt);
        d.m.set(joint(s, 22, lYaw, lPitch));
        d.box(-2, -10, -2, 4, 12, 4, -1, 0, grow, shirt);
        d.m.set(joint(-s, 22, rYaw, rPitch));
        d.box(-2, -10, -2, 4, 12, 4, -1, 0, grow, shirt);
        d.m.set(joint(2, 12, 0, legs));
        d.box(-2, -12, -2, 4, 12, 4, -1, 0, grow, pants);
        d.m.set(joint(-2, 12, 0, -legs));
        d.box(-2, -12, -2, 4, 12, 4, -1, 0, grow, pants);
        d.m.identity();
    }
}
