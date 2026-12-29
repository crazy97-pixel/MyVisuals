package de.visuals;

/** Die weiteren Messer. Griff von y = 0.04 bis 0.19, Klinge darüber (wie beim Karambit). */
public class Blades {
    private static final int STEEL = 0xFFAEB6C8;
    private static final int BRIGHT = 0xFFF2F5FF;
    private static final int DARK = 0xFF151822;

    // Zeilen: Höhe y, linker Rand x, rechter Rand x. Grat in der Mitte, Schneiden laufen auf null aus.
    private static void blade(Mesh m, float[][] rows, float thick, float ridge, int flat, int edge) {
        for (int i = 0; i + 1 < rows.length; i++) {
            float[] a = rows[i], b = rows[i + 1];
            float ma = a[1] + (a[2] - a[1]) * ridge, mb = b[1] + (b[2] - b[1]) * ridge;
            float ta = 0.011f * thick * (i + 1 == rows.length ? 0.4f : 1f);
            float tb = 0.011f * thick * (i + 2 == rows.length ? 0f : 1f);
            for (int side = -1; side <= 1; side += 2) {
                half(m, a[1], a[0], ma, ta, b[1], b[0], mb, tb, side, -1, flat, edge);
                half(m, a[2], a[0], ma, ta, b[2], b[0], mb, tb, side, 1, flat, edge);
            }
        }
    }

    private static void half(Mesh m, float xa, float ya, float ma, float ta, float xb, float yb, float mb, float tb,
                             int side, int dir, int flat, int edge) {
        float nx = dir * 0.011f, nz = side * Math.max(0.008f, Math.abs(xa - ma));
        m.face(new float[]{ma, ya, side * ta, mb, yb, side * tb, xb, yb, 0f, xa, ya, 0f},
                new float[]{0, 0, side, 0, 0, side, nx, 0, nz, nx, 0, nz},
                new int[]{flat, flat, edge, edge}, 1.3f);
    }

    // abgerundeter Griff aus Ringen, abwechselnd gefärbt
    private static void grip(Mesh m, float y0, float y1, float w, float d, int parts, int c1, int c2, float shine) {
        int sides = 14;
        for (int i = 0; i < parts; i++) {
            float a = y0 + (y1 - y0) * i / parts, b = y0 + (y1 - y0) * (i + 1) / parts;
            int c = i % 2 == 0 ? c1 : c2;
            for (int k = 0; k < sides; k++) {
                double p = k * Math.PI * 2 / sides, q = (k + 1) * Math.PI * 2 / sides;
                float px = (float) Math.cos(p), pz = (float) Math.sin(p);
                float qx = (float) Math.cos(q), qz = (float) Math.sin(q);
                m.face(new float[]{px * w, a, pz * d, qx * w, a, qz * d, qx * w, b, qz * d, px * w, b, pz * d},
                        new float[]{px, 0, pz, qx, 0, qz, qx, 0, qz, px, 0, pz},
                        new int[]{c, c, c, c}, shine);
            }
        }
    }

    // flacher Quader
    static void box(Mesh m, float x0, float y0, float x1, float y1, float d, int color, float shine) {
        for (int side = -1; side <= 1; side += 2) {
            m.quad(new float[]{x0, y0, side * d, x1, y0, side * d, x1, y1, side * d, x0, y1, side * d},
                    color, 0, 0, side, shine);
        }
        m.quad(new float[]{x0, y0, -d, x0, y0, d, x0, y1, d, x0, y1, -d}, color, -1, 0, 0, shine);
        m.quad(new float[]{x1, y0, -d, x1, y0, d, x1, y1, d, x1, y1, -d}, color, 1, 0, 0, shine);
        m.quad(new float[]{x0, y1, -d, x1, y1, -d, x1, y1, d, x0, y1, d}, color, 0, 1, 0, shine);
        m.quad(new float[]{x0, y0, -d, x1, y0, -d, x1, y0, d, x0, y0, d}, color, 0, -1, 0, shine);
    }

    private static int tint(int rgb, float toDark) {
        return 0xFF000000 | Mesh.mix(rgb, 0x10121C, toDark);
    }

