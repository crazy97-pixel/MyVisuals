package de.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    public MenuScreen() { super(Text.literal("My Visuals")); }

    @Override
    protected void init() {
        int y = 30;
        for (Config.Feature f : Config.Feature.values()) {
            addDrawableChild(ButtonWidget.builder(label(f), b -> {
                f.on = !f.on;
                b.setMessage(label(f));
                Config.save();
            }).dimensions(width / 2 - 100, y, 200, 20).build());
            y += 22;
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Alles aus"), b -> {
            for (Config.Feature f : Config.Feature.values()) f.on = false;
            Config.save();
            clearAndInit();
        }).dimensions(width / 2 - 100, y + 4, 200, 20).build());
    }

    private static Text label(Config.Feature f) {
        return Text.literal(f.label + ": " + (f.on ? "§aAN" : "§cAUS"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 14, 0xFFB48CFF);
    }

    @Override
    public boolean shouldPause() { return false; }
}
