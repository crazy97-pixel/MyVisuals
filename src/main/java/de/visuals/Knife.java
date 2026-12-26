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
    private static final long DURATION = 900;
    private static long start;

    // Zeit, freier Griff, Klinge, Handgelenk (Grad). Der gehaltene Griff bleibt in der Hand.
    private static final float[][] FRAMES = {
            {0.00f, 0, 0, 0},
            {0.14f, -180, 0, -15},    // freier Griff klappt auf
            {0.30f, -180, -180, 10},  // Klinge fällt in den Griff
            {0.44f, -360, -180, 0},   // geschlossen
            {0.58f, -360, -180, 55},  // Handgelenk rollt
            {0.70f, -180, -180, -10}, // wieder aufschwingen
            {0.85f, -180, -360, 15},  // Klinge schwingt raus
            {1.00f, -360, -360, 0}    // offen
    };

    /** Wird beim Hauen aufgerufen; ein laufender Trick wird erst zu Ende gespielt. */
    public static void startTrick() {
        long now = Util.getMeasuringTimeMs();
        if (Config.Feature.KNIFE_SPIN.on && now - start >= DURATION) start = now;
    }

    private static float[] pose() {
        float t = Math.min(1f, (Util.getMeasuringTimeMs() - start) / (float) DURATION);
        int i = 1;
        while (i < FRAMES.length - 1 && t > FRAMES[i][0]) i++;
        float[] a = FRAMES[i - 1];
        float[] b = FRAMES[i];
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

        handle(m, queue, -0.014f, 0f, -0.013f);
        handle(m, queue, 0.014f, pose[0], 0.013f);

        m.push();
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(pose[1]));
        blade(m, queue);
        m.pop();

        // zwei Drehstifte
        rect(m, queue, -0.022f, -0.009f, -0.006f, 0.007f, 0.026f, 0xFF000000 | Config.color());
        rect(m, queue, 0.006f, -0.009f, 0.022f, 0.007f, 0.026f, 0xFF000000 | Config.color());
        m.pop();
    }

    private static void blade(MatrixStack m, OrderedRenderCommandQueue queue) {
        int steel = 0xFF45454F;
        int edge = 0xFF9A98A8;
        int accent = 0xFF000000 | Config.color();
        // Ansatz
        prism(m, queue, 0.006f, steel, -0.026f, 0.0f, 0.026f, 0.0f, 0.022f, 0.05f, -0.022f, 0.05f);
        // Wellenschliff
        prism(m, queue, 0.006f, steel, -0.022f, 0.05f, 0.010f, 0.05f, 0.010f, 0.13f, -0.022f, 0.13f);
        for (int i = 0; i < 5; i++) {
            float y = 0.05f + i * 0.016f;
            prism(m, queue, 0.005f, edge, 0.010f, y, 0.024f, y + 0.012f, 0.010f, y + 0.016f, 0.010f, y + 0.008f);
        }
        // Klinge und Schneide
        prism(m, queue, 0.006f, steel, -0.022f, 0.13f, 0.012f, 0.13f, 0.014f, 0.28f, -0.022f, 0.29f);
        prism(m, queue, 0.004f, edge, 0.012f, 0.13f, 0.028f, 0.14f, 0.030f, 0.29f, 0.014f, 0.28f);
        // schräge Tanto-Spitze
        prism(m, queue, 0.004f, edge, -0.022f, 0.29f, 0.014f, 0.28f, 0.030f, 0.29f, -0.020f, 0.38f);
        // Farbstreifen
        prism(m, queue, 0.0068f, accent, -0.014f, 0.14f, -0.004f, 0.14f, -0.004f, 0.25f, -0.014f, 0.23f);
    }

    private static void handle(MatrixStack m, OrderedRenderCommandQueue queue, float x, float angle, float z) {
        int accent = 0xFF000000 | Config.color();
        int dark = 0xFF000000 | Config.darkColor();
        int black = 0xFF1E1D24;
        int gray = 0xFF77757F;
        m.push();
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
        m.translate(x, 0f, z);
        rect(m, queue, -0.013f, -0.31f, 0.013f, 0.012f, 0.008f, black);

        // Tarnmuster aus schrägen Flecken
        int[] camo = {dark, gray, accent, dark, accent, gray, dark};
        for (int i = 0; i < camo.length; i++) {
            float y = -0.285f + i * 0.037f;
            float tilt = (i % 2 == 0) ? 0.016f : -0.012f;
            float left = (i % 3 == 0) ? -0.013f : -0.008f;
            float right = (i % 3 == 1) ? 0.013f : 0.007f;
            prism(m, queue, 0.0092f, camo[i], left, y, right, y + tilt,
                    right, y + tilt + 0.02f, left, y + 0.026f);
        }
        // Nieten oben und unten
        rect(m, queue, -0.006f, -0.028f, 0.006f, -0.016f, 0.012f, accent);
        rect(m, queue, -0.006f, -0.302f, 0.006f, -0.290f, 0.012f, accent);
        m.pop();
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
