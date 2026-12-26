package de.visuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;

public class Wings extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    public Wings(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack m, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
                       float limbAngle, float limbDistance) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!Config.Feature.WINGS.on || state.invisible || mc.player == null || state.id != mc.player.getId()) return;

        float time = (Util.getMeasuringTimeMs() % 100000) / 1000f;
        float flap = 25f + (float) Math.sin(time * 3.0) * 18f;
        int color = Config.color();

        for (int side = -1; side <= 1; side += 2) {
            m.push();
            m.translate(side * 0.08f, state.sneaking ? 0.38f : 0.22f, 0.17f);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * flap));
            int s = side;
            queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
                var p = entry.getPositionMatrix();
                // drei Reihen Federn: lang und dunkel hinten, kurz und hell vorne
                for (int layer = 0; layer < 3; layer++) {
                    int count = 14 - layer * 2;
                    float z = -layer * 0.012f;
                    for (int i = 0; i < count; i++) {
                        float u = i / (float) (count - 1);
                        float x = s * (0.04f + u * 1.15f);
                        float y = boneY(u);
                        float length = (0.3f + 0.65f * u) * (1f - layer * 0.28f);
                        float angle = (float) Math.toRadians(8 + 62 * u * u);
                        float dx = s * (float) Math.sin(angle) * length;
                        float dy = (float) Math.cos(angle) * length;
                        float w = 0.065f;

                        int root = argb(mix(color, 0xFFFFFF, 0.25f + layer * 0.25f), 235);
                        int tip = argb(mix(color, 0x101020, 0.35f - layer * 0.15f), 190);

                        float mx = x + dx * 0.75f;
                        float my = y + dy * 0.75f;
                        float[][] q = {
                                {x - w, y, z}, {x + w, y, z}, {mx + w, my, z}, {mx - w, my, z},
                                {mx - w, my, z}, {mx + w, my, z}, {x + dx, y + dy, z}, {x + dx, y + dy, z}
                        };
                        int[] c = {root, root, tip, tip, tip, tip, tip, tip};
                        for (int v = 0; v < 8; v++) vc.vertex(p, q[v][0], q[v][1], q[v][2]).color(c[v]);
                        for (int start = 0; start < 8; start += 4) {
                            for (int v = start + 3; v >= start; v--) {
                                vc.vertex(p, q[v][0], q[v][1], q[v][2]).color(c[v]);
                            }
                        }
                    }
                }
            });
            m.pop();
        }
    }

    // Bogen des Flügelknochens (negativ = nach oben)
    private static float boneY(float u) {
        return (float) -Math.sin(u * Math.PI * 0.72) * 0.55f;
    }

    private static int argb(int rgb, int alpha) {
        return alpha << 24 | rgb;
    }

    private static int mix(int a, int b, float f) {
        int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return r << 16 | g << 8 | bl;
    }
}
