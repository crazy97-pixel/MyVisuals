package de.visuals;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class Config {
    public static final String[] CATEGORIES = {"Messer", "Kosmetik", "Effekte", "HUD", "Optionen"};

    public enum Feature {
        KNIFE("Karambit", 0),
        KNIFE_SPIN("Animationen beim Hauen", 0),

        WINGS("Flügel", 1),
        ORBIT("Kreisende Messer", 1),
        HAT("China-Hut", 1),
        HALO("Heiligenschein", 1),
        CROWN("Krone", 1),
        RINGS("Boden-Ringe", 1),
        SPIKES("Strahlen", 1),
        AURORA("Aurora-Himmel", 1),

        HIT("Hit-Animation", 2),
        LIGHTNING("Blitz bei Kill", 2),
        AURA("Aura um Gegner", 2),
        SELF_AURA("Aura um mich", 2),
        FLAMES("Blaue Flammen", 2),
        STARS("Sterne um mich", 2),
        PETALS("Kirschblüten", 2),
        SNOW("Schneesturm", 2),
        JUMP("Sprung-Kreise", 2),
        TRAIL("Lauf-Spur", 2),

        TARGET_HUD("Target HUD", 3),
        KEYS("Tasten-Anzeige", 3),
        INFO("FPS und Koordinaten", 3);

        public final String label;
        public final int category;
        public boolean on = false;
        Feature(String label, int category) {
            this.label = label;
            this.category = category;
        }
    }

    public enum Setting {
        KNIFE_SIZE("Messer-Größe", 0, 0.7f, 1.6f, 1.15f),
        KNIFE_THICK("Messer-Dicke", 0, 0.6f, 2.0f, 1.2f),
        ANIM_SPEED("Animations-Tempo", 0, 0.5f, 2.0f, 1.0f),
        WING_SIZE("Flügel-Größe", 1, 0.6f, 1.5f, 1.0f);

        public final String label;
        public final int category;
        public final float min, max;
        public float value;
        Setting(String label, int category, float min, float max, float value) {
            this.label = label;
            this.category = category;
            this.min = min;
            this.max = max;
            this.value = value;
        }

        public void set(float v) {
            value = Math.max(min, Math.min(max, v));
        }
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

    public static int colorOf(int index) {
        return COLORS[index];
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
        for (Setting s : Setting.values()) {
            try {
                s.set(Float.parseFloat(p.getProperty(s.name(), String.valueOf(s.value))));
            } catch (NumberFormatException ignored) {
                // Standardwert behalten
            }
        }
        for (Feature f : Feature.values()) f.on = Boolean.parseBoolean(p.getProperty(f.name(), "false"));
    }

    public static void save() {
        Properties p = new Properties();
        for (Setting s : Setting.values()) p.setProperty(s.name(), String.valueOf(s.value));
        for (Feature f : Feature.values()) p.setProperty(f.name(), String.valueOf(f.on));
        p.setProperty("color", String.valueOf(colorIndex));
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "My Visuals");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
