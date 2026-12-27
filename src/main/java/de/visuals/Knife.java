package de.visuals;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/** Karambit mit Sichelklinge, Fingerring und leuchtendem Kern. */
public class Knife {
    private static final int SILVER = 0xFFD9DEE8;
    private static final int BRIGHT = 0xFFF6F8FF;
    private static final int NAVY = 0xFF141A30;
    private static final int BLACK = 0xFF0B0C12;
    private static long start;
    private static int trick = -1;

    // Zeit, x, y, z, Drehung X, Drehung Y, Drehung Z (um den Fingerring)
    private static final float[][][] TRICKS = {
            { // 1: doppelter Ring-Spin
                    {0f, 0, 0, 0, 0, 0, 0}, {0.8f, 0, 0.03f, 0, 0, 0, -760}, {1f, 0, 0, 0, 0, 0, -720}
            },
            { // 2: Rückhand-Griff und zurück
                    {0f, 0, 0, 0, 0, 0, 0}, {0.25f, -0.08f, 0.02f, -0.1f, 0, 0, 195},
                    {0.6f, -0.12f, 0.02f, -0.15f, -20, 0, 180}, {1f, 0, 0, 0, 0, 0, 360}
            },
            { // 3: Wurf in die Luft mit Salto
                    {0f, 0, 0, 0, 0, 0, 0}, {0.25f, -0.08f, 0.22f, 0, 180, 0, -180},
                    {0.5f, -0.12f, 0.34f, 0, 360, 0, -360}, {0.78f, -0.06f, 0.18f, 0, 540, 0, -600},
                    {1f, 0, 0, 0, 720, 0, -720}
            },
            { // 4: zwei schnelle Schnitte
                    {0f, 0, 0, 0, 0, 0, 0}, {0.2f, 0.08f, 0.12f, 0, -20, 0, -70},
                    {0.42f, -0.5f, -0.08f, -0.12f, -40, 0, 100}, {0.58f, -0.42f, 0.18f, -0.08f, -20, 180, 40},
                    {0.8f, 0.05f, -0.1f, -0.1f, -40, 360, -80}, {1f, 0, 0, 0, 0, 360, 0}
            },
            { // 5: flacher Propeller
                    {0f, 0, 0, 0, 0, 0, 0}, {0.18f, -0.16f, 0.1f, -0.08f, -75, 0, -120},
                    {0.82f, -0.16f, 0.1f, -0.08f, -75, 0, -1320}, {1f, 0, 0, 0, 0, 0, -1440}
            }
    };

    private static float duration() {
        float base = trick == 2 || trick == 4 ? 1100f : 800f;
        return base / Config.Setting.ANIM_SPEED.value;
    }

    /** Wird beim Hauen aufgerufen; die Animationen wechseln sich ab. */
    public static void startTrick() {
        long now = Util.getMeasuringTimeMs();
        if (Config.Feature.KNIFE_SPIN.on && (trick < 0 || now - start >= duration())) {
            start = now;
            trick = (trick + 1) % TRICKS.length;
        }
    }

