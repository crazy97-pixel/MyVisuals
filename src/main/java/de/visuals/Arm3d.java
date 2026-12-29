package de.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Arm und Finger in der Ich-Ansicht, mit dem eigenen Skin. */
public class Arm3d {
    public static void draw(MatrixStack m, OrderedRenderCommandQueue queue, int light, float size, float open) {
        var player = MinecraftClient.getInstance().player;
        if (player == null) return;
        SkinTextures skin = player.getSkin();
        Identifier texture = skin.body().texturePath();
        int w = skin.model() == PlayerSkinType.SLIM ? 3 : 4;
        float grip = 0.105f * size;

        // Unterarm: kommt von rechts unten
        m.push();
        m.translate(0.040f, grip + 0.015f, -0.072f);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-34f));
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(34f));
        float hw = w * 0.0165f;
        queue.submitCustom(m, RenderLayers.entityTranslucent(texture), (entry, vc) -> {
            arm(vc, entry, light, w, hw, 0.066f, 0);
            arm(vc, entry, light, w, hw + 0.004f, 0.070f, 16); // Ärmel-Ebene
        });
        m.pop();

        queue.submitCustom(m, RenderLayers.entityTranslucent(texture), (entry, vc) -> {
            // Zeigefinger durch den Ring, damit das Messer nie aus der Hand rutscht
            if (Config.knifeHasRing()) {
                skinBox(vc, entry, light, w, -0.012f, -0.012f, -0.045f, 0.012f, 0.012f, 0.016f + 0.065f * open);
            skinBox(vc, entry, light, w, -0.010f, -0.008f, -0.050f, 0.022f, grip * 0.7f, -0.022f);
            }
            if (open < 0.5f) {
                // vier Finger um den Griff
                for (int i = 0; i < 4; i++) {
                    float y = (0.056f + i * 0.028f) * size;
                    float z = 0.019f * size * Config.Setting.KNIFE_THICK.value;
                    skinBox(vc, entry, light, w, -0.042f, y, z - 0.002f, 0.036f, y + 0.024f * size, z + 0.022f);
                    skinBox(vc, entry, light, w, -0.050f, y, -0.030f, -0.030f, y + 0.024f * size, z + 0.018f);
                }
            }
        });
    }

    // Arm von y = -1.15 (Schulter) bis 0.03 (Handende)
    private static void arm(VertexConsumer vc, MatrixStack.Entry e, int light, int w, float x, float z, int v) {
        float y0 = -1.15f, y1 = 0.03f;
        float top = 20 + v, end = 32 + v;
        face(vc, e, light, 0, 0, 1, new float[]{-x, y0, z, x, y0, z, x, y1, z, -x, y1, z}, 44, top, 44 + w, end);
        face(vc, e, light, 0, 0, -1, new float[]{x, y0, -z, -x, y0, -z, -x, y1, -z, x, y1, -z},
                48 + w, top, 48 + 2 * w, end);
        face(vc, e, light, -1, 0, 0, new float[]{-x, y0, -z, -x, y0, z, -x, y1, z, -x, y1, -z}, 40, top, 44, end);
        face(vc, e, light, 1, 0, 0, new float[]{x, y0, z, x, y0, -z, x, y1, -z, x, y1, z},
                44 + w, top, 48 + w, end);
        face(vc, e, light, 0, 1, 0, new float[]{-x, y1, z, x, y1, z, x, y1, -z, -x, y1, -z},
                44 + w, 16 + v, 44 + 2 * w, 20 + v);
    }

    // kleiner Klotz in Hautfarbe (Ausschnitt aus der Hand im Skin)
    private static void skinBox(VertexConsumer vc, MatrixStack.Entry e, int light, int w,
                                float x0, float y0, float z0, float x1, float y1, float z1) {
        float u0 = 44, v0 = 29, u1 = 44 + w, v1 = 32;
        face(vc, e, light, 0, 0, 1, new float[]{x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1}, u0, v0, u1, v1);
        face(vc, e, light, 0, 0, -1, new float[]{x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0}, u0, v0, u1, v1);
        face(vc, e, light, -1, 0, 0, new float[]{x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0}, u0, v0, u1, v1);
        face(vc, e, light, 1, 0, 0, new float[]{x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1}, u0, v0, u1, v1);
        face(vc, e, light, 0, 1, 0, new float[]{x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0}, u0, v0, u1, v1);
        face(vc, e, light, 0, -1, 0, new float[]{x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1}, u0, v0, u1, v1);
    }

    private static void face(VertexConsumer vc, MatrixStack.Entry e, int light, float nx, float ny, float nz,
                             float[] p, float u0, float v0, float u1, float v1) {
        float[] u = {u0, u1, u1, u0};
        float[] v = {v0, v0, v1, v1};
        for (int i = 0; i < 4; i++) {
            vc.vertex(e, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).color(0xFFFFFFFF).texture(u[i] / 64f, v[i] / 64f)
                    .overlay(OverlayTexture.DEFAULT_UV).light(light).normal(e, nx, ny, nz);
        }
    }
}
