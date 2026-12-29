package de.visuals;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {
    private static final float[] KNOBS = new float[Config.Feature.values().length];
    private static int tab = 0;
    private boolean waitingForKey;
    private Config.Setting dragging;
    private final long opened = Util.getMeasuringTimeMs();

    // kleine Pixel-Symbole für die Seitenleiste
    private static final String[][] ICONS = {
            {"..####.", ".##..##", ".#.....", ".##....", "..##...", "...###.", "....###"},
            {"...#...", "...#...", ".#####.", "..###..", "..###..", ".##.##.", ".#...#."},
            {"...#...", "..###..", ".##.##.", "##...##", ".##.##.", "..###..", "...#..."},
            {"..###..", ".###...", "###....", "###....", "###...#", ".###.##", "..####."},
            {"#######", ".......", "#####..", ".......", "#######", ".......", "###...."},
            {"..#.#..", ".#####.", "###.###", ".#...#.", "###.###", ".#####.", "..#.#.."}
    };

    public MenuScreen() { super(Text.literal("My Visuals")); }

    // ------------------------------------------------------------ Aufteilung

    private int w() { return Math.min(500, width - 10); }
    private int h() { return Math.min(262, height - 10); }
    private int left() { return (width - w()) / 2; }
    private int top() { return (height - h()) / 2; }
    private int side() { return 92; }
    private int preview() { return w() >= 420 ? 112 : 0; }
    private int contentX() { return left() + side() + 6; }
    private int contentW() { return w() - side() - 12 - (preview() > 0 ? preview() + 6 : 0); }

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

    private int listTop() { return top() + 38; }

    private int rowStep() {
        int n = Math.max(1, features().size());
        int space = h() - 44 - settings().size() * 29 - (tab == 0 ? 28 : 0);
        return Math.min(34, space / n);
    }

    private int rowY(int i) { return listTop() + i * rowStep(); }
    private int sliderY(int i) { return listTop() + features().size() * rowStep() + 2 + i * 29; }
    private int navY(int i) { return top() + 40 + i * 25; }

    // ------------------------------------------------------------ Zeichnen

    private static void round(DrawContext c, int x, int y, int w, int h, int color) {
        Hud.round(c, x, y, w, h, color);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private static void icon(DrawContext c, int index, int x, int y, int color) {
        String[] rows = ICONS[index];
        for (int r = 0; r < rows.length; r++) {
            for (int k = 0; k < rows[r].length(); k++) {
                if (rows[r].charAt(k) == '#') c.fill(x + k, y + r, x + k + 1, y + r + 1, color);
            }
        }
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        float in = Math.min(1f, (Util.getMeasuringTimeMs() - opened) / 180f);
        in = 1 - (1 - in) * (1 - in);
        int rgb = Config.color();
        int accent = 0xFF000000 | rgb;
        int x = left(), y = top(), w = w(), h = h();
        c.fillGradient(0, 0, width, height, (int) (in * 0x50) << 24, (int) (in * 0x90) << 24 | rgb / 4 & 0x3F3F3F);

        // Fenster mit Schatten und Leuchtrand
        for (int i = 4; i >= 1; i--) round(c, x - i, y - i + 2, w + i * 2, h + i * 2, 0x18000000);
        round(c, x - 1, y - 1, w + 2, h + 2, 0x70000000 | rgb);
        round(c, x, y, w, h, 0xFA0E0F17);
        c.fillGradient(x + 3, y + 3, x + w - 3, y + 44, 0x30000000 | rgb, rgb);
        round(c, x + 4, y + 4, side() - 6, h - 8, 0xE0151723);

        // Logo
        round(c, x + 10, y + 10, 20, 20, accent);
        icon(c, 0, x + 17, y + 17, 0xFFFFFFFF);
        c.drawTextWithShadow(textRenderer, "Visuals", x + 35, y + 12, 0xFFFFFFFF);
        c.drawTextWithShadow(textRenderer, "v2", x + 35, y + 22, accent);

        for (int i = 0; i < Config.CATEGORIES.length; i++) {
            int ty = navY(i);
            boolean active = tab == i;
            if (active) {
                round(c, x + 8, ty, side() - 14, 21, 0x60000000 | rgb);
                c.fill(x + 8, ty + 5, x + 10, ty + 16, accent);
            } else if (inside(mouseX, mouseY, x + 8, ty, side() - 14, 21)) {
                round(c, x + 8, ty, side() - 14, 21, 0xFF222537);
            }
            icon(c, i, x + 15, ty + 7, active ? 0xFFFFFFFF : 0xFF6E7292);
            c.drawTextWithShadow(textRenderer, Config.CATEGORIES[i], x + 28, ty + 7,
                    active ? 0xFFFFFFFF : 0xFF9A9DB5);
        }

        // Kopfzeile
        int cx = contentX(), cw = contentW();
        c.drawTextWithShadow(textRenderer, Config.CATEGORIES[tab], cx + 4, y + 14, 0xFFFFFFFF);
        int active = 0;
        for (Config.Feature f : features()) if (f.on) active++;
        if (tab != Config.OPTIONS) {
            String count = active + " / " + features().size() + " an";
            c.drawTextWithShadow(textRenderer, count, cx + cw - textRenderer.getWidth(count) - 2, y + 14, 0xFF7E82A0);
        }
        c.fillGradient(cx + 2, y + 28, cx + cw, y + 29, accent, accent);

        List<Config.Feature> list = features();
        int rh = rowStep() - 2;
        for (int i = 0; i < list.size(); i++) {
            Config.Feature f = list.get(i);
            int by = rowY(i);
            boolean hover = inside(mouseX, mouseY, cx, by, cw, rh);
            round(c, cx, by, cw, rh, hover ? 0xFF262A3E : f.on ? 0xFF1D2031 : 0xFF171925);
            if (f.on) c.fill(cx + 2, by + 4, cx + 4, by + rh - 4, accent);
            int nameColor = f.on ? 0xFFFFFFFF : 0xFFA2A5BD;
            if (rh >= 24) {
                c.drawTextWithShadow(textRenderer, f.label, cx + 9, by + rh / 2 - 9, nameColor);
                c.drawTextWithShadow(textRenderer, f.info, cx + 9, by + rh / 2 + 2, 0xFF6A6E8C);
            } else {
                int ty = by + (rh - 8) / 2;
                c.drawTextWithShadow(textRenderer, f.label, cx + 9, ty, nameColor);
                int right = cx + cw - 32 - textRenderer.getWidth(f.info);
                if (right > cx + 15 + textRenderer.getWidth(f.label)) {
                    c.drawTextWithShadow(textRenderer, f.info, right, ty, 0xFF5C607C);
                }
            }

            int n = f.ordinal();
            KNOBS[n] += ((f.on ? 1f : 0f) - KNOBS[n]) * Math.min(1f, delta * 0.5f);
            int sx = cx + cw - 26, sy = by + rh / 2 - 5;
            round(c, sx, sy, 21, 11, f.on ? accent : 0xFF34384F);
            round(c, sx + 1 + Math.round(KNOBS[n] * 10), sy + 1, 9, 9, 0xFFFFFFFF);
        }

        List<Config.Setting> sliders = settings();
        for (int i = 0; i < sliders.size(); i++) {
            Config.Setting s = sliders.get(i);
            int by = sliderY(i);
            round(c, cx, by, cw, 27, 0xFF171925);
            c.drawTextWithShadow(textRenderer, s.label, cx + 9, by + 5, 0xFFFFFFFF);
            String value = Math.round(s.value * 100) + "%";
            c.drawTextWithShadow(textRenderer, value, cx + cw - 8 - textRenderer.getWidth(value), by + 5, accent);
            float part = (s.value - s.min) / (s.max - s.min);
            int filled = Math.round(part * (cw - 18));
            round(c, cx + 9, by + 18, cw - 18, 4, 0xFF34384F);
            c.fill(cx + 9, by + 19, cx + 9 + filled, by + 21, accent);
            round(c, cx + 6 + filled, by + 16, 8, 8, 0xFFFFFFFF);
        }

        if (tab == 0) knifeChooser(c, mouseX, mouseY);
        if (tab == Config.OPTIONS) options(c, mouseX, mouseY);
        if (preview() > 0) drawPreview(c, mouseX, mouseY);
    }

    private int chooserY() { return sliderY(settings().size()) + 1; }

    private void knifeChooser(DrawContext c, int mouseX, int mouseY) {
        int n = Config.KNIFE_NAMES.length, each = contentW() / n;
        for (int i = 0; i < n; i++) {
            int bx = contentX() + i * each;
            boolean on = Config.knifeType == i;
            boolean hover = inside(mouseX, mouseY, bx, chooserY(), each - 2, 24);
            round(c, bx, chooserY(), each - 2, 24,
                    on ? 0xA0000000 | Config.color() : hover ? 0xFF262A3E : 0xFF171925);
            c.drawCenteredTextWithShadow(textRenderer, Config.KNIFE_NAMES[i], bx + each / 2 - 1, chooserY() + 8,
                    on ? 0xFFFFFFFF : 0xFFA2A5BD);
        }
    }

    // Live-Vorschau: deine Figur mit allem, was an ist
    private void drawPreview(DrawContext c, int mouseX, int mouseY) {
        int pw = preview(), px = left() + w() - pw - 5, py = top() + 5, ph = h() - 10;
        round(c, px, py, pw, ph, 0xE0151723);
        c.fillGradient(px + 3, py + ph / 2, px + pw - 3, py + ph - 3, Config.color(), 0x45000000 | Config.color());
        c.drawCenteredTextWithShadow(textRenderer, "Vorschau", px + pw / 2, py + 7, 0xFF9A9DB5);
        if (client.player != null) {
            int size = Math.min(ph / 4, pw * 2 / 7);
            InventoryScreen.drawEntity(c, px + 2, py + 18, px + pw - 2, py + ph - 14, size, 0.0625f,
                    mouseX, mouseY, client.player);
            c.drawCenteredTextWithShadow(textRenderer, client.player.getName(), px + pw / 2, py + ph - 12, 0xFFFFFFFF);
        }
    }

    private void options(DrawContext c, int mouseX, int mouseY) {
        int bx = contentX(), y = listTop(), bw = contentW(), half = (bw - 6) / 2;
        round(c, bx, y, bw, 52, 0xFF171925);
        c.drawTextWithShadow(textRenderer, "Farbe: " + Config.COLOR_NAMES[Config.colorIndex], bx + 9, y + 7, 0xFFFFFFFF);
        for (int i = 0; i < Config.COLOR_NAMES.length; i++) {
            int sx = bx + 9 + i * 30;
            if (i == Config.colorIndex) round(c, sx - 2, y + 22, 26, 26, 0xFFFFFFFF);
            round(c, sx, y + 24, 22, 22, 0xFF000000 | Config.colorOf(i));
        }
        String key = waitingForKey ? "Drücke eine Taste..."
                : "Menü-Taste: " + VisualsMod.menuKey.getBoundKeyLocalizedText().getString();
        button(c, mouseX, mouseY, bx, y + 58, bw, key);
        button(c, mouseX, mouseY, bx, y + 84, half, "Alles an");
        button(c, mouseX, mouseY, bx + half + 6, y + 84, half, "Alles aus");
    }

    private void button(DrawContext c, int mouseX, int mouseY, int x, int y, int w, String text) {
        boolean hover = inside(mouseX, mouseY, x, y, w, 22);
        round(c, x, y, w, 22, hover ? 0x70000000 | Config.color() : 0xFF1D2031);
        c.drawCenteredTextWithShadow(textRenderer, text, x + w / 2, y + 7, 0xFFFFFFFF);
    }

    // ------------------------------------------------------------ Eingaben

    private void slide(double mx) {
        float part = (float) ((mx - contentX() - 9) / (contentW() - 18));
        dragging.set(dragging.min + part * (dragging.max - dragging.min));
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() != 0) return super.mouseClicked(click, doubled);
        double mx = click.x(), my = click.y();

        for (int i = 0; i < Config.CATEGORIES.length; i++) {
            if (inside(mx, my, left() + 8, navY(i), side() - 14, 21)) {
                tab = i;
                waitingForKey = false;
                return true;
            }
        }
        List<Config.Feature> list = features();
        for (int i = 0; i < list.size(); i++) {
            if (inside(mx, my, contentX(), rowY(i), contentW(), rowStep() - 2)) {
                list.get(i).on = !list.get(i).on;
                Config.save();
                return true;
            }
        }
        List<Config.Setting> sliders = settings();
        for (int i = 0; i < sliders.size(); i++) {
            if (inside(mx, my, contentX(), sliderY(i), contentW(), 27)) {
                dragging = sliders.get(i);
                slide(mx);
                return true;
            }
        }
        if (tab == 0) {
            int each = contentW() / Config.KNIFE_NAMES.length;
            for (int i = 0; i < Config.KNIFE_NAMES.length; i++) {
                if (inside(mx, my, contentX() + i * each, chooserY(), each - 2, 24)) {
                    Config.knifeType = i;
                    Config.Feature.KNIFE.on = true;
                    Config.save();
                    return true;
                }
            }
        }
        if (tab == Config.OPTIONS) {
            int bx = contentX(), y = listTop(), bw = contentW(), half = (bw - 6) / 2;
            for (int i = 0; i < Config.COLOR_NAMES.length; i++) {
                if (inside(mx, my, bx + 9 + i * 30, y + 24, 22, 22)) Config.colorIndex = i;
            }
            if (inside(mx, my, bx, y + 58, bw, 22)) waitingForKey = true;
            if (inside(mx, my, bx, y + 84, half, 22)) {
                for (Config.Feature f : Config.Feature.values()) f.on = true;
            }
            if (inside(mx, my, bx + half + 6, y + 84, half, 22)) {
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
