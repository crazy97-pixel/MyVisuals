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
import org.lwjgl.glfw.GLFW;

public class VisualsMod implements ClientModInitializer {
    private LivingEntity target;
    private int targetTicks;
    private boolean wasOnGround = true;
    private int age;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyBinding menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "Visuals Menü", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of("myvisuals", "main"))));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity living) {
                target = living;
                targetTicks = 60;
                if (Feature.HIT.on) burst(living);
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
                (context, counter) -> drawTarget(context));
    }

    private void burst(LivingEntity e) {
        for (int i = 0; i < 20; i++) {
            spawn(ParticleTypes.END_ROD, e.getX(), e.getBodyY(0.6), e.getZ(),
                    rnd(0.3), rnd(0.3), rnd(0.3));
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
        if (Feature.STARS.on && age % 3 == 0) {
            spawn(ParticleTypes.END_ROD, p.getX() + rnd(4), p.getY() + 0.5 + Math.random() * 3,
                    p.getZ() + rnd(4), 0, 0.005, 0);
        }
    }

    private void drawTarget(DrawContext c) {
        if (!Feature.TARGET_HUD.on || target == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        int x = mc.getWindow().getScaledWidth() / 2 + 20;
        int y = mc.getWindow().getScaledHeight() / 2 + 10;
        float hp = Math.max(0, Math.min(1, target.getHealth() / target.getMaxHealth()));
        c.fill(x, y, x + 120, y + 34, 0xAA101018);
        c.drawTextWithShadow(mc.textRenderer, target.getName(), x + 6, y + 6, 0xFFFFFFFF);
        c.drawTextWithShadow(mc.textRenderer, String.format("%.1f HP", target.getHealth()), x + 6, y + 17, 0xFFBBBBBB);
        c.fill(x + 6, y + 28, x + 114, y + 31, 0xFF333344);
        c.fill(x + 6, y + 28, x + 6 + (int) (108 * hp), y + 31, 0xFF000000 | Config.color());
    }

    private static void spawn(ParticleEffect type, double x, double y, double z, double vx, double vy, double vz) {
        MinecraftClient.getInstance().particleManager.addParticle(type, x, y, z, vx, vy, vz);
    }

    private static double rnd(double range) {
        return (Math.random() - 0.5) * 2 * range;
    }
}
