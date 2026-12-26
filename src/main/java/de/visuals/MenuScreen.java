package de.visuals;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class MenuScreen extends Screen {
    private static final int W = 330;
    private static final int ROW = 20;
    private boolean waitingForKey;

    public MenuScreen() { super(Text.literal("My Visuals")); }

    private int rows() { return (Config.Feature.values().length + 1) / 2; }
    private int panelHeight() { return 30 + rows() * ROW + 30; }
    private int left() { return (width - W) / 2; }
    private int top() { return (height - panelHeight()) / 2; }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        int accent = 0xFF000000 | Config.color();
        int x = left(), y = top(), h = panelHeight();

        c.fill(x - 1, y - 1, x + W + 1, y + h + 1, accent);
        c.fill(x, y, x + W, y + h, 0xF20E0D14);
        c.fill(x, y, x + W, y + 24, 0xFF17151F);
        c.fill(x, y + 24, x + W, y + 25, accent);
        c.drawTextWithShadow(textRenderer, "MY VISUALS", x + 10, y + 8, accent);

        Config.Feature[] features = Config.Feature.values();
        for (int i = 0; i < features.length; i++) {
            int bx = x + 6 + (i % 2) * 161;
            int by = y + 30 + (i / 2) * ROW;
            boolean on = features[i].on;
            c.fill(bx, by, bx + 157, by + 18, inside(mouseX, mouseY, bx, by, 157, 18) ? 0xFF2A2736 : 0xFF1B1924);
            if (on) c.fill(bx, by, bx + 2, by + 18, accent);
            c.drawTextWithShadow(textRenderer, features[i].label, bx + 7, by + 5, on ? 0xFFFFFFFF : 0xFF8F8CA0);
            // Schalter
            int sx = bx + 135;
            c.fill(sx, by + 5, sx + 18, by + 13, on ? accent : 0xFF3A3748);
            int knob = on ? sx + 10 : sx;
            c.fill(knob, by + 4, knob + 8, by + 14, 0xFFFFFFFF);
        }

        int fy = y + h - 24;
        String keyName = waitingForKey ? "Drücke eine Taste..."
                : "Taste: " + VisualsMod.menuKey.getBoundKeyLocalizedText().getString();
        button(c, mouseX, mouseY, x + 6, fy, 118, keyName);
        button(c, mouseX, mouseY, x + 128, fy, 76, Config.COLOR_NAMES[Config.colorIndex]);
        button(c, mouseX, mouseY, x + 208, fy, 56, "Alles an");
        button(c, mouseX, mouseY, x + 268, fy, 56, "Alles aus");
    }

    private void button(DrawContext c, int mouseX, int mouseY, int x, int y, int w, String text) {
        c.fill(x, y, x + w, y + 18, inside(mouseX, mouseY, x, y, w, 18) ? 0xFF3A3550 : 0xFF23202F);
        c.drawCenteredTextWithShadow(textRenderer, text, x + w / 2, y + 5, 0xFFFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        double mx = click.x(), my = click.y();
        int x = left(), y = top();
        Config.Feature[] features = Config.Feature.values();
        for (int i = 0; i < features.length; i++) {
            if (inside(mx, my, x + 6 + (i % 2) * 161, y + 30 + (i / 2) * ROW, 157, 18)) {
                features[i].on = !features[i].on;
                Config.save();
                return true;
            }
        }
        int fy = y + panelHeight() - 24;
        if (inside(mx, my, x + 6, fy, 118, 18)) {
            waitingForKey = true;
        } else if (inside(mx, my, x + 128, fy, 76, 18)) {
            Config.colorIndex = (Config.colorIndex + 1) % Config.COLOR_NAMES.length;
        } else if (inside(mx, my, x + 208, fy, 56, 18)) {
            for (Config.Feature f : features) f.on = true;
        } else if (inside(mx, my, x + 268, fy, 56, 18)) {
            for (Config.Feature f : features) f.on = false;
        } else {
            return super.mouseClicked(click, doubled);
        }
        Config.save();
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (waitingForKey) {
            // ESC bricht ab, jede andere Taste wird die neue Menü-Taste
            if (input.key() != GLFW.GLFW_KEY_ESCAPE) {
                VisualsMod.menuKey.setBoundKey(InputUtil.Type.KEYSYM.createFromCode(input.key()));
                KeyBinding.updateKeysByCode();
                client.options.write();
            }
            waitingForKey = false;
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean shouldPause() { return false; }
}
