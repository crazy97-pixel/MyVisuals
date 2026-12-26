package de.visuals;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/** Butterfly-Messer mit Tanto-Klinge. Die Farbe folgt der Flügelfarbe. */
public class Knife {
    private static final long DURATION = 1400;
    private static long start;
    private static int trick;

    // Zeit, freier Griff, Klinge, Handgelenk (Grad). Drei Tricks, die sich abwechseln.
    private static final float[][][] TRICKS = {
            { // Aufklappen, schließen, Rolle
                    {0.00f, 0, 0, 0}, {0.12f, -180, 0, -20}, {0.26f, -180, -180, 15}, {0.38f, -360, -180, 0},
                    {0.55f, -360, -180, 380}, {0.68f, -180, -180, 350}, {0.82f, -180, -360, 375}, {1.00f, -360, -360, 360}
            },
            { // Helikopter: zwei volle Drehungen
                    {0.00f, 0, 0, 0}, {0.15f, -180, 0, 120}, {0.35f, -360, -180, 360},
                    {0.60f, -360, -360, 600}, {0.80f, -540, -360, 700}, {1.00f, -720, -360, 720}
            },
            { // Doppelte Klappe rückwärts
                    {0.00f, 0, 0, 0}, {0.14f, -180, 180, -90}, {0.30f, 0, 360, -200}, {0.48f, -180, 360, -360},
                    {0.66f, -360, 540, -520}, {0.84f, -360, 720, -700}, {1.00f, -360, 720, -720}
            }
    };

    /** Wird beim Hauen aufgerufen; ein laufender Trick wird erst zu Ende gespielt. */
    public static void startTrick() {
        long now = Util.getMeasuringTimeMs();
        if (Config.Feature.KNIFE_SPIN.on && now - start >= DURATION) {
            start = now;
            trick = (trick + 1) % TRICKS.length;
        }
    }

    private static float[] pose() {
        float t = Math.min(1f, (Util.getMeasuringTimeMs() - start) / (float) DURATION);
        float[][] frames = TRICKS[trick];
        int i = 1;
        while (i < frames.length - 1 && t > frames[i][0]) i++;
        float[] a = frames[i - 1];
        float[] b = frames[i];
        float k = Math.max(0f, Math.min(1f, (t - a[0]) / (b[0] - a[0])));
        k = k * k * (3 - 2 * k);
        return new float[]{a[1] + (b[1] - a[1]) * k, a[2] + (b[2] - a[2]) * k, a[3] + (b[3] - a[3]) * k};
    }