    static Mesh kunai(int rgb, float t) {
        Mesh m = new Mesh();
        blade(m, new float[][]{{0.205f, -0.016f, 0.016f}, {0.245f, -0.045f, 0.045f}, {0.285f, -0.068f, 0.068f},
                {0.36f, -0.047f, 0.047f}, {0.43f, -0.025f, 0.025f}, {0.50f, 0f, 0f}},
                t * 1.3f, 0.5f, 0xFF3A4156, BRIGHT);
        for (int side = -1; side <= 1; side += 2) {
            float z = side * (0.0145f * t + 0.0008f);
            m.glow(new float[]{-0.003f, 0.22f, z, 0.003f, 0.22f, z, 0.001f, 0.45f, z, -0.001f, 0.45f, z},
                    0xFF000000 | rgb);
        }
        grip(m, 0.188f, 0.21f, 0.022f, 0.018f * t, 1, STEEL, STEEL, 1.2f);
        grip(m, 0.046f, 0.19f, 0.019f, 0.017f * t, 11, DARK, tint(rgb, 0.45f), 0.25f);
        Knife.ring(m, rgb, t);
        return m;
    }

    static Mesh dagger(int rgb, float t) {
        Mesh m = new Mesh();
        blade(m, new float[][]{{0.21f, -0.034f, 0.034f}, {0.27f, -0.029f, 0.029f}, {0.40f, -0.036f, 0.036f},
                {0.49f, -0.027f, 0.027f}, {0.57f, 0f, 0f}}, t, 0.5f, 0xFF8A93A8, BRIGHT);
        for (int side = -1; side <= 1; side += 2) {
            float z = side * (0.011f * t + 0.0008f);
            m.glow(new float[]{-0.004f, 0.22f, z, 0.004f, 0.22f, z, 0.002f, 0.44f, z, -0.002f, 0.44f, z},
                    0xFF000000 | rgb);
        }
        // Parierstange mit Edelstein
        box(m, -0.082f, 0.190f, 0.082f, 0.212f, 0.016f * t, STEEL, 1.3f);
        for (int side = -1; side <= 1; side += 2) {
            box(m, side * 0.092f - 0.012f, 0.188f, side * 0.092f + 0.012f, 0.222f, 0.014f * t, tint(rgb, 0f), 1.6f);
        }
        box(m, -0.013f, 0.188f, 0.013f, 0.215f, 0.019f * t, tint(rgb, 0f), 1.6f);
        grip(m, 0.035f, 0.19f, 0.021f, 0.018f * t, 9, 0xFF3B2A22, 0xFF241813, 0.2f);
        grip(m, 0.012f, 0.036f, 0.030f, 0.022f * t, 1, STEEL, STEEL, 1.4f);
        grip(m, -0.004f, 0.012f, 0.018f, 0.015f * t, 1, tint(rgb, 0f), tint(rgb, 0f), 1.4f);
        return m;
    }

    static Mesh katana(int rgb, float t) {
        Mesh m = new Mesh();
        int n = 16;
        float[][] rows = new float[n + 1][];
        for (int i = 0; i <= n; i++) {
            float u = i / (float) n;
            float bend = 0.085f * u * u;
            float w = u > 0.88f ? 0.022f * (1f - (u - 0.88f) / 0.12f) : 0.024f - 0.002f * u;
            rows[i] = new float[]{0.21f + 0.52f * u, bend - w, bend + (u > 0.88f ? w * 0.6f : w)};
        }
        blade(m, rows, t * 0.8f, 0.68f, 0xFF5A6278, BRIGHT);
        // Leuchtende Härtelinie
        for (int i = 0; i < n - 1; i++) {
            float[] a = rows[i], b = rows[i + 1];
            float xa = a[1] + (a[2] - a[1]) * 0.34f, xb = b[1] + (b[2] - b[1]) * 0.34f;
            float wa = i % 2 == 0 ? 0.0025f : 0.001f, wb = i % 2 == 0 ? 0.001f : 0.0025f;
            for (int side = -1; side <= 1; side += 2) {
                float z = side * (0.0075f * t);
                m.glow(new float[]{xa - wa, a[0], z, xa + wa, a[0], z, xb + wb, b[0], z, xb - wb, b[0], z},
                        0xC0000000 | rgb);
            }
        }
        // Stichblatt
        grip(m, 0.186f, 0.198f, 0.058f, 0.046f, 1, DARK, DARK, 1.2f);
        grip(m, 0.198f, 0.214f, 0.018f, 0.014f * t, 1, 0xFFD9B45A, 0xFFD9B45A, 1.5f);
        cap(m, 0.198f, 0.058f, 0.046f, 0xFF2A2F3E, 1);
        cap(m, 0.186f, 0.058f, 0.046f, 0xFF2A2F3E, -1);
        // Griff mit Rauten-Wicklung
        grip(m, -0.02f, 0.186f, 0.019f, 0.016f * t, 1, 0xFFE8E4D8, 0xFFE8E4D8, 0.2f);
        for (int i = 0; i < 6; i++) {
            float y = -0.012f + i * 0.033f;
            for (int side = -1; side <= 1; side += 2) {
                float z = side * (0.016f * t + 0.001f);
                int c = tint(rgb, 0.6f);
                m.quad(new float[]{-0.019f, y, z, -0.019f, y + 0.012f, z, 0.019f, y + 0.033f, z, 0.019f, y + 0.021f, z},
                        c, 0, 0, side, 0.2f);
                m.quad(new float[]{0.019f, y, z, 0.019f, y + 0.012f, z, -0.019f, y + 0.033f, z, -0.019f, y + 0.021f, z},
                        c, 0, 0, side, 0.2f);
            }
        }
        grip(m, -0.036f, -0.02f, 0.022f, 0.018f * t, 1, DARK, DARK, 1f);
        return m;
    }

