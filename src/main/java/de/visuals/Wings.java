package de.visuals;

import de.visuals.Config.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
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
        if (Feature.WINGS.on) wings(m, queue, light, state.sneaking);
        if (Feature.KNIFE.on) {
            knifeInHand(m, queue, state);
            swoosh(m, queue);
        }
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

    // Die Faust hält das Karambit, der Arm schwingt beim Hauen mit
    private void knifeInHand(MatrixStack m, OrderedRenderCommandQueue queue, PlayerEntityRenderState state) {
        m.push();
        getContextModel().setArmAngle(state, Arm.RIGHT, m);
        m.translate(-3.0f / 16f, 10.6f / 16f, -0.5f / 16f);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-38f));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-22f));
        m.scale(1.75f, 1.75f, 1.75f);
        Knife.held(m, queue);
        m.pop();
    }

    // sichtbarer Schnitt-Bogen vor dem Spieler
    private void swoosh(MatrixStack m, OrderedRenderCommandQueue queue) {
        float t = Knife.progress();
        int trick = Knife.trickNumber();
        if (t >= 0.75f || trick == 0 || trick == 3) return;
        float head = -30f + 250f * Math.min(1f, t / 0.55f);
        float fade = 1f - Math.max(0f, (t - 0.45f) / 0.3f);
        int rgb = Config.color();
        Mesh mesh = new Mesh();
        for (int i = 0; i < 18; i++) {
            float a = (float) Math.toRadians(head - i * 7);
            float b = (float) Math.toRadians(head - (i + 1) * 7);
            int near = (int) (170 * fade * (1f - i / 18f)) << 24 | rgb;
            int far = (int) (170 * fade * (1f - (i + 1) / 18f)) << 24 | rgb;
            float[] v = new float[12];
            float[][] c = {{a, 1.25f}, {a, 0.75f}, {b, 0.75f}, {b, 1.25f}};
            for (int k = 0; k < 4; k++) {
                float side = -(float) Math.cos(c[k][0]) * c[k][1];
                float front = -(float) Math.sin(c[k][0]) * c[k][1];
                v[k * 3] = side;
                v[k * 3 + 1] = trick == 2 ? 0.35f + front * 0.55f : 0.35f + side * 0.22f;
                v[k * 3 + 2] = front;
            }
            mesh.face(v, new float[12], new int[]{near, near & 0x20FFFFFF, far & 0x20FFFFFF, far}, -1f);
        }
        mesh.submit(m, queue);
    }

    private static final Identifier FEATHER = Identifier.of("myvisuals", "textures/feather.png");

    private void wings(MatrixStack m, OrderedRenderCommandQueue queue, int light, boolean sneaking) {
        // beim Laufen schlagen die Flügel schneller und weiter
        long now = Util.getMeasuringTimeMs();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        double speed = MinecraftClient.getInstance().player.getVelocity().horizontalLength();
        walk += ((float) Math.min(1.0, speed * 5) - walk) * Math.min(1f, dt * 8);
        phase = (phase + dt * (2.2f + walk * 6.5f)) % (float) (Math.PI * 2);
        // jedes Gelenk folgt etwas später, dadurch biegt sich der Flügel wie bei einem Vogel
        float beat1 = (float) Math.sin(phase);
        float beat2 = (float) Math.sin(phase - 0.7);
        float beat3 = (float) Math.sin(phase - 1.4);

        int dark = Config.darkColor();
        int glow = Config.color();
        boolean shadow = Config.colorIndex == 1;
        int root = shadow ? 0x24121F : Mesh.mix(dark, glow, 0.45f);
        int mid = shadow ? dark : Mesh.mix(glow, 0xFFFFFF, 0.2f);
        int tip = shadow ? glow : Mesh.mix(glow, 0xFFFFFF, 0.55f);
        // nachts nicht ganz schwarz
        int lit = light & 0xFFFF0000 | Math.max(light & 0xFFFF, 10 << 4);

        for (int side = -1; side <= 1; side += 2) {
            float s = side;
            float size = Config.Setting.WING_SIZE.value * 0.82f;
            m.push();
            m.translate(side * 0.09f, sneaking ? 0.36f : 0.20f, 0.17f);
            m.scale(size, size, size);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * (20f + beat1 * (8f + walk * 18f))));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-side * beat1 * (4f + walk * 15f)));

            // Schulter bis Ellenbogen
            feathers(m, queue, lit, s, 0.42f, -0.30f, 7, 0f, 16f, 0.52f, 0.62f, 0.17f, root, mid, tip);
            m.translate(s * 0.42f, -0.30f, 0f);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * beat2 * (5f + walk * 11f)));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-side * beat2 * (4f + walk * 12f)));

            // Ellenbogen bis Handgelenk
            feathers(m, queue, lit, s, 0.44f, -0.13f, 8, 14f, 42f, 0.68f, 0.86f, 0.17f, root, mid, tip);
            m.translate(s * 0.44f, -0.13f, 0f);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * beat3 * (7f + walk * 13f)));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-side * beat3 * (5f + walk * 17f)));

            // Handschwingen
            feathers(m, queue, lit, s, 0.34f, 0.10f, 11, 40f, 112f, 0.90f, 0.62f, 0.14f, root, mid, tip);
            m.pop();
        }
    }

    // Ein Flügelteil: große Federn hinten, zwei Lagen Deckfedern darüber
    private static void feathers(MatrixStack m, OrderedRenderCommandQueue queue, int light, float s, float boneX,
                                 float boneY, int count, float fromAngle, float toAngle, float fromLength,
                                 float toLength, float width, int root, int mid, int tip) {
        queue.submitCustom(m, RenderLayers.entityTranslucent(FEATHER), (entry, vc) -> {
            for (int layer = 0; layer < 3; layer++) {
                int n = layer == 0 ? count : count + 1;
                float shorter = layer == 0 ? 1f : layer == 1 ? 0.56f : 0.30f;
                int from = layer == 0 ? root : layer == 1 ? Mesh.mix(root, mid, 0.6f) : mid;
                int to = layer == 0 ? tip : layer == 1 ? mid : tip;
                for (int i = 0; i < n; i++) {
                    float u = i / (float) (n - 1);
                    float length = (fromLength + (toLength - fromLength) * u) * shorter;
                    feather(entry, vc, light, s, boneX * u, boneY * u - 0.02f,
                            fromAngle + (toAngle - fromAngle) * u, length, width * (layer == 2 ? 0.85f : 1f),
                            layer * 0.016f + i * 0.0009f, 0xFF000000 | from, 0xFF000000 | to);
                }
            }
        });
        // leuchtende Spitzen
        queue.submitCustom(m, RenderLayers.entityTranslucentEmissive(FEATHER), (entry, vc) -> {
            for (int i = 0; i < count; i++) {
                float u = i / (float) (count - 1);
                float length = fromLength + (toLength - fromLength) * u;
                feather(entry, vc, 0xF000F0, s, boneX * u, boneY * u - 0.02f,
                        fromAngle + (toAngle - fromAngle) * u, length * 1.02f, width, -0.002f + i * 0.0009f,
                        0x00000000 | tip, 0x80000000 | tip);
            }
        });
    }

    // Winkel 0 = nach unten, 90 = nach außen
    private static void feather(MatrixStack.Entry e, VertexConsumer vc, int light, float s, float x, float y,
                                float angle, float length, float width, float z, int rootColor, int tipColor) {
        float a = (float) Math.toRadians(angle);
        float dx = s * (float) Math.sin(a);
        float dy = (float) Math.cos(a);
        float nx = dy * width / 2;
        float ny = -dx * width / 2;
        float bx = s * x;
        float tx = bx + dx * length;
        float ty = y + dy * length;
        corner(e, vc, light, bx - nx, y - ny, z, 0f, 0f, rootColor);
        corner(e, vc, light, bx + nx, y + ny, z, 1f, 0f, rootColor);
        corner(e, vc, light, tx + nx, ty + ny, z, 1f, 1f, tipColor);
        corner(e, vc, light, tx - nx, ty - ny, z, 0f, 1f, tipColor);
    }

    private static void corner(MatrixStack.Entry e, VertexConsumer vc, int light, float x, float y, float z,
                               float u, float v, int color) {
        vc.vertex(e, x, y, z).color(color).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light)
                .normal(e, 0f, -1f, 0f);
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
                int color = 0xD8000000 | (i % 2 == 0 ? dark : Mesh.mix(dark, glow, 0.25f));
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
                    float stripe = 0.55f + 0.45f * (float) Math.sin(a * 23 + time * 1.3f + band * 2);
                    int bright = (int) (130 * stripe) << 24 | (band == 1 ? Mesh.mix(glow, 0x6CFFC8, 0.6f) : glow);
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
}
