package de.visuals;

import de.visuals.Config.Feature;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LightningEntity;
import net.minecraft.entity.SpawnReason;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

public class VisualsMod implements ClientModInitializer {
    public static KeyBinding menuKey;
    private LivingEntity target;
    private int targetTicks;
    private boolean wasOnGround = true;
    private int age;
    private long hitTime;
    private int ringTicks;
    private double ringX, ringY, ringZ;

    @Override
    public void onInitializeClient() {
        Config.load();
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Visuals Menü", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of("myvisuals", "main"))));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity living) {
                target = living;
                targetTicks = 60;
                if (Feature.HIT.on) {
                    burst(living);
                    hitTime = Util.getMeasuringTimeMs();
                    ringTicks = 6;
                    ringX = living.getX();
                    ringY = living.getBodyY(0.5);
                    ringZ = living.getZ();
                }
            }
            return ActionResult.PASS;
        });

        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof PlayerEntityRenderer<?> playerRenderer) {
                helper.register(new Wings(playerRenderer));
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) client.setScreen(new MenuScreen());
            tick(client);
        });

        HudElementRegistry.addLast(Identifier.of("myvisuals", "target"),
                (context, counter) -> {
                    drawTarget(context);
                    drawHit(context);
                    Hud.draw(context);
                });
    }

    private void burst(LivingEntity e) {
        double y = e.getBodyY(0.6);
        for (int i = 0; i < 25; i++) {
            spawn(ParticleTypes.END_ROD, e.getX(), y, e.getZ(), rnd(0.3), rnd(0.3), rnd(0.3));
            spawn(ParticleTypes.CRIT, e.getX(), y, e.getZ(), rnd(0.8), rnd(0.8), rnd(0.8));
        }
        // zwei gekreuzte Schnitte
        for (int i = -10; i <= 10; i++) {
            double k = i / 10.0;
            spawn(dust(), e.getX() + k * 0.8, y + k * 0.8, e.getZ(), 0, 0, 0);
            spawn(dust(), e.getX(), y - k * 0.8, e.getZ() + k * 0.8, 0, 0, 0);
        }
    }

    private void drawHit(DrawContext c) {
        float t = (Util.getMeasuringTimeMs() - hitTime) / 300f;
        if (!Feature.HIT.on || t >= 1f) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        int cx = mc.getWindow().getScaledWidth() / 2;
        int cy = mc.getWindow().getScaledHeight() / 2;
        int color = (int) (255 * (1 - t)) << 24 | Config.color();
        int start = 4 + (int) (t * 10);
        for (int i = start; i < start + 6; i++) {
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sy = -1; sy <= 1; sy += 2) {
                    c.fill(cx + sx * i, cy + sy * i, cx + sx * i + 2, cy + sy * i + 2, color);
                }
            }
        }
    }

    private void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            target = null;
            return;
        }
        if (client.isPaused()) return;
        var p = client.player;
        age++;

        if (target != null && target.getHealth() <= 0) {
            if (Feature.LIGHTNING.on) finisher(client, target);
            target = null;
        }
        selfEffects(client);
        Sky.tick(client);
        if (p.handSwinging) Knife.startTrick();

        if (ringTicks > 0) {
            double r = (7 - ringTicks) * 0.28;
            for (int i = 0; i < 28; i++) {
                double a = i * Math.PI * 2 / 28;
                spawn(dust(), ringX + Math.cos(a) * r, ringY, ringZ + Math.sin(a) * r, 0, 0, 0);
            }
            ringTicks--;
        }

        if (targetTicks > 0) targetTicks--;
        if (target != null && (targetTicks == 0 || !target.isAlive())) target = null;

        if (Feature.AURA.on && target != null) {
            double a = age * 0.4;
            double h = target.getY() + target.getHeight() * (0.5 + 0.5 * Math.sin(age * 0.15));
            for (int i = 0; i < 3; i++) {
                double b = a + i * Math.PI * 2 / 3;
                spawn(dust(), target.getX() + Math.cos(b) * 0.7, h, target.getZ() + Math.sin(b) * 0.7, 0, 0, 0);
            }
        }

        boolean onGround = p.isOnGround();
        if (Feature.JUMP.on && wasOnGround && !onGround && p.getVelocity().y > 0) {
            for (int i = 0; i < 36; i++) {
                double a = i * Math.PI * 2 / 36;
                spawn(dust(), p.getX() + Math.cos(a), p.getY() + 0.05, p.getZ() + Math.sin(a), 0, 0, 0);
            }
        }
        wasOnGround = onGround;

        if (Feature.TRAIL.on && p.getVelocity().horizontalLengthSquared() > 0.005) {
            spawn(dust(), p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
        }

        if (Feature.SNOW.on) {
            for (int i = 0; i < 15; i++) {
                spawn(ParticleTypes.SNOWFLAKE, p.getX() + rnd(12), p.getY() + 2 + rnd(3), p.getZ() + rnd(12),
                        0.25, -0.05, 0.05);
            }
        }
    }

    private static DustParticleEffect dust() {
        return new DustParticleEffect(Config.color(), 1.0f);
    }

    private void finisher(MinecraftClient client, LivingEntity e) {
        LightningEntity bolt = EntityType.LIGHTNING_BOLT.create(client.world, SpawnReason.TRIGGERED);
        if (bolt != null) {
            bolt.setPosition(e.getX(), e.getY(), e.getZ());
            bolt.setCosmetic(true);
            client.world.addEntity(bolt);
        }
        for (int i = 0; i < 60; i++) {
            spawn(ParticleTypes.END_ROD, e.getX(), e.getY() + 1, e.getZ(), rnd(0.4), rnd(0.4), rnd(0.4));
        }
    }

    private void selfEffects(MinecraftClient client) {
        var p = client.player;
        if (p.isInvisible()) return;
        boolean firstPerson = client.options.getPerspective().isFirstPerson();

        if (Feature.SELF_AURA.on) {
            for (int i = 0; i < 2; i++) {
                double a = age * 0.25 + i * Math.PI;
                double h = firstPerson ? 0.1 : 1.0 + Math.sin(age * 0.1 + i * Math.PI) * 0.8;
                spawn(dust(), p.getX() + Math.cos(a) * 0.9, p.getY() + h, p.getZ() + Math.sin(a) * 0.9, 0, 0, 0);
            }
        }
        if (Feature.FLAMES.on && age % 2 == 0) {
            spawn(ParticleTypes.SOUL_FIRE_FLAME, p.getX() + rnd(0.35), p.getY() + 0.1 + Math.random() * 0.3,
                    p.getZ() + rnd(0.35), 0, 0.02, 0);
        }
        if (Feature.PETALS.on) {
            spawn(ParticleTypes.CHERRY_LEAVES, p.getX() + rnd(7), p.getY() + 2.5 + rnd(1.5),
                    p.getZ() + rnd(7), 0, 0, 0);
        }
        if (Feature.STARS.on && age % 3 == 0) {
            spawn(ParticleTypes.END_ROD, p.getX() + rnd(4), p.getY() + 0.5 + Math.random() * 3,
                    p.getZ() + rnd(4), 0, 0.005, 0);
        }
    }

    private float shownHp = 1f;

    private void drawTarget(DrawContext c) {
        if (!Feature.TARGET_HUD.on || target == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        int x = mc.getWindow().getScaledWidth() / 2 + 20;
        int y = mc.getWindow().getScaledHeight() / 2 + 10;
        float hp = Math.max(0, Math.min(1, target.getHealth() / target.getMaxHealth()));
        shownHp += (hp - shownHp) * 0.12f;
        int color = 0xFF000000 | Config.color();
        Hud.round(c, x - 1, y - 1, 132, 40, 0x40000000 | Config.color());
        Hud.round(c, x, y, 130, 38, 0xE0101119);
        c.fill(x + 3, y + 7, x + 5, y + 31, color);
        c.drawTextWithShadow(mc.textRenderer, target.getName(), x + 10, y + 7, 0xFFFFFFFF);
        String text = String.format("%.1f HP", target.getHealth());
        c.drawTextWithShadow(mc.textRenderer, text, x + 10, y + 18, 0xFFAEB2C8);
        c.fill(x + 10, y + 30, x + 122, y + 33, 0xFF2A2E42);
        c.fill(x + 10, y + 30, x + 10 + (int) (112 * shownHp), y + 33, 0x90FFFFFF);
        c.fill(x + 10, y + 30, x + 10 + (int) (112 * hp), y + 33, color);
    }

    private static void spawn(ParticleEffect type, double x, double y, double z, double vx, double vy, double vz) {
        MinecraftClient.getInstance().particleManager.addParticle(type, x, y, z, vx, vy, vz);
    }

    private static double rnd(double range) {
        return (Math.random() - 0.5) * 2 * range;
    }
}
