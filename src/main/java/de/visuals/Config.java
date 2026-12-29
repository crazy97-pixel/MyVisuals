package de.visuals;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class Config {
    public static final String[] CATEGORIES = {"Messer", "Kosmetik", "Effekte", "Himmel", "HUD", "Optionen"};
    public static final int OPTIONS = 5;

    public enum Feature {
        KNIFE("Messer", "in der rechten Hand", 0),
        KNIFE_SPIN("Schwing-Animation", "beim Hauen", 0),
        SWORD_ONLY("Nur mit Schwert", "sonst normales Item", 0),

        WINGS("Flügel", "Federn, F5", 1),
        ORBIT("Kreis-Messer", "schweben um dich", 1),
        HAT("China-Hut", "F5", 1),
        HALO("Heiligenschein", "F5", 1),
        CROWN("Krone", "F5", 1),
        RINGS("Boden-Ringe", "F5", 1),
        SPIKES("Strahlen", "am Rücken", 1),

        HIT("Hit-Animation", "beim Treffen", 2),
        LIGHTNING("Blitz bei Kill", "Finisher", 2),
        AURA("Gegner-Aura", "um dein Ziel", 2),
        SELF_AURA("Eigene Aura", "um dich", 2),
        FLAMES("Blaue Flammen", "am Boden", 2),
        STARS("Funken", "um dich", 2),
        PETALS("Kirschblüten", "fallen", 2),
        SNOW("Schneesturm", "Schnee", 2),
        JUMP("Sprung-Kreise", "beim Springen", 2),
        TRAIL("Lauf-Spur", "beim Laufen", 2),

        AURORA("Polarlicht", "nachts am schönsten", 3),
        SHOOTING("Sternschnuppen", "fliegen vorbei", 3),
        SKY_STARS("Sternenhimmel", "funkelt", 3),

        TARGET_HUD("Target HUD", "Leben vom Gegner", 4),
        KEYS("Tasten-Anzeige", "WASD und Maus", 4),
        INFO("FPS + Position", "oben links", 4);

        public final String label;
        public final String info;
        public final int category;
        public boolean on = false;
        Feature(String label, String info, int category) {
            this.label = label;
            this.info = info;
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

    static {
        Feature.SWORD_ONLY.on = true; // von Anfang an nur beim Schwert
    }

    public static final String[] COLOR_NAMES = {"Lila", "Schatten", "Blau", "Weiß", "Rot"};
    private static final int[] COLORS = {0xB48CFF, 0xFFB8EE, 0x4FC3FF, 0xF0F0FF, 0xFF4F6D};
    public static int colorIndex = 0;

    public static final String[] KNIFE_NAMES = {"Karambit", "Butterfly", "Kunai", "Dolch", "Katana"};
    public static int knifeType = 0;

    /** Karambit und Kunai haben einen Fingerring. */
    public static boolean knifeHasRing() {
        return knifeType == 0 || knifeType == 2;
    }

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
        try {
            knifeType = Math.floorMod(Integer.parseInt(p.getProperty("knife", "0")), KNIFE_NAMES.length);
        } catch (NumberFormatException e) {
            knifeType = 0;
        }
        for (Setting s : Setting.values()) {
            try {
                s.set(Float.parseFloat(p.getProperty(s.name(), String.valueOf(s.value))));
            } catch (NumberFormatException ignored) {
                // Standardwert behalten
            }
        }
        for (Feature f : Feature.values()) f.on = Boolean.parseBoolean(p.getProperty(f.name(), String.valueOf(f.on)));
    }

    public static void save() {
        Properties p = new Properties();
        for (Setting s : Setting.values()) p.setProperty(s.name(), String.valueOf(s.value));
        for (Feature f : Feature.values()) p.setProperty(f.name(), String.valueOf(f.on));
        p.setProperty("color", String.valueOf(colorIndex));
        p.setProperty("knife", String.valueOf(knifeType));
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "My Visuals");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
