package de.visuals;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

public class Knife {
    // Trick: Zeitpunkt, Griff 1, Griff 2, Handgelenk (Winkel in Grad)
    private static final float[][] FRAMES = {
            {0.00f, 0, 0, 0},
            {0.18f, 0, 0, 0},
            {0.32f, 180, 0, -35},
            {0.46f, 360, 0, 25},
            {0.60f, 360, -180, 150},
            {0.74f, 360, -360, 320},
            {0.86f, 360, -360, 375},
            {1.00f, 360, -360, 360}
    };

    public static void render(MatrixStack m, OrderedRenderCommandQueue queue, float swing) {
        float t = Config.Feature.KNIFE_SPIN.on ? (Util.getMeasuringTimeMs() % 2400) / 2400f : 0f;
        int i = 1;
        while (i < FRAMES.length - 1 && t > FRAMES[i][0]) i++;
        float[] a = FRAMES[i - 1];
        float[] b = FRAMES[i];
        float k = (t - a[0]) / (b[0] - a[0]);
        k = k * k * (3 - 2 * k);
        float first = a[1] + (b[1] - a[1]) * k;
        float second = a[2] + (b[2] - a[2]) * k;
        float wrist = a[3] + (b[3] - a[3]) * k;
        float hit = (float) Math.sin(Math.sqrt(swing) * Math.PI);

        m.push();
        // Position in der rechten Hand
        m.translate(0.46f - hit * 0.25f, -0.32f, -0.72f - hit * 0.2f);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-hit * 60f));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-25f));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(28f + wrist));

        int accent = 0xFF000000 | Config.color();
        int steel = 0xFFE4E6F0;
        int dark = 0xFF8B8F9E;

        // Klinge: Rücken, Schliff und Spitze
        prism(m, queue, 0.006f, steel, -0.028f, 0.0f, 0.006f, 0.0f, 0.006f, 0.25f, -0.028f, 0.23f);
        prism(m, queue, 0.004f, dark, 0.006f, 0.0f, 0.028f, 0.02f, 0.028f, 0.24f, 0.006f, 0.25f);
        prism(m, queue, 0.004f, steel, -0.028f, 0.23f, 0.028f, 0.24f, -0.002f, 0.34f, -0.016f, 0.30f);
        prism(m, queue, 0.0065f, accent, -0.016f, 0.03f, -0.008f, 0.03f, -0.008f, 0.21f, -0.016f, 0.20f);

        handle(m, queue, -0.022f, first, 0.015f, accent);
        handle(m, queue, 0.022f, second, -0.015f, accent);

        // Drehstift
        prism(m, queue, 0.028f, 0xFFD9B45A, -0.012f, -0.012f, 0.012f, -0.012f, 0.012f, 0.012f, -0.012f, 0.012f);
        m.pop();
    }

    private static void handle(MatrixStack m, OrderedRenderCommandQueue queue, float x, float angle, float z, int accent) {
        m.push();
        m.translate(x, 0, z);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
        int frame = 0xFF262633;
        // zwei Schienen mit Stegen, dazwischen Löcher wie beim echten Balisong
        rect(m, queue, -0.019f, -0.29f, -0.009f, 0.016f, 0.008f, frame);
        rect(m, queue, 0.009f, -0.29f, 0.019f, 0.016f, 0.008f, frame);
        for (int i = 0; i < 5; i++) {
            float y = -0.29f + i * 0.068f;
            rect(m, queue, -0.009f, y, 0.009f, y + 0.026f, 0.007f, accent);
        }
        rect(m, queue, -0.014f, -0.305f, 0.014f, -0.29f, 0.009f, 0xFFB9BCC8);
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
