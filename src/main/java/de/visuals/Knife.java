package de.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Karambit: Modell, Griff in der Hand und Animationen. Der Ursprung ist der Fingerring. */
public class Knife {
    // Sichel: Rücken (außen) und Schneide (innen), vom Griff bis zur Spitze
    private static final float[][] SPINE = {
            {0.030f, 0.205f}, {0.043f, 0.258f}, {0.042f, 0.318f}, {0.022f, 0.376f}, {-0.020f, 0.421f},
            {-0.080f, 0.443f}, {-0.146f, 0.431f}, {-0.202f, 0.389f}, {-0.236f, 0.320f}
    };
    private static final float[][] EDGE = {
            {-0.030f, 0.205f}, {-0.022f, 0.242f}, {-0.023f, 0.280f}, {-0.037f, 0.313f}, {-0.063f, 0.336f},
            {-0.098f, 0.349f}, {-0.141f, 0.349f}, {-0.190f, 0.339f}, {-0.236f, 0.320f}
    };

    // Zeit, Hand x, y, z, Drehung X, Y, Z, Dreh um den Ring
    private static final float[][][] TRICKS = {
            { // 1: doppelter Ring-Spin
                    {0f, 0, 0, 0, 0, 0, 0, 0}, {0.15f, -0.04f, 0.21f, -0.06f, 0, 0, 0, 0},
                    {0.8f, -0.04f, 0.23f, -0.06f, 0, 0, 0, -720}, {1f, 0, 0, 0, 0, 0, 0, -720}
            },
            { // 2: Schnitt von rechts nach links
                    {0f, 0, 0, 0, 0, 0, 0, 0}, {0.2f, 0.06f, 0.08f, 0, 0, 10, -22, 0},
                    {0.45f, -0.30f, 0.02f, -0.14f, -12, -28, 20, 0}, {0.62f, -0.33f, -0.01f, -0.12f, -10, -32, 26, 0},
                    {1f, 0, 0, 0, 0, 0, 0, 0}
            },
            { // 3: Haken nach oben
                    {0f, 0, 0, 0, 0, 0, 0, 0}, {0.22f, 0.04f, -0.08f, 0, 15, 0, -25, 0},
                    {0.5f, -0.18f, 0.20f, -0.16f, -30, 0, 8, 0}, {0.66f, -0.19f, 0.22f, -0.15f, -34, 0, 10, 0},
                    {1f, 0, 0, 0, 0, 0, 0, 0}
            },
            { // 4: Umgreifen, Stoß, zurückdrehen
                    {0f, 0, 0, 0, 0, 0, 0, 0}, {0.22f, -0.06f, 0.29f, -0.05f, 0, 0, 0, -180},
                    {0.42f, -0.12f, 0.29f, -0.20f, -25, 0, 10, -180}, {0.58f, -0.06f, 0.29f, -0.05f, 0, 0, 0, -180},
                    {0.82f, -0.02f, 0.22f, -0.03f, 0, 0, 0, -360}, {1f, 0, 0, 0, 0, 0, 0, -360}
            },
            { // 5: Stich mit Spin
                    {0f, 0, 0, 0, 0, 0, 0, 0}, {0.22f, -0.17f, 0.10f, -0.22f, -50, 0, 15, 0},
                    {0.38f, -0.05f, 0.09f, -0.04f, -10, 0, 0, 0}, {0.86f, -0.04f, 0.21f, -0.05f, 0, 0, 0, -360},
                    {1f, 0, 0, 0, 0, 0, 0, -360}
            }
    };
    private static final float[] LENGTH = {850, 620, 700, 950, 900};

    private static long start;
    private static int trick = -1;

    /** Messer anzeigen? Mit "Nur mit Schwert" nur, wenn ein Schwert in der Hand ist. */
    public static boolean visible() {
        var player = MinecraftClient.getInstance().player;
        if (!Config.Feature.KNIFE.on || player == null) return false;
        return !Config.Feature.SWORD_ONLY.on || player.getMainHandStack().isIn(ItemTags.SWORDS);
    }

