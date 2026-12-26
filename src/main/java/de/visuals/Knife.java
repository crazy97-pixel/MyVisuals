package de.visuals;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

public class Knife {
    public static void render(MatrixStack m, OrderedRenderCommandQueue queue, float swing) {
        boolean spin = Config.Feature.KNIFE_SPIN.on;
        float t = spin ? (Util.getMeasuringTimeMs() % 1600) / 1600f : 0f;
        float first = (float) (Math.sin(t * Math.PI * 2 - Math.PI / 2) + 1) * 180f;
        float second = spin ? -first * 0.5f : 0f;
        float hit = (float) Math.sin(Math.sqrt(swing) * Math.PI);

        m.push();
        // Position in der rechten Hand
        m.translate(0.45f - hit * 0.25f, -0.35f, -0.75f - hit * 0.2f);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-hit * 60f));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-20f));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(25f + t * 360f));

        // Klinge mit Spitze
        box(m, queue, -0.025f, 0.0f, -0.006f, 0.025f, 0.24f, 0.006f, 0xFFD8D8E8);
        box(m, queue, -0.025f, 0.24f, -0.005f, 0.012f, 0.28f, 0.005f, 0xFFD8D8E8);
        box(m, queue, -0.025f, 0.28f, -0.004f, -0.002f, 0.31f, 0.004f, 0xFFD8D8E8);

        // zwei Griffe, die um den Drehpunkt klappen
        handle(m, queue, -0.022f, first, 0.014f);
        handle(m, queue, 0.022f, second, -0.014f);
        m.pop();
    }

    private static void handle(MatrixStack m, OrderedRenderCommandQueue queue, float x, float angle, float z) {
        m.push();
        m.translate(x, 0, z);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
        box(m, queue, -0.017f, -0.26f, -0.008f, 0.017f, 0.01f, 0.008f, 0xFF3A2A66);
        for (int i = 0; i < 3; i++) {
            float y = -0.21f + i * 0.07f;
            box(m, queue, -0.018f, y, -0.009f, 0.018f, y + 0.025f, 0.009f, 0xFFB48CFF);
        }
        m.pop();
    }

    private static void box(MatrixStack m, OrderedRenderCommandQueue queue, float x1, float y1, float z1,
                            float x2, float y2, float z2, int color) {
        int side = shade(color, 0.7f);
        int top = shade(color, 0.85f);
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f p = entry.getPositionMatrix();
            quad(p, vc, color, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
            quad(p, vc, side, x2, y1, z1, x1, y1, z1, x1, y2, z1, x2, y2, z1);
            quad(p, vc, side, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
            quad(p, vc, side, x2, y1, z2, x2, y1, z1, x2, y2, z1, x2, y2, z2);
            quad(p, vc, top, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1);
            quad(p, vc, top, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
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
