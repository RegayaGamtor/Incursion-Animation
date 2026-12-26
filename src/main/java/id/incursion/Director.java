package id.incursion;

/** Kamera sinematik. Koordinat lokal: +x = kiri karakter, +y = atas, +z = arah planet. */
public final class Director {
    // adegan, pecahan, posisi xyz, target xyz, potong(1)
    private static final double[][] K = {
        {0, 0.00, 14, 4, -22, 0, 10, 30}, {0, 0.25, 11, 4, -16, 0, 8, 22}, {0, 0.45, 2.5, 2.2, 5, 0, 1.6, 0},
        {0, 0.62, 0.2, 1.75, 1.6, 0, 1.68, 0}, {0, 0.85, 0.3, 1.75, 1.8, 0, 1.68, 0},
        {1, 0.12, 8, 3, 1, 0, 1.5, 0}, {1, 0.50, -9, 5, -13, 22, -4, 25}, {1, 0.85, -16, 10, -22, 16, 6, 35},
        {2, 0.12, -8, 3, 1, 0, 1.5, 0}, {2, 0.50, 9, 5, -13, -22, -8, 25}, {2, 0.85, 16, 10, -22, -14, 6, 35},
        {3, 0.15, 0, 6, -24, 0, 14, 60}, {3, 0.50, 0, 4, -12, 0, 8, 40}, {3, 0.65, 1.0, 2.0, 2.8, 0, 1.6, 0},
        {3, 0.95, 1.2, 1.9, 2.5, 0, 1.6, 0},
        {4, 0.10, 6, 8, -20, 0, 5, 20}, {4, 0.32, 4, -30, 18, 0, -39, 30}, {4, 0.50, 1.2, -38, 26.5, 0, -38.5, 30},
        {4, 0.62, 0.2, -38.2, 28.2, 0, -38.3, 30}, {4, 0.74, 0.1, -38.2, 28.4, 0, -38.3, 30},
        {4, 0.86, 1.5, 2.5, 3.5, 0, 1.6, 0},
        {5, 0.00, 0.3, 1.8, 2.1, 0, 1.7, 0}, {5, 0.32, 0.2, 1.75, 1.6, 0, 1.68, 0}, {5, 0.48, 4, 2, 6, 0, 1.2, 0},
        {5, 0.58, 12, 3, -8, 0, 5, 15}, {5, 0.75, 20, 8, -30, 0, 18, 50}, {5, 1.00, 34, 14, -38, 0, 22, 55},
        {6, 0.00, 0, 184, -34, 0, 180, 0, 1}, {6, 1.00, 0, 186, -56, 0, 180, 0},
    };

    /** Mengembalikan {px,py,pz,tx,ty,tz}. */
    public static double[] sample(Timeline tl, double t, boolean shake) {
        int i = 0;
        while (i + 1 < K.length && time(tl, K[i + 1]) <= t) i++;
        double[] a = K[i], b = i + 1 < K.length ? K[i + 1] : a;
        double u = 0;
        if (b != a && !(b.length > 8)) u = Timeline.smooth((t - time(tl, a)) / (time(tl, b) - time(tl, a)));
        double[] out = new double[6];
        for (int k = 0; k < 6; k++) out[k] = a[k + 2] + (b[k + 2] - a[k + 2]) * u;
        if (shake) {
            double s = 0;
            for (double hit : new double[] {tl.at(3, 0.25), tl.at(3, 0.6), tl.release(), tl.at(6, 0)})
                if (t >= hit) s = Math.max(s, Math.exp(-(t - hit) * 1.8));
            out[3] += Math.sin(t * 47) * s * 0.5;
            out[4] += Math.sin(t * 59) * s * 0.5;
        }
        return out;
    }

    private static double time(Timeline tl, double[] k) { return tl.at((int) k[0], k[1]); }
}
