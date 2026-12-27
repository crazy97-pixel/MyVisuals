package de.visuals;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {
    private static final int W = 420;
    private static final int H = 244;
    private static final int SIDE = 100;
    private static final int CARD_W = 151;
    private static final String[] ICONS = {"⚔", "★", "✦", "☰", "⚙"};
    private static final float[] KNOBS = new float[Config.Feature.values().length];
    private static int tab = 0;
    private boolean waitingForKey;
    private Config.Setting dragging;

    public MenuScreen() { super(Text.literal("My Visuals")); }

    private int left() { return (width - W) / 2; }
    private int top() { return (height - H) / 2; }

    private List<Config.Feature> features() {
        List<Config.Feature> list = new ArrayList<>();
        for (Config.Feature f : Config.Feature.values()) {
            if (f.category == tab) list.add(f);
        }
        return list;
    }

    private List<Config.Setting> settings() {
        List<Config.Setting> list = new ArrayList<>();
        for (Config.Setting s : Config.Setting.values()) {
            if (s.category == tab) list.add(s);
        }
        return list;
    }

    private int cardX(int i) { return left() + SIDE + 8 + (i % 2) * (CARD_W + 6); }
    private int cardY(int i) { return top() + 36 + (i / 2) * 27; }
    private int sliderY(int i) { return top() + 36 + ((features().size() + 1) / 2) * 27 + 4 + i * 30; }

    // Rechteck mit abgerundeten Ecken
    private static void round(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 2, y, x + w - 2, y + 1, color);
        c.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        c.fill(x, y + 2, x + w, y + h - 2, color);
        c.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        c.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        int rgb = Config.color();
        int accent = 0xFF000000 | rgb;
        int x = left(), y = top();

        round(c, x - 3, y - 3, W + 6, H + 6, 0x30000000 | rgb);
        round(c, x, y, W, H, 0xF6101119);
        round(c, x + 4, y + 4, SIDE - 8, H - 8, 0xFF161824);

        // Logo
        round(c, x + 12, y + 11, 18, 18, accent);
        c.drawCenteredTextWithShadow(textRenderer, "V", x + 21, y + 16, 0xFFFFFFFF);
        c.drawTextWithShadow(textRenderer, "Visuals", x + 35, y + 16, 0xFFFFFFFF);

        // Seitenleiste
        for (int i = 0; i < Config.CATEGORIES.length; i++) {
            int ty = y + 42 + i * 24;
            boolean active = tab == i;
            if (active) {
                round(c, x + 9, ty, SIDE - 18, 20, 0x55000000 | rgb);
                c.fill(x + 9, ty + 4, x + 11, ty + 16, accent);
            } else if (inside(mouseX, mouseY, x + 9, ty, SIDE - 18, 20)) {
                round(c, x + 9, ty, SIDE - 18, 20, 0xFF222536);
            }
            c.drawTextWithShadow(textRenderer, ICONS[i], x + 16, ty + 6, active ? accent : 0xFF6E7290);
            c.drawTextWithShadow(textRenderer, Config.CATEGORIES[i], x + 30, ty + 6,
                    active ? 0xFFFFFFFF : 0xFF9A9DB5);
        }

        // Spieler unten links
        if (client.player != null) {
            c.drawTextWithShadow(textRenderer, client.player.getName(), x + 12, y + H - 19, 0xFF9A9DB5);
        }

        // Kopfzeile
        c.drawTextWithShadow(textRenderer, Config.CATEGORIES[tab], x + SIDE + 10, y + 14, 0xFFFFFFFF);
        c.fill(x + SIDE + 8, y + 29, x + W - 8, y + 30, 0xFF262A3D);

        List<Config.Feature> list = features();
        for (int i = 0; i < list.size(); i++) {
            Config.Feature f = list.get(i);
            int bx = cardX(i), by = cardY(i);
            boolean hover = inside(mouseX, mouseY, bx, by, CARD_W, 23);
            round(c, bx, by, CARD_W, 23, hover ? 0xFF25283A : 0xFF1A1C29);
            String label = textRenderer.trimToWidth(f.label, CARD_W - 36);
            c.drawTextWithShadow(textRenderer, label, bx + 7, by + 8, f.on ? 0xFFFFFFFF : 0xFF8A8EA8);

            int n = f.ordinal();
            KNOBS[n] += ((f.on ? 1f : 0f) - KNOBS[n]) * Math.min(1f, delta * 0.5f);
            int sx = bx + CARD_W - 27;
            round(c, sx, by + 7, 20, 10, f.on ? accent : 0xFF353950);
            round(c, sx + 1 + Math.round(KNOBS[n] * 10), by + 8, 8, 8, 0xFFFFFFFF);
        }

        List<Config.Setting> sliders = settings();
        for (int i = 0; i < sliders.size(); i++) {
            Config.Setting s = sliders.get(i);
            int bx = cardX(0), by = sliderY(i), bw = CARD_W * 2 + 6;
            round(c, bx, by, bw, 27, 0xFF1A1C29);
            c.drawTextWithShadow(textRenderer, s.label, bx + 7, by + 5, 0xFFFFFFFF);
            String value = Math.round(s.value * 100) + "%";
            c.drawTextWithShadow(textRenderer, value, bx + bw - 7 - textRenderer.getWidth(value), by + 5, accent);
            float part = (s.value - s.min) / (s.max - s.min);
            int filled = Math.round(part * (bw - 14));
            c.fill(bx + 7, by + 19, bx + bw - 7, by + 21, 0xFF353950);
            c.fill(bx + 7, by + 19, bx + 7 + filled, by + 21, accent);
            round(c, bx + 4 + filled, by + 17, 6, 6, 0xFFFFFFFF);
        }

        if (tab == 4) options(c, mouseX, mouseY);
    }

    private void options(DrawContext c, int mouseX, int mouseY) {
        int bx = cardX(0), y = top() + 36, bw = CARD_W * 2 + 6;
        round(c, bx, y, bw, 52, 0xFF1A1C29);
        c.drawTextWithShadow(textRenderer, "Farbe: " + Config.COLOR_NAMES[Config.colorIndex], bx + 8, y + 7, 0xFFFFFFFF);
        for (int i = 0; i < Config.COLOR_NAMES.length; i++) {
            int sx = bx + 8 + i * 30;
            if (i == Config.colorIndex) round(c, sx - 2, y + 22, 26, 26, 0xFFFFFFFF);
            round(c, sx, y + 24, 22, 22, 0xFF000000 | Config.colorOf(i));
        }
        String key = waitingForKey ? "Drücke eine Taste..."
                : "Menü-Taste: " + VisualsMod.menuKey.getBoundKeyLocalizedText().getString();
        button(c, mouseX, mouseY, bx, y + 58, bw, key);
        button(c, mouseX, mouseY, bx, y + 84, CARD_W, "Alles an");
        button(c, mouseX, mouseY, bx + CARD_W + 6, y + 84, CARD_W, "Alles aus");
    }

    private void button(DrawContext c, int mouseX, int mouseY, int x, int y, int w, String text) {
        round(c, x, y, w, 22, inside(mouseX, mouseY, x, y, w, 22) ? 0xFF2E3248 : 0xFF1A1C29);
        c.drawCenteredTextWithShadow(textRenderer, text, x + w / 2, y + 7, 0xFFFFFFFF);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void slide(double mx) {
        float part = (float) ((mx - cardX(0) - 7) / (CARD_W * 2 + 6 - 14));
        dragging.set(dragging.min + part * (dragging.max - dragging.min));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        double mx = click.x(), my = click.y();

        for (int i = 0; i < Config.CATEGORIES.length; i++) {
            if (inside(mx, my, left() + 9, top() + 42 + i * 24, SIDE - 18, 20)) {
                tab = i;
                waitingForKey = false;
                return true;
            }
        }
        List<Config.Feature> list = features();
        for (int i = 0; i < list.size(); i++) {
            if (inside(mx, my, cardX(i), cardY(i), CARD_W, 23)) {
                list.get(i).on = !list.get(i).on;
                Config.save();
                return true;
            }
        }
        List<Config.Setting> sliders = settings();
        for (int i = 0; i < sliders.size(); i++) {
            if (inside(mx, my, cardX(0), sliderY(i), CARD_W * 2 + 6, 27)) {
                dragging = sliders.get(i);
                slide(mx);
                return true;
            }
        }
        if (tab == 4) {
            int bx = cardX(0), y = top() + 36;
            for (int i = 0; i < Config.COLOR_NAMES.length; i++) {
                if (inside(mx, my, bx + 8 + i * 30, y + 24, 22, 22)) Config.colorIndex = i;
            }
            if (inside(mx, my, bx, y + 58, CARD_W * 2 + 6, 22)) waitingForKey = true;
            if (inside(mx, my, bx, y + 84, CARD_W, 22)) {
                for (Config.Feature f : Config.Feature.values()) f.on = true;
            }
            if (inside(mx, my, bx + CARD_W + 6, y + 84, CARD_W, 22)) {
                for (Config.Feature f : Config.Feature.values()) f.on = false;
            }
            Config.save();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        if (dragging != null) {
            slide(click.x());
            return true;
        }
        return super.mouseDragged(click, offsetX, offsetY);
    }

    @Override
    public boolean mouseReleased(Click click) {
        if (dragging != null) {
            dragging = null;
            Config.save();
            return true;
        }
        return super.mouseReleased(click);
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