    /** Ich-Ansicht */
    public static void render(MatrixStack m, OrderedRenderCommandQueue queue) {
        m.push();
        m.translate(0.44f, -0.26f, -0.74f);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-18f));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(24f));
        // Arm, der das Messer hält
        bar(m, queue, 0.06f, -0.75f, 0.13f, 0.005f, -0.01f, 0.095f, 0.035f, 0xFFF0C4AC);
        draw(m, queue);
        m.pop();
    }

    /** Messer mit laufender Animation; Drehpunkt ist der Fingerring. */
    public static void draw(MatrixStack m, OrderedRenderCommandQueue queue) {
        float size = Config.Setting.KNIFE_SIZE.value;
        m.push();
        float t = trick < 0 ? 1f : (Util.getMeasuringTimeMs() - start) / duration();
        if (Config.Feature.KNIFE_SPIN.on && t < 1f) {
            float[][] frames = TRICKS[trick];
            int i = 1;
            while (i < frames.length - 1 && t > frames[i][0]) i++;
            float[] a = frames[i - 1];
            float[] b = frames[i];
            float k = Math.max(0f, Math.min(1f, (t - a[0]) / (b[0] - a[0])));
            k = k * k * (3 - 2 * k);
            float[] v = new float[7];
            for (int n = 1; n < 7; n++) v[n] = a[n] + (b[n] - a[n]) * k;
            m.translate(v[1], v[2], v[3]);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(v[4]));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(v[5]));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(v[6]));
            m.scale(size, size, size);
            trail(m, queue, (float) Math.sin(Math.PI * t));
        } else {
            m.scale(size, size, size);
        }
        model(m, queue);
        m.pop();
    }

    // leuchtende Spur beim Drehen
    private static void trail(MatrixStack m, OrderedRenderCommandQueue queue, float strength) {
        int color = Config.color();
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f p = entry.getPositionMatrix();
            for (int i = 0; i < 18; i++) {
                double a = Math.toRadians(80 + i * 9);
                double b = Math.toRadians(80 + (i + 1) * 9);
                int c = (int) (160 * strength * (1f - i / 18f)) << 24 | color;
                quad(p, vc, c,
                        (float) Math.cos(a) * 0.22f, (float) Math.sin(a) * 0.22f, 0f,
                        (float) Math.cos(a) * 0.41f, (float) Math.sin(a) * 0.41f, 0f,
                        (float) Math.cos(b) * 0.41f, (float) Math.sin(b) * 0.41f, 0f,
                        (float) Math.cos(b) * 0.22f, (float) Math.sin(b) * 0.22f, 0f);
            }
        });
    }

    // Außenkante und Innenkante der Sichel, vom Ring bis zur Spitze
    private static final float[][] SHAPE = {
            {-0.040f, 0.035f, 0.030f, 0.038f},
            {-0.050f, 0.090f, 0.022f, 0.090f},
            {-0.078f, 0.150f, 0.028f, 0.135f},
            {-0.092f, 0.210f, 0.038f, 0.185f},
            {-0.080f, 0.285f, 0.038f, 0.232f},
            {-0.042f, 0.352f, 0.046f, 0.270f},
            {0.022f, 0.398f, 0.070f, 0.296f},
            {0.098f, 0.405f, 0.110f, 0.310f},
            {0.180f, 0.378f, 0.154f, 0.304f},
            {0.262f, 0.288f, 0.258f, 0.286f}
    };

    /** Das reine Modell. */
    public static void model(MatrixStack m, OrderedRenderCommandQueue queue) {
        int accent = 0xFF000000 | Config.color();
        int soft = 0x50000000 | Config.color();

        for (int i = 0; i < SHAPE.length - 1; i++) {
            boolean blade = i >= 3;
            strip(m, queue, i, 0f, 0.24f, 0.020f, SILVER);
            strip(m, queue, i, 0.24f, 0.70f, 0.017f, NAVY);
            strip(m, queue, i, 0.70f, 1f, blade ? 0.009f : 0.018f, blade ? BRIGHT : SILVER);
            // Leuchtlinien
            strip(m, queue, i, 0.45f, 0.53f, 0.022f, accent);
            strip(m, queue, i, 0.37f, 0.61f, 0.0225f, soft);
            if (blade) strip(m, queue, i, 1f, 1.14f, 0.006f, soft);
        }

        // Kern
        ring(m, queue, -0.022f, 0.19f, 0.043f, 0.064f, 0.026f, BLACK);
        ring(m, queue, -0.022f, 0.19f, 0.046f, 0.056f, 0.029f, accent);
        ring(m, queue, -0.022f, 0.19f, 0.000f, 0.030f, 0.030f, accent);
        ring(m, queue, -0.022f, 0.19f, 0.000f, 0.015f, 0.033f, BRIGHT);
        ring(m, queue, -0.022f, 0.19f, 0.030f, 0.074f, 0.028f, soft);
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + Math.PI / 4;
            float c = (float) Math.cos(a), s = (float) Math.sin(a);
            bar(m, queue, -0.022f + c * 0.052f, 0.19f + s * 0.052f, 0.012f,
                    -0.022f + c * 0.085f, 0.19f + s * 0.085f, 0.004f, 0.027f, accent);
        }

        // Fingerring
        ring(m, queue, 0f, 0f, 0.033f, 0.058f, 0.022f, BLACK);
        ring(m, queue, 0f, 0f, 0.058f, 0.068f, 0.020f, SILVER);
        ring(m, queue, 0f, 0f, 0.030f, 0.035f, 0.023f, accent);
        ring(m, queue, 0f, 0f, 0.068f, 0.082f, 0.008f, soft);
    }

    // ein Streifen der Sichel zwischen zwei Anteilen von außen (0) nach innen (1)
    private static void strip(MatrixStack m, OrderedRenderCommandQueue queue, int i, float from, float to,
                              float depth, int color) {
        float[] a = SHAPE[i];
        float[] b = SHAPE[i + 1];
        solid(m, queue, depth, color, new float[]{
                a[0] + (a[2] - a[0]) * from, a[1] + (a[3] - a[1]) * from,
                a[0] + (a[2] - a[0]) * to, a[1] + (a[3] - a[1]) * to,
                b[0] + (b[2] - b[0]) * to, b[1] + (b[3] - b[1]) * to,
                b[0] + (b[2] - b[0]) * from, b[1] + (b[3] - b[1]) * from
        });
    }

    private static void ring(MatrixStack m, OrderedRenderCommandQueue queue, float x, float y, float inner,
                             float outer, float depth, int color) {
        for (int i = 0; i < 20; i++) {
            double a = i * Math.PI * 2 / 20;
            double b = (i + 1) * Math.PI * 2 / 20;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float cb = (float) Math.cos(b), sb = (float) Math.sin(b);
            solid(m, queue, depth, color, new float[]{
                    x + ca * inner, y + sa * inner, x + ca * outer, y + sa * outer,
                    x + cb * outer, y + sb * outer, x + cb * inner, y + sb * inner
            });
        }
    }

    // Balken von (x1,y1) nach (x2,y2)
    private static void bar(MatrixStack m, OrderedRenderCommandQueue queue, float x1, float y1, float w1,
                            float x2, float y2, float w2, float depth, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        float nx = dy / len / 2, ny = -dx / len / 2;
        solid(m, queue, depth, color, new float[]{
                x1 - nx * w1, y1 - ny * w1, x1 + nx * w1, y1 + ny * w1,
                x2 + nx * w2, y2 + ny * w2, x2 - nx * w2, y2 - ny * w2
        });
    }

    // Viereck mit Dicke
    private static void solid(MatrixStack m, OrderedRenderCommandQueue queue, float depth, int color, float[] c) {
        float d = depth * Config.Setting.KNIFE_THICK.value;
        int alpha = color & 0xFF000000;
        int side = alpha | shade(color, 0.6f);
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f p = entry.getPositionMatrix();
            quad(p, vc, color, c[0], c[1], d, c[2], c[3], d, c[4], c[5], d, c[6], c[7], d);
            quad(p, vc, color, c[6], c[7], -d, c[4], c[5], -d, c[2], c[3], -d, c[0], c[1], -d);
            if (alpha != 0xFF000000) return;
            for (int i = 0; i < 4; i++) {
                int j = (i + 1) % 4;
                quad(p, vc, side, c[i * 2], c[i * 2 + 1], -d, c[j * 2], c[j * 2 + 1], -d,
                        c[j * 2], c[j * 2 + 1], d, c[i * 2], c[i * 2 + 1], d);
            }
        });
    }

    private static void quad(Matrix4f p, VertexConsumer vc, int c, float... v) {
        for (int i = 0; i < 12; i += 3) vc.vertex(p, v[i], v[i + 1], v[i + 2]).color(c);
    }

    private static int shade(int c, float f) {
        int r = (int) (((c >> 16) & 255) * f);
        int g = (int) (((c >> 8) & 255) * f);
        int b = (int) ((c & 255) * f);
        return r << 16 | g << 8 | b;
    }
}
