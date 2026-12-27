package de.visuals;

import de.visuals.Config.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Util;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/** Alle Kosmetik-Effekte am eigenen Spieler. */
public class Wings extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    public Wings(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack m, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
                       float limbAngle, float limbDistance) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (state.invisible || mc.player == null || state.id != mc.player.getId()) return;

        float time = (Util.getMeasuringTimeMs() % 1000000) / 1000f;
        if (Feature.WINGS.on) wings(m, queue, state.sneaking);
        if (Feature.KNIFE.on) knifeInHand(m, queue, state.sneaking);
        if (Feature.RINGS.on) rings(m, queue, time);
        if (Feature.SPIKES.on) spikes(m, queue, time);
        if (Feature.CROWN.on) crown(m, queue, time);
        if (Feature.HAT.on) hat(m, queue);
        if (Feature.HALO.on) halo(m, queue, time);
        if (Feature.ORBIT.on) orbit(m, queue, time);
        if (Feature.AURORA.on) aurora(m, queue, time, state.bodyYaw);
    }

    private static long lastFrame;
    private static float walk;
    private static float phase;

    private void knifeInHand(MatrixStack m, OrderedRenderCommandQueue queue, boolean sneaking) {
        var arm = getContextModel().rightArm;
        m.push();
        m.translate(-5f / 16f, (sneaking ? 5.2f : 2f) / 16f, 0f);
        m.multiply(RotationAxis.POSITIVE_Z.rotation(arm.roll));
        m.multiply(RotationAxis.POSITIVE_Y.rotation(arm.yaw));
        m.multiply(RotationAxis.POSITIVE_X.rotation(arm.pitch));
        // Hand am Ende des Arms, Klinge zeigt nach vorne
        m.translate(-1f / 16f, 10f / 16f, -0.2f);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-90f));
        m.scale(1.3f, 1.3f, 1.3f);
        Knife.draw(m, queue);
        m.pop();
    }

    private void wings(MatrixStack m, OrderedRenderCommandQueue queue, boolean sneaking) {
        // beim Laufen schlagen die Flügel schneller und weiter
        long now = Util.getMeasuringTimeMs();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        double speed = MinecraftClient.getInstance().player.getVelocity().horizontalLength();
        walk += ((float) Math.min(1.0, speed * 5) - walk) * Math.min(1f, dt * 8);
        phase = (phase + dt * (2.4f + walk * 7f)) % (float) (Math.PI * 2);
        float beat = (float) Math.sin(phase);
        float flap = 22f + beat * (10f + walk * 26f);
        float lift = beat * (3f + walk * 18f);
        int dark = Config.darkColor();
        int glow = Config.color();

        for (int side = -1; side <= 1; side += 2) {
            m.push();
            m.translate(side * 0.08f, sneaking ? 0.4f : 0.24f, 0.17f);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * flap));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-side * lift));
            float size = Config.Setting.WING_SIZE.value;
            m.scale(size, size, size);
            float s = side;
            queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
                Matrix4f p = entry.getPositionMatrix();
                // Schwungfedern, mittlere Federn, Deckfedern
                row(p, vc, s, 18, 0.95f, 0.000f, dark, mix(dark, glow, 0.55f));
                row(p, vc, s, 16, 0.62f, 0.014f, mix(dark, glow, 0.12f), mix(dark, glow, 0.4f));
                row(p, vc, s, 14, 0.34f, 0.028f, mix(dark, glow, 0.25f), mix(dark, glow, 0.6f));
                // leuchtende Kante oben
                for (int i = 0; i < 16; i++) {
                    float u = i / 16f;
                    float v = (i + 1) / 16f;
                    quad(p, vc, 0xFF000000 | glow,
                            s * u * 1.3f, boneY(u) - 0.05f, 0.04f, s * v * 1.3f, boneY(v) - 0.05f, 0.04f,
                            s * v * 1.3f, boneY(v), 0.04f, s * u * 1.3f, boneY(u), 0.04f);
                }
            });
            m.pop();
        }
    }

    private static void row(Matrix4f p, VertexConsumer vc, float s, int count, float size, float z,
                            int rootColor, int tipColor) {
        for (int i = 0; i < count; i++) {
            float u = i / (float) (count - 1);
            float x = s * u * 1.3f;
            float y = boneY(u) - 0.02f;
            float length = size * (0.45f + 0.75f * (float) Math.pow(u, 0.7));
            double angle = Math.toRadians(4 + 68 * u * u);
            float dx = s * (float) Math.sin(angle);
            float dy = (float) Math.cos(angle);
            float nx = dy * 0.085f;
            float ny = -dx * 0.085f;
            float mx = x + dx * length * 0.8f;
            float my = y + dy * length * 0.8f;
            float fz = z + i * 0.0006f;
            int root = 0xF5000000 | rootColor;
            int tip = 0xE0000000 | tipColor;

            vertex(p, vc, x - nx, y - ny, fz, root);
            vertex(p, vc, x + nx, y + ny, fz, root);
            vertex(p, vc, mx + nx, my + ny, fz, tip);
            vertex(p, vc, mx - nx, my - ny, fz, tip);
            // spitzes Federende
            float tx = x + dx * length;
            float ty = y + dy * length;
            quad(p, vc, tip, mx - nx, my - ny, fz, mx + nx, my + ny, fz, tx, ty, fz, tx, ty, fz);
        }
    }

    // Oberkante: steigt an und fällt außen leicht ab (negativ = nach oben)
    private static float boneY(float u) {
        return (float) -Math.sin(u * Math.PI * 0.68) * 0.62f;
    }

    private void rings(MatrixStack m, OrderedRenderCommandQueue queue, float time) {
        int glow = Config.color();
        float pulse = (float) Math.sin(time * 2) * 0.05f;
        float wave = (time * 0.7f) % 1f;
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f p = entry.getPositionMatrix();
            ring(p, vc, 0.65f + pulse, 0.05f, 1.485f, 0xF0000000 | glow);
            ring(p, vc, 0.65f + pulse, 0.18f, 1.49f, 0x50000000 | glow);
            ring(p, vc, 1.35f - pulse, 0.04f, 1.485f, 0xD0000000 | glow);
            ring(p, vc, 1.35f - pulse, 0.16f, 1.49f, 0x40000000 | glow);
            ring(p, vc, 0.3f + wave * 1.6f, 0.03f, 1.48f, (int) (200 * (1 - wave)) << 24 | glow);
        });
    }

    private static void ring(Matrix4f p, VertexConsumer vc, float radius, float width, float y, int color) {
        float in = radius - width / 2;
        float out = radius + width / 2;
        for (int i = 0; i < 48; i++) {
            double a = i * Math.PI * 2 / 48;
            double b = (i + 1) * Math.PI * 2 / 48;
            float ca = (float) Math.cos(a), sa = (float) Math.sin(a);
            float cb = (float) Math.cos(b), sb = (float) Math.sin(b);
            quad(p, vc, color, ca * in, y, sa * in, ca * out, y, sa * out, cb * out, y, sb * out, cb * in, y, sb * in);
        }
    }

    private void spikes(MatrixStack m, OrderedRenderCommandQueue queue, float time) {
        int glow = Config.color();
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f p = entry.getPositionMatrix();
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI * 2 / 16 + time * 0.3;
                float c = (float) Math.cos(a), s = (float) Math.sin(a);
                float in = 0.42f;
                float out = 0.78f + (float) Math.sin(time * 4 + i) * 0.1f;
                float w = 0.035f;
                float x = c * in, y = 0.3f + s * in;
                float tx = c * out, ty = 0.3f + s * out;
                quad(p, vc, 0xD0000000 | glow, x - s * w, y + c * w, 0.2f, x + s * w, y - c * w, 0.2f,
                        tx, ty, 0.2f, tx, ty, 0.2f);
            }
        });
    }

    private void hat(MatrixStack m, OrderedRenderCommandQueue queue) {
        int glow = Config.color();
        int dark = Config.darkColor();
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f p = entry.getPositionMatrix();
            float r = 0.62f, rim = -0.44f, top = -0.8f;
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI * 2 / 32;
                double b = (i + 1) * Math.PI * 2 / 32;
                int color = 0xD8000000 | (i % 2 == 0 ? dark : mix(dark, glow, 0.25f));
                quad(p, vc, color, 0f, top, 0f, 0f, top, 0f,
                        (float) Math.cos(b) * r, rim, (float) Math.sin(b) * r,
                        (float) Math.cos(a) * r, rim, (float) Math.sin(a) * r);
            }
            ring(p, vc, r, 0.035f, rim + 0.003f, 0xFF000000 | glow);
        });
    }

    private void halo(MatrixStack m, OrderedRenderCommandQueue queue, float time) {
        int glow = Config.color();
        float y = -0.9f + (float) Math.sin(time * 2) * 0.03f;
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f p = entry.getPositionMatrix();
            ring(p, vc, 0.3f, 0.045f, y, 0xFF000000 | glow);
            ring(p, vc, 0.3f, 0.13f, y + 0.002f, 0x45000000 | glow);
        });
    }

    private void orbit(MatrixStack m, OrderedRenderCommandQueue queue, float time) {
        for (int i = 0; i < 3; i++) {
            m.push();
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(time * 80f + i * 120f));
            m.translate(0.95f, 0.5f + (float) Math.sin(time * 2 + i * 2) * 0.12f, 0f);
            // Spitze zeigt nach unten
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(12f));
            m.scale(0.8f, 0.8f, 0.8f);
            Knife.model(m, queue);
            m.pop();
        }
    }

    private void crown(MatrixStack m, OrderedRenderCommandQueue queue, float time) {
        int dark = 0xFF000000 | Config.darkColor();
        int glow = 0xFF000000 | Config.color();
        m.push();
        m.translate(0f, -0.68f + (float) Math.sin(time * 2) * 0.02f, 0f);
        for (int side = 0; side < 4; side++) {
            m.push();
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 90f));
            queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
                Matrix4f p = entry.getPositionMatrix();
                float r = 0.24f;
                quad(p, vc, dark, -r, -0.07f, r, r, -0.07f, r, r, 0.04f, r, -r, 0.04f, r);
                quad(p, vc, glow, -r, 0.02f, r + 0.002f, r, 0.02f, r + 0.002f,
                        r, 0.04f, r + 0.002f, -r, 0.04f, r + 0.002f);
                for (int i = 0; i < 3; i++) {
                    float x = -r + i * 0.2f;
                    quad(p, vc, dark, x, -0.16f, r, x + 0.08f, -0.16f, r, x + 0.08f, -0.07f, r, x, -0.07f, r);
                }
            });
            m.pop();
        }
        m.pop();
    }

    private void aurora(MatrixStack m, OrderedRenderCommandQueue queue, float time, float bodyYaw) {
        int glow = Config.color();
        m.push();
        // Körperdrehung ausgleichen, damit der Himmel stehen bleibt
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-bodyYaw));
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f p = entry.getPositionMatrix();
            for (int band = 0; band < 3; band++) {
                float radius = 34f + band * 4;
                for (int i = 0; i < 72; i++) {
                    float a = (float) (i * Math.PI * 2 / 72);
                    float b = (float) ((i + 1) * Math.PI * 2 / 72);
                    float ya = bandY(a, band, time);
                    float yb = bandY(b, band, time);
                    float ha = 5f + (float) Math.sin(a * 5 + time + band) * 2.5f;
                    float hb = 5f + (float) Math.sin(b * 5 + time + band) * 2.5f;
                    float x1 = (float) Math.cos(a) * radius, z1 = (float) Math.sin(a) * radius;
                    float x2 = (float) Math.cos(b) * radius, z2 = (float) Math.sin(b) * radius;
                    int bright = 0x78000000 | glow;
                    int fade = glow;

                    vertex(p, vc, x1, ya, z1, bright);
                    vertex(p, vc, x2, yb, z2, bright);
                    vertex(p, vc, x2, yb - hb, z2, fade);
                    vertex(p, vc, x1, ya - ha, z1, fade);
                }
            }
        });
        m.pop();
    }

    private static float bandY(float angle, int band, float time) {
        return -7f - band * 4 + (float) Math.sin(angle * 3 + time * 0.5f + band * 2) * 3f;
    }

    private static void vertex(Matrix4f p, VertexConsumer vc, float x, float y, float z, int color) {
        vc.vertex(p, x, y, z).color(color);
    }

    private static void quad(Matrix4f p, VertexConsumer vc, int color, float... v) {
        for (int i = 0; i < 12; i += 3) vertex(p, vc, v[i], v[i + 1], v[i + 2], color);
    }

    private static int mix(int a, int b, float f) {
        int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return r << 16 | g << 8 | bl;
    }
}
