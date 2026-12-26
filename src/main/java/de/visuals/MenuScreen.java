package de.visuals;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    public MenuScreen() { super(Text.literal("My Visuals")); }

    @Override
    protected void init() {
        int i = 0;
        for (Config.Feature f : Config.Feature.values()) {
            addDrawableChild(ButtonWidget.builder(label(f), b -> {
                f.on = !f.on;
                b.setMessage(label(f));
                Config.save();
            }).dimensions(width / 2 - 154 + (i % 2) * 158, 30 + (i / 2) * 22, 150, 20).build());
            i++;
        }
        int y = 30 + ((i + 1) / 2) * 22 + 4;
        addDrawableChild(ButtonWidget.builder(colorLabel(), b -> {
            Config.colorIndex = (Config.colorIndex + 1) % Config.COLOR_NAMES.length;
            b.setMessage(colorLabel());
            Config.save();
        }).dimensions(width / 2 - 154, y, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Alles an"), b -> {
            for (Config.Feature f : Config.Feature.values()) f.on = true;
            Config.save();
            clearAndInit();
        }).dimensions(width / 2 - 50, y, 100, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Alles aus"), b -> {
            for (Config.Feature f : Config.Feature.values()) f.on = false;
            Config.save();
            clearAndInit();
        }).dimensions(width / 2 + 54, y, 100, 20).build());
    }

    private static Text colorLabel() {
        return Text.literal("Farbe: " + Config.COLOR_NAMES[Config.colorIndex]);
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