    /** Ich-Ansicht */
    public static void render(MatrixStack m, OrderedRenderCommandQueue queue, float swing) {
        float hit = (float) Math.sin(Math.sqrt(swing) * Math.PI);
        m.push();
        m.translate(0.44f - hit * 0.14f, -0.27f + hit * 0.04f, -0.72f - hit * 0.1f);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-hit * 20f));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-22f));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(38f));
        // Arm, der das Messer hält
        rect(m, queue, -0.05f, -0.75f, 0.07f, -0.19f, 0.045f, 0xFFF0C4AC);
        m.scale(1.15f, 1.15f, 1.15f);
        draw(m, queue);
        m.pop();
    }

    /** Zeichnet das Messer mit dem Drehpunkt im Ursprung, Klinge nach +Y. */
    public static void draw(MatrixStack m, OrderedRenderCommandQueue queue) {
        float[] pose = pose();
        m.push();
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(pose[2]));

        handle(m, queue, -0.022f, 0f, -0.02f);
        handle(m, queue, 0.022f, pose[0], 0.02f);

        m.push();
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(pose[1]));
        blade(m, queue);
        m.pop();

        // Drehstifte
        rect(m, queue, -0.03f, -0.012f, -0.012f, 0.008f, 0.042f, 0xFF6B6B7A);
        rect(m, queue, 0.012f, -0.012f, 0.03f, 0.008f, 0.042f, 0xFF6B6B7A);
        m.pop();
    }

    // gezackte Klinge: Höhe, linke Kante, rechte Kante
    private static final float[][] BLADE = {
            {0.00f, -0.022f, 0.022f}, {0.05f, -0.026f, 0.026f}, {0.07f, -0.042f, 0.032f},
            {0.13f, -0.032f, 0.032f}, {0.25f, -0.032f, 0.036f}, {0.28f, -0.050f, 0.036f},
            {0.33f, -0.064f, 0.032f}, {0.38f, -0.032f, 0.028f}, {0.43f, 0.020f, 0.026f}
    };

    private static void blade(MatrixStack m, OrderedRenderCommandQueue queue) {
        int color = Config.color();
        for (int i = 0; i < BLADE.length - 1; i++) {
            float[] a = BLADE[i];
            float[] b = BLADE[i + 1];
            // am Griff fast weiß, zur Spitze hin die volle Farbe
            float f = Math.min(1f, a[0] / 0.3f);
            int core = mix(0xFFFFFF, color, f * 0.75f);
            prism(m, queue, 0.014f, 0xFF000000 | core, a[1], a[0], a[2], a[0], b[2], b[0], b[1], b[0]);
            // Leuchten in zwei Schichten
            glow(m, queue, 0.020f, 0.012f, 0x55000000 | color, a, b);
            glow(m, queue, 0.026f, 0.028f, 0x22000000 | color, a, b);
        }
        // Rille in der Mitte
        rect(m, queue, -0.006f, 0.09f, 0.002f, 0.24f, 0.0155f, 0xFF000000 | mix(color, 0x000000, 0.35f));
    }

    private static void glow(MatrixStack m, OrderedRenderCommandQueue queue, float depth, float grow, int color,
                             float[] a, float[] b) {
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f p = entry.getPositionMatrix();
            float[] q = {a[1] - grow, a[0], a[2] + grow, a[0], b[2] + grow, b[0], b[1] - grow, b[0]};
            quad(p, vc, color, q[0], q[1], depth, q[2], q[3], depth, q[4], q[5], depth, q[6], q[7], depth);
            quad(p, vc, color, q[6], q[7], -depth, q[4], q[5], -depth, q[2], q[3], -depth, q[0], q[1], -depth);
        });
    }

    private static void handle(MatrixStack m, OrderedRenderCommandQueue queue, float x, float angle, float z) {
        int body = 0xFF44434F;
        int light = 0xFF5C5B69;
        int hole = 0xFF0E0D12;
        m.push();
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
        m.translate(x, 0f, z);
        int parts = 9;
        for (int i = 0; i < parts; i++) {
            float a = i / (float) parts;
            float b = (i + 1) / (float) parts;
            float xa = bend(a), xb = bend(b);
            float ya = 0.012f - a * 0.33f, yb = 0.012f - b * 0.33f;
            prism(m, queue, 0.017f, body, xb - 0.02f, yb, xb + 0.02f, yb, xa + 0.02f, ya, xa - 0.02f, ya);
            prism(m, queue, 0.019f, light, xb - 0.007f, yb, xb + 0.007f, yb, xa + 0.007f, ya, xa - 0.007f, ya);
        }
        // Löcher
        for (float s : new float[]{0.12f, 0.22f, 0.78f, 0.90f}) {
            float cx = bend(s);
            float cy = 0.012f - s * 0.33f;
            rect(m, queue, cx - 0.008f, cy - 0.008f, cx + 0.008f, cy + 0.008f, 0.021f, hole);
        }
        m.pop();
    }

    // Griffe biegen sich zum Ende hin
    private static float bend(float s) {
        float k = Math.max(0f, s - 0.3f);
        return k * k * 0.19f;
    }

    private static int mix(int a, int b, float f) {
        int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return r << 16 | g << 8 | bl;
    }

    private static void rect(MatrixStack m, OrderedRenderCommandQueue queue, float x1, float y1,
                             float x2, float y2, float depth, int color) {
        prism(m, queue, depth, color, x1, y1, x2, y1, x2, y2, x1, y2);
    }

    // Viereck mit Dicke, Ecken gegen den Uhrzeigersinn
    private static void prism(MatrixStack m, OrderedRenderCommandQueue queue, float d, int color, float... c) {
        int side = shade(color, 0.6f);
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f p = entry.getPositionMatrix();
            quad(p, vc, color, c[0], c[1], d, c[2], c[3], d, c[4], c[5], d, c[6], c[7], d);
            quad(p, vc, side, c[6], c[7], -d, c[4], c[5], -d, c[2], c[3], -d, c[0], c[1], -d);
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
        return 0xFF000000 | r << 16 | g << 8 | b;
    }
}