    /** Wird beim Hauen aufgerufen; die Animationen wechseln sich ab. */
    public static void startTrick() {
        if (Config.Feature.KNIFE_SPIN.on && progress() >= 1f) {
            start = Util.getMeasuringTimeMs();
            trick = (trick + 1) % TRICKS.length;
        }
    }

    /** Fortschritt der laufenden Animation von 0 bis 1; 1 heißt: keine. */
    public static float progress() {
        if (trick < 0 || !Config.Feature.KNIFE_SPIN.on) return 1f;
        float t = (Util.getMeasuringTimeMs() - start) / (LENGTH[trick] / Config.Setting.ANIM_SPEED.value);
        return Math.min(1f, t);
    }

    public static int trickNumber() {
        return trick;
    }

    private static float[] pose(float t) {
        float[] v = new float[7];
        if (t >= 1f || trick < 0) return v;
        float[][] frames = TRICKS[trick];
        int i = 1;
        while (i < frames.length - 1 && t > frames[i][0]) i++;
        float[] a = frames[i - 1];
        float[] b = frames[i];
        float k = Math.max(0f, Math.min(1f, (t - a[0]) / (b[0] - a[0])));
        k = k * k * (3 - 2 * k);
        for (int n = 0; n < 7; n++) v[n] = a[n + 1] + (b[n + 1] - a[n + 1]) * k;
        return v;
    }

    // 0 = Messer liegt in der Faust, 1 = Hand ist offen (Messer dreht sich um den Zeigefinger)
    private static float openness(float spin) {
        float away = Math.abs(((spin % 360f) + 540f) % 360f - 180f);
        return Math.min(1f, away / 45f);
    }

