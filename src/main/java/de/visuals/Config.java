package de.visuals;

import net.fabricmc.loader.api.FabricLoader;
import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class Config {
    public enum Feature {
        KNIFE("Butterfly Messer"),
        KNIFE_SPIN("Messer dreht sich"),
        HIT("Hit-Effekte"),
        TARGET_HUD("Target HUD"),
        AURA("Aura um Gegner"),
        JUMP("Sprung-Kreise"),
        TRAIL("Lauf-Spur"),
        SNOW("Schneesturm");

        public final String label;
        public boolean on = false;
        Feature(String label) { this.label = label; }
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
        for (Feature f : Feature.values()) f.on = Boolean.parseBoolean(p.getProperty(f.name(), "false"));
    }

    public static void save() {
        Properties p = new Properties();
        for (Feature f : Feature.values()) p.setProperty(f.name(), String.valueOf(f.on));
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "My Visuals");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
