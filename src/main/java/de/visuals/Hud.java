package de.visuals;

import de.visuals.Config.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;

/** Tasten-Anzeige und Info-Anzeige. */
public class Hud {
    // Rechteck mit abgerundeten Ecken
    public static void round(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 3, y, x + w - 3, y + 1, color);
        c.fill(x + 1, y + 1, x + w - 1, y + 3, color);
        c.fill(x, y + 3, x + w, y + h - 3, color);
        c.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, color);
        c.fill(x + 3, y + h - 1, x + w - 3, y + h, color);
    }

    public static void draw(DrawContext c) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        if (Feature.INFO.on) {
            String text = String.format("%d FPS  |  XYZ %d %d %d", mc.getCurrentFps(),
                    mc.player.getBlockX(), mc.player.getBlockY(), mc.player.getBlockZ());
            int w = mc.textRenderer.getWidth(text);
            round(c, 4, 4, w + 14, 17, 0xC0101119);
            c.fill(7, 8, 9, 17, 0xFF000000 | Config.color());
            c.drawTextWithShadow(mc.textRenderer, text, 13, 9, 0xFFFFFFFF);
        }
        if (Feature.KEYS.on) {
            var o = mc.options;
            int x = 6;
            int y = mc.getWindow().getScaledHeight() - 96;
            key(c, mc, o.forwardKey, "W", x + 22, y, 20);
            key(c, mc, o.leftKey, "A", x, y + 22, 20);
            key(c, mc, o.backKey, "S", x + 22, y + 22, 20);
            key(c, mc, o.rightKey, "D", x + 44, y + 22, 20);
            key(c, mc, o.attackKey, "LMB", x, y + 44, 31);
            key(c, mc, o.useKey, "RMB", x + 33, y + 44, 31);
            key(c, mc, o.jumpKey, "___", x, y + 66, 64);
        }
    }

    private static void key(DrawContext c, MinecraftClient mc, KeyBinding key, String name, int x, int y, int w) {
        boolean down = key.isPressed();
        round(c, x, y, w, 20, down ? 0xE0000000 | Config.color() : 0xA0101119);
        c.drawCenteredTextWithShadow(mc.textRenderer, name, x + w / 2, y + 6, 0xFFFFFFFF);
    }
}