    private static void applyHand(MatrixStack m, float[] v) {
        m.translate(v[0], v[1], v[2]);
        m.translate(0.02f, 0.10f, 0f);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(v[3]));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(v[4]));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(v[5]));
        m.translate(-0.02f, -0.10f, 0f);
    }

    private static void applyKnife(MatrixStack m, float[] v, float size) {
        // Messer mit Ring drehen um den Finger, die anderen um die Mitte vom Griff
        boolean ring = Config.knifeHasRing();
        float pivot = ring ? 0f : 0.105f * size;
        m.translate(0f, pivot, (ring ? 0.065f : 0.045f) * openness(v[6]));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(v[6]));
        m.translate(0f, -pivot, 0f);
        m.scale(size, size, size);
    }

    /** Ich-Ansicht */
    public static void render(MatrixStack m, OrderedRenderCommandQueue queue, int light) {
        float t = progress();
        float[] v = pose(t);
        float size = Config.Setting.KNIFE_SIZE.value;
        m.push();
        m.translate(0.40f, -0.31f, -0.72f);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-10f));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(14f));
        if (t < 1f) trail(m, queue, t, size);
        applyHand(m, v);
        Arm3d.draw(m, queue, light, size, openness(v[6]));
        applyKnife(m, v, size);
        model(m, queue);
        m.pop();
    }

    /** F5-Ansicht: der Ursprung ist die Mitte der Faust, das Messer verlässt sie nie. */
    public static void held(MatrixStack m, OrderedRenderCommandQueue queue) {
        float[] v = pose(progress());
        float size = Config.Setting.KNIFE_SIZE.value;
        m.push();
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(v[6] + v[5] * 0.4f));
        m.translate(0f, -0.11f * size, 0f);
        m.scale(size, size, size);
        model(m, queue);
        m.pop();
    }

    // Schweif, der genau der Klinge folgt
    private static void trail(MatrixStack m, OrderedRenderCommandQueue queue, float t, float size) {
        int steps = 12;
        Vector3f[] tip = new Vector3f[steps];
        Vector3f[] back = new Vector3f[steps];
        MatrixStack s = new MatrixStack();
        for (int i = 0; i < steps; i++) {
            float[] v = pose(Math.max(0f, t - i * 0.022f));
            s.push();
            applyHand(s, v);
            applyKnife(s, v, size);
            Matrix4f p = s.peek().getPositionMatrix();
            float[] r = TRAIL[Config.knifeType];
            tip[i] = p.transformPosition(r[0], r[1], 0f, new Vector3f());
            back[i] = p.transformPosition(r[2], r[3], 0f, new Vector3f());
            s.pop();
        }
        Mesh mesh = new Mesh();
        int rgb = Config.color();
        for (int i = 0; i + 1 < steps; i++) {
            float speed = Math.min(1f, tip[i].distance(tip[i + 1]) * 16f);
            int a = (int) (150 * speed * (1f - i / (float) steps)) << 24 | rgb;
            int b = (int) (150 * speed * (1f - (i + 1) / (float) steps)) << 24 | rgb;
            mesh.face(new float[]{
                    tip[i].x, tip[i].y, tip[i].z, back[i].x, back[i].y, back[i].z,
                    back[i + 1].x, back[i + 1].y, back[i + 1].z, tip[i + 1].x, tip[i + 1].y, tip[i + 1].z
            }, new float[12], new int[]{a, a & 0x30FFFFFF, b & 0x30FFFFFF, b}, -1f);
        }
        mesh.submit(m, queue);
    }

    // ---------------------------------------------------------------- Modell

    // Spitze und Mitte der Klinge je Messer: x, y, x, y
    private static final float[][] TRAIL = {
            {-0.236f, 0.320f, -0.020f, 0.380f}, {0.026f, 0.520f, 0f, 0.320f}, {0f, 0.500f, 0f, 0.300f},
            {0f, 0.570f, 0f, 0.340f}, {0.090f, 0.730f, 0.020f, 0.400f}
    };

    private static Mesh cached;
    private static Mesh handleLeft;
    private static Mesh handleRight;
    private static int cachedColor;
    private static int cachedType;
    private static float cachedThick;

    public static void model(MatrixStack m, OrderedRenderCommandQueue queue) {
        int color = Config.color();
        int type = Config.knifeType;
        float thick = Config.Setting.KNIFE_THICK.value;
        if (cached == null || cachedColor != color || cachedThick != thick || cachedType != type) {
            cached = switch (type) {
                case 1 -> Blades.butterflyBlade(color, thick);
                case 2 -> Blades.kunai(color, thick);
                case 3 -> Blades.dagger(color, thick);
                case 4 -> Blades.katana(color, thick);
                default -> build(color, thick);
            };
            handleLeft = type == 1 ? Blades.butterflyHandle(color, thick, -1) : null;
            handleRight = type == 1 ? Blades.butterflyHandle(color, thick, 1) : null;
            cachedColor = color;
            cachedThick = thick;
            cachedType = type;
        }
        cached.submit(m, queue);
        if (type == 1) {
            // Butterfly: beim Hauen schwingt ein Griff einmal ganz herum
            float t = progress();
            float swing = t < 1f ? -360f * t * t * (3 - 2 * t) : 0f;
            handleLeft.submit(m, queue);
            m.push();
            m.translate(0f, 0.198f, 0.004f);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(swing));
            m.translate(0f, -0.198f, 0f);
            handleRight.submit(m, queue);
            m.pop();
        }
    }

    private static Mesh build(int rgb, float thick) {
        Mesh mesh = new Mesh();
        blade(mesh, rgb, thick);
        handle(mesh, rgb, thick);
        ring(mesh, rgb, thick);
        return mesh;
    }

    private static void handle(Mesh mesh, int rgb, float thick) {
        // Parierstück, Griff, Hals
        tube(mesh, 0.186f, 0.214f, 2, 0f, 0.040f, 0.002f, 0.022f * thick, f -> 0xFF8F98AC, 1.3f);
        tube(mesh, 0.040f, 0.188f, 24, 0.006f, 0.026f, 0.004f, 0.018f * thick,
                f -> f > 0.1f && f < 0.9f && (int) (f * 15) % 2 == 0 ? 0xFF10121A : 0xFF2A2F3E, 0.35f);
        tube(mesh, 0.040f, 0.050f, 1, 0f, 0.029f, 0f, 0.0195f * thick, f -> 0xFF000000 | rgb, 1f);
        tube(mesh, 0.176f, 0.187f, 1, 0f, 0.031f, 0f, 0.0198f * thick, f -> 0xFF000000 | rgb, 1f);
        tube(mesh, 0.028f, 0.042f, 1, 0f, 0.017f, 0f, 0.013f * thick, f -> 0xFF8F98AC, 1.2f);

        // Schrauben
        for (float y : new float[]{0.074f, 0.152f}) {
            float x = 0.006f * (float) Math.sin(Math.PI * (y - 0.040f) / 0.148f);
            for (int side = -1; side <= 1; side += 2) {
                float z = side * (0.018f * thick + 0.0012f);
                disc(mesh, x, y, z, 0.0095f, 0xFFC3CADA, 1.5f);
                disc(mesh, x, y, z + side * 0.0004f, 0.0042f, 0xFF000000 | rgb, -1f);
            }
        }
    }

    static void ring(Mesh mesh, int rgb, float thick) {
        float depth = (float) Math.sqrt(thick);
        torus(mesh, 0.041f, 0.0115f, depth, 0xFFAEB6C8, 1.6f);
        torus(mesh, 0.0298f, 0.0024f, depth, 0xFF000000 | rgb, -1f);
    }

    private static void blade(Mesh mesh, int rgb, float thick) {
        int n = 36;
        float[][] s = new float[n + 1][];
        float[][] d = new float[n + 1][];
        float[][] dir = new float[n + 1][];
        float[] half = new float[n + 1];
        for (int j = 0; j <= n; j++) {
            float u = j / (float) n;
            s[j] = curve(SPINE, u);
            float[] e = curve(EDGE, u);
            d[j] = new float[]{e[0] - s[j][0], e[1] - s[j][1]};
            float len = (float) Math.hypot(d[j][0], d[j][1]);
            dir[j] = len > 0.002f ? new float[]{d[j][0] / len, d[j][1] / len} : dir[j - 1];
            half[j] = 0.0125f * thick * (1f - 0.6f * u * u * u);
        }
        for (int j = 0; j < n; j++) {
            float u = j / (float) n, v = (j + 1) / (float) n;
            for (int side = -1; side <= 1; side += 2) {
                // Klingenfläche, leicht gewölbt, Farbverlauf zur Spitze
                for (float[] band : new float[][]{{0f, 0.26f}, {0.26f, 0.52f}}) {
                    float a = band[0], b = band[1];
                    mesh.face(corners(s, d, half, j, a, b, side, 1f, 1f),
                            new float[]{
                                    dir[j][0] * (a - 0.26f), dir[j][1] * (a - 0.26f), side * 0.55f,
                                    dir[j + 1][0] * (a - 0.26f), dir[j + 1][1] * (a - 0.26f), side * 0.55f,
                                    dir[j + 1][0] * (b - 0.26f), dir[j + 1][1] * (b - 0.26f), side * 0.55f,
                                    dir[j][0] * (b - 0.26f), dir[j][1] * (b - 0.26f), side * 0.55f
                            },
                            new int[]{steel(rgb, u, a), steel(rgb, v, a), steel(rgb, v, b), steel(rgb, u, b)}, 0.9f);
                }
                // Schliffkante
                mesh.quad(corners(s, d, half, j, 0.52f, 0.56f, side, 1f, 1f), 0xFFF1F3FA, 0f, 0f, side, 1.4f);
                // Schneide: Schräge bis auf null
                float width = (float) Math.hypot(d[j][0], d[j][1]) * 0.44f;
                float nx = dir[j][0] * half[j], ny = dir[j][1] * half[j], nz = side * Math.max(0.004f, width);
                mesh.face(corners(s, d, half, j, 0.56f, 1f, side, 1f, 0f),
                        new float[]{nx, ny, nz, nx, ny, nz, nx, ny, nz, nx, ny, nz},
                        new int[]{0xFF9AA3B6, 0xFF9AA3B6, 0xFFF4F7FF, 0xFFF4F7FF}, 1.5f);
                // Hohlkehle mit Leuchtlinie
                if (u >= 0.08f && v <= 0.76f) {
                    float ku = (float) Math.sin(Math.PI * (u - 0.08f) / 0.68f);
                    float kv = (float) Math.sin(Math.PI * (v - 0.08f) / 0.68f);
                    mesh.quad(groove(s, d, half, j, 0.10f * ku, 0.10f * kv, side, 0.0005f),
                            0xFF0C0E16, 0f, 0f, side, 0.4f);
                    mesh.glow(groove(s, d, half, j, 0.022f * ku, 0.022f * kv, side, 0.001f), 0xFF000000 | rgb);
                }
            }
            // Klingenrücken
            mesh.quad(new float[]{
                    s[j][0], s[j][1], half[j], s[j + 1][0], s[j + 1][1], half[j + 1],
                    s[j + 1][0], s[j + 1][1], -half[j + 1], s[j][0], s[j][1], -half[j]
            }, 0xFF4A5266, -dir[j][0], -dir[j][1], 0f, 1f);
        }
        // Riffelung am Rücken
        for (int i = 0; i < 4; i++) {
            int j = 2 + i * 2;
            float ox = -dir[j][0] * 0.008f, oy = -dir[j][1] * 0.008f;
            for (int side = -1; side <= 1; side += 2) {
                float z = side * half[j] * 0.8f;
                mesh.quad(new float[]{
                        s[j][0], s[j][1], z, s[j][0] + ox, s[j][1] + oy, z,
                        s[j + 1][0] + ox * 0.3f, s[j + 1][1] + oy * 0.3f, z, s[j + 1][0], s[j + 1][1], z
                }, 0xFF5B647A, 0f, 0f, side, 1f);
            }
        }
    }

    private static int steel(int rgb, float u, float w) {
        int base = Mesh.mix(0x6A748C, Mesh.mix(rgb, 0x241A50, 0.12f), (u - 0.05f) / 0.6f);
        float brush = 1f - w * 0.25f + 0.07f * (float) Math.sin(u * 83 + w * 29);
        return 0xFF000000 | Mesh.mix(0x000000, base, Math.min(1f, brush));
    }

    // Streifen der Sichel zwischen den Anteilen a und b (0 = Rücken, 1 = Schneide)
    private static float[] corners(float[][] s, float[][] d, float[] half, int j, float a, float b, int side,
                                   float za, float zb) {
        int k = j + 1;
        return new float[]{
                s[j][0] + d[j][0] * a, s[j][1] + d[j][1] * a, side * half[j] * za,
                s[k][0] + d[k][0] * a, s[k][1] + d[k][1] * a, side * half[k] * za,
                s[k][0] + d[k][0] * b, s[k][1] + d[k][1] * b, side * half[k] * zb,
                s[j][0] + d[j][0] * b, s[j][1] + d[j][1] * b, side * half[j] * zb
        };
    }

    private static float[] groove(float[][] s, float[][] d, float[] half, int j, float wj, float wk, int side,
                                  float lift) {
        int k = j + 1;
        float c = 0.24f;
        return new float[]{
                s[j][0] + d[j][0] * (c - wj), s[j][1] + d[j][1] * (c - wj), side * (half[j] + lift),
                s[k][0] + d[k][0] * (c - wk), s[k][1] + d[k][1] * (c - wk), side * (half[k] + lift),
                s[k][0] + d[k][0] * (c + wk), s[k][1] + d[k][1] * (c + wk), side * (half[k] + lift),
                s[j][0] + d[j][0] * (c + wj), s[j][1] + d[j][1] * (c + wj), side * (half[j] + lift)
        };
    }

    private static float[] curve(float[][] p, float u) {
        float f = u * (p.length - 1);
        int i = Math.min((int) f, p.length - 2);
        float t = f - i;
        float[] a = p[Math.max(i - 1, 0)], b = p[i], c = p[i + 1], d = p[Math.min(i + 2, p.length - 1)];
        float[] r = new float[2];
        for (int k = 0; k < 2; k++) {
            r[k] = 0.5f * (2 * b[k] + (c[k] - a[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t
                    + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * t * t * t);
        }
        return r;
    }

    private interface Paint {
        int at(float f);
    }

    // abgerundeter Stab entlang der Griffachse
    private static void tube(Mesh mesh, float y0, float y1, int parts, float bend, float halfWidth, float bulge,
                             float halfDepth, Paint paint, float shine) {
        int sides = 16;
        for (int i = 0; i < parts; i++) {
            float f = i / (float) parts, g = (i + 1) / (float) parts;
            int color = paint.at((f + g) / 2);
            for (int k = 0; k < sides; k++) {
                float[] a = profile(k, sides), b = profile(k + 1, sides);
                float[] v = new float[12];
                float[] n = new float[12];
                float[][] corner = {a, b, b, a};
                float[] along = {f, f, g, g};
                for (int c = 0; c < 4; c++) {
                    float wave = (float) Math.sin(Math.PI * along[c]);
                    float w = halfWidth + bulge * wave;
                    v[c * 3] = bend * wave + corner[c][0] * w;
                    v[c * 3 + 1] = y0 + (y1 - y0) * along[c];
                    v[c * 3 + 2] = corner[c][1] * halfDepth;
                    n[c * 3] = corner[c][2] / w;
                    n[c * 3 + 2] = corner[c][3] / halfDepth;
                }
                mesh.face(v, n, new int[]{color, color, color, color}, shine);
            }
        }
    }

    // Querschnitt: x, z, Normale x, Normale z (leicht eckig)
    private static float[] profile(int k, int sides) {
        double a = k * Math.PI * 2 / sides;
        double c = Math.cos(a), s = Math.sin(a);
        return new float[]{
                (float) (Math.signum(c) * Math.pow(Math.abs(c), 0.6)),
                (float) (Math.signum(s) * Math.pow(Math.abs(s), 0.6)),
                (float) (Math.signum(c) * Math.pow(Math.abs(c), 1.4)),
                (float) (Math.signum(s) * Math.pow(Math.abs(s), 1.4))
        };
    }

    private static void torus(Mesh mesh, float radius, float tube, float depth, int color, float shine) {
        int around = 32, sides = 12;
        for (int i = 0; i < around; i++) {
            for (int k = 0; k < sides; k++) {
                float[] v = new float[12];
                float[] n = new float[12];
                int[][] corner = {{i, k}, {i + 1, k}, {i + 1, k + 1}, {i, k + 1}};
                for (int c = 0; c < 4; c++) {
                    double a = corner[c][0] * Math.PI * 2 / around;
                    double b = corner[c][1] * Math.PI * 2 / sides;
                    double r = radius + tube * Math.cos(b);
                    v[c * 3] = (float) (r * Math.cos(a));
                    v[c * 3 + 1] = (float) (r * Math.sin(a));
                    v[c * 3 + 2] = (float) (tube * Math.sin(b) * depth);
                    n[c * 3] = (float) (Math.cos(b) * Math.cos(a));
                    n[c * 3 + 1] = (float) (Math.cos(b) * Math.sin(a));
                    n[c * 3 + 2] = (float) Math.sin(b);
                }
                mesh.face(v, n, new int[]{color, color, color, color}, shine);
            }
        }
    }

    private static void disc(Mesh mesh, float x, float y, float z, float radius, int color, float shine) {
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6, b = (i + 1) * Math.PI / 6;
            mesh.quad(new float[]{
                    x, y, z, x, y, z,
                    x + (float) Math.cos(a) * radius, y + (float) Math.sin(a) * radius, z,
                    x + (float) Math.cos(b) * radius, y + (float) Math.sin(b) * radius, z
            }, color, 0f, 0f, Math.signum(z), shine);
        }
    }
}
