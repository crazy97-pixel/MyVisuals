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

    private static final long DURATION = 650;
    private static long start;
    private static boolean secondTrick;

    // Klinge: Höhe, Rücken, Schneide
    private static final float[][] BLADE = {
            {0.00f, -0.022f, 0.022f},
            {0.06f, -0.017f, 0.016f},
            {0.12f, -0.019f, 0.022f},
            {0.19f, -0.030f, 0.040f},
            {0.26f, -0.024f, 0.050f},
            {0.31f, -0.004f, 0.052f},
            {0.35f, 0.022f, 0.048f},
            {0.39f, 0.052f, 0.054f}
    };

    public static void render(MatrixStack m, OrderedRenderCommandQueue queue, float swing) {
        long now = Util.getMeasuringTimeMs();
        // Trick startet nur beim Linksklick (Schlag)
        if (Config.Feature.KNIFE_SPIN.on && swing > 0 && now - start >= DURATION) {
            start = now;
            secondTrick = !secondTrick;
        }
        float t = Math.min(1f, (now - start) / (float) DURATION);
        if (!Config.Feature.KNIFE_SPIN.on) t = 1f;
        int i = 1;
        while (i < FRAMES.length - 1 && t > FRAMES[i][0]) i++;
        float[] a = FRAMES[i - 1];
        float[] b = FRAMES[i];
        float k = Math.max(0f, Math.min(1f, (t - a[0]) / (b[0] - a[0])));
        k = k * k * (3 - 2 * k);
        float first = a[1] + (b[1] - a[1]) * k;
        float second = a[2] + (b[2] - a[2]) * k;
        float wrist = a[3] + (b[3] - a[3]) * k;
        if (secondTrick) {
            float swap = first;
            first = -second;
            second = -swap;
        }
        float hit = (float) Math.sin(Math.sqrt(swing) * Math.PI);

        m.push();
        m.translate(0.44f - hit * 0.18f, -0.28f + hit * 0.04f, -0.72f - hit * 0.12f);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-hit * 25f));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-25f));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(32f));

        // Arm, der das Messer hält
        rect(m, queue, -0.045f, -0.75f, 0.075f, -0.17f, 0.045f, 0xFFF0C4AC);

        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(wrist));
        m.scale(1.15f, 1.15f, 1.15f);
        blade(m, queue);
        handle(m, queue, -1, first);
        handle(m, queue, 1, second);
        m.pop();
    }

    private static void blade(MatrixStack m, OrderedRenderCommandQueue queue) {
        for (int i = 0; i < BLADE.length - 1; i++) {
            float[] a = BLADE[i];
            float[] b = BLADE[i + 1];
            float ma = a[1] + (a[2] - a[1]) * 0.6f;
            float mb = b[1] + (b[2] - b[1]) * 0.6f;
            prism(m, queue, 0.006f, 0xFFB7A99E, a[1], a[0], ma, a[0], mb, b[0], b[1], b[0]);
            prism(m, queue, 0.004f, 0xFFF1EBE6, ma, a[0], a[2], a[0], b[2], b[0], mb, b[0]);
            prism(m, queue, 0.008f, 0xFF5E504C, a[1], a[0], a[1] + 0.006f, a[0], b[1] + 0.006f, b[0], b[1], b[0]);
        }
    }

    private static void handle(MatrixStack m, OrderedRenderCommandQueue queue, int side, float angle) {
        m.push();
        m.translate(side * 0.02f, 0f, -side * 0.015f);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
        int parts = 10;
        for (int i = 0; i < parts; i++) {
            float a = i / (float) parts;
            float b = (i + 1) / (float) parts;
            float xa = curve(side, a), xb = curve(side, b);
            float ya = -a * 0.31f, yb = -b * 0.31f;
            prism(m, queue, 0.009f, 0xFF35262A, xb - 0.017f, yb, xb + 0.017f, yb, xa + 0.017f, ya, xa - 0.017f, ya);
            if (i > 0 && i < parts - 1) {
                prism(m, queue, 0.011f, 0xFF9C8078, xb - 0.005f, yb, xb + 0.005f, yb, xa + 0.005f, ya, xa - 0.005f, ya);
            }
        }
        // Nieten und Haken am Ende
        float end = curve(side, 1f);
        rect(m, queue, -0.009f, -0.022f, 0.009f, -0.004f, 0.013f, 0xFFD8CFC8);
        rect(m, queue, end - 0.008f, -0.3f, end + 0.008f, -0.284f, 0.013f, 0xFFD8CFC8);
        rect(m, queue, end + side * 0.012f - 0.008f, -0.33f, end + side * 0.012f + 0.008f, -0.305f, 0.008f, 0xFF35262A);
        m.pop();
    }

    // geschwungene Griffe wie ein Bogen
    private static float curve(int side, float s) {
        return side * ((float) Math.sin(s * Math.PI * 0.85) * 0.05f + s * s * 0.025f);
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
