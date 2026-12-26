package de.visuals;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class Config {
    public enum Feature {
        KNIFE("Butterfly Messer"),
        KNIFE_SPIN("Messer-Trick beim Hauen"),
        HIT("Hit-Animation"),
        TARGET_HUD("Target HUD"),
        AURA("Aura um Gegner"),
        JUMP("Sprung-Kreise"),
        TRAIL("Lauf-Spur"),
        SNOW("Schneesturm"),
        WINGS("Flügel (F5)"),
        RINGS("Boden-Ringe (F5)"),
        SPIKES("Strahlen (F5)"),
        CROWN("Krone (F5)"),
        AURORA("Aurora-Himmel (F5)"),
        SELF_AURA("Aura um mich"),
        FLAMES("Blaue Flammen"),
        STARS("Sterne um mich"),
        LIGHTNING("Blitz bei Kill");

        public final String label;
        public boolean on = false;
        Feature(String label) { this.label = label; }
    }

    public static final String[] COLOR_NAMES = {"Lila", "Schatten", "Blau", "Weiß", "Rot"};
    private static final int[] COLORS = {0xB48CFF, 0xFFB8EE, 0x4FC3FF, 0xF0F0FF, 0xFF4F6D};
    public static int colorIndex = 0;

    public static int color() {
        return COLORS[colorIndex];
    }

    /** Dunkle Grundfarbe zur gewählten Farbe. */
    public static int darkColor() {
        if (colorIndex == 1) return 0x3B2438;
        int c = color();
        return (((c >> 16) & 255) * 2 / 5) << 16 | (((c >> 8) & 255) * 2 / 5) << 8 | ((c & 255) * 2 / 5);
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("myvisuals.properties");
    }

    public static void load() {
        if (!Files.exists(file())) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file())) {
            p.load(in);
        } catch (IOException e) {
            return;
        }
        try {
            colorIndex = Math.floorMod(Integer.parseInt(p.getProperty("color", "0")), COLORS.length);
        } catch (NumberFormatException e) {
            colorIndex = 0;
        }
        for (Feature f : Feature.values()) f.on = Boolean.parseBoolean(p.getProperty(f.name(), "false"));
    }

    public static void save() {
        Properties p = new Properties();
        for (Feature f : Feature.values()) p.setProperty(f.name(), String.valueOf(f.on));
        p.setProperty("color", String.valueOf(colorIndex));
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "My Visuals");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