    private static void cap(Mesh m, float y, float w, float d, int color, int up) {
        for (int k = 0; k < 16; k++) {
            double p = k * Math.PI / 8, q = (k + 1) * Math.PI / 8;
            m.quad(new float[]{0, y, 0, 0, y, 0, (float) Math.cos(p) * w, y, (float) Math.sin(p) * d,
                    (float) Math.cos(q) * w, y, (float) Math.sin(q) * d}, color, 0, up, 0, 1f);
        }
    }

    static Mesh butterflyBlade(int rgb, float t) {
        Mesh m = new Mesh();
        blade(m, new float[][]{{0.20f, -0.022f, 0.022f}, {0.24f, -0.030f, 0.026f}, {0.31f, -0.030f, 0.030f},
                {0.40f, -0.034f, 0.030f}, {0.46f, -0.016f, 0.030f}, {0.52f, 0.026f, 0.028f}},
                t * 0.8f, 0.6f, tint(rgb, 0.35f), BRIGHT);
        for (int side = -1; side <= 1; side += 2) {
            float z = side * (0.0088f * t + 0.0008f);
            for (int i = 0; i < 3; i++) {
                float y = 0.255f + i * 0.05f;
                m.glow(new float[]{-0.008f, y, z, 0.006f, y + 0.012f, z, 0.006f, y + 0.038f, z, -0.008f, y + 0.026f, z},
                        DARK);
            }
        }
        return m;
    }

    /** Eine Griffhälfte; side -1 links, 1 rechts. Der Drehpunkt ist (0, 0.198). */
    static Mesh butterflyHandle(int rgb, float t, int side) {
        Mesh m = new Mesh();
        float x0 = side < 0 ? -0.031f : 0.004f, x1 = side < 0 ? -0.004f : 0.031f;
        float d = 0.015f * t;
        box(m, x0, 0.005f, x1, 0.208f, d, 0xFF8992A8, 1.3f);
        for (int z = -1; z <= 1; z += 2) {
            float zz = z * (d + 0.0008f);
            for (int i = 0; i < 4; i++) {
                float y = 0.028f + i * 0.04f;
                m.quad(new float[]{x0 + 0.007f, y, zz, x1 - 0.007f, y, zz, x1 - 0.007f, y + 0.026f, zz,
                        x0 + 0.007f, y + 0.026f, zz}, tint(rgb, 0.55f), 0, 0, z, 0.3f);
            }
            float cx = (x0 + x1) / 2;
            m.glow(new float[]{cx - 0.006f, 0.188f, zz, cx + 0.006f, 0.188f, zz, cx + 0.006f, 0.200f, zz,
                    cx - 0.006f, 0.200f, zz}, 0xFF000000 | rgb);
        }
        box(m, x0, -0.008f, x1, 0.005f, d, tint(rgb, 0f), 1.2f);
        return m;
    }
}
