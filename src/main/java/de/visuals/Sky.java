package de.visuals;

import de.visuals.Config.Feature;
import net.minecraft.client.MinecraftClient;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

import java.util.ArrayList;
import java.util.List;

/** Himmel-Effekte aus Partikeln: auch in der Ich-Ansicht zu sehen. */
public class Sky {
    // x, y, z, Flugrichtung x, y, z, Alter
    private static final List<double[]> shots = new ArrayList<>();
    private static int age;

    public static void tick(MinecraftClient client) {
        var p = client.player;
        if (!client.world.isSkyVisible(p.getBlockPos())) {
            shots.clear();
            return;
        }
        age++;
        if (Feature.SHOOTING.on) shootingStars(p.getX(), p.getY(), p.getZ());
        else shots.clear();
        if (Feature.SKY_STARS.on) stars(p.getX(), p.getY(), p.getZ());
        if (Feature.AURORA.on) aurora(p.getX(), p.getY(), p.getZ());
    }

    private static void shootingStars(double px, double py, double pz) {
        if (age % 14 == 0) {
            double a = Math.random() * Math.PI * 2;
            double b = a + Math.PI / 2;
            double r = 16 + Math.random() * 12;
            shots.add(new double[]{px + Math.cos(a) * r, py + 18 + Math.random() * 10, pz + Math.sin(a) * r,
                    Math.cos(b) * 1.5, -0.45, Math.sin(b) * 1.5, 0});
        }
        for (int i = shots.size() - 1; i >= 0; i--) {
            double[] s = shots.get(i);
            for (int k = 0; k < 6; k++) {
                double f = k / 6.0;
                spawn(ParticleTypes.END_ROD, s[0] + s[3] * f, s[1] + s[4] * f, s[2] + s[5] * f, 0, 0, 0);
            }
            spawn(new DustParticleEffect(Config.color(), 2.0f), s[0], s[1], s[2], 0, 0, 0);
            s[0] += s[3];
            s[1] += s[4];
            s[2] += s[5];
            if (++s[6] > 14) shots.remove(i);
        }
    }

    private static void stars(double px, double py, double pz) {
        for (int i = 0; i < 3; i++) {
            double a = Math.random() * Math.PI * 2;
            double up = 0.35 + Math.random() * 1.0;
            double r = 22 + Math.random() * 10;
            spawn(ParticleTypes.END_ROD, px + Math.cos(a) * Math.cos(up) * r, py + Math.sin(up) * r,
                    pz + Math.sin(a) * Math.cos(up) * r, 0, 0, 0);
        }
    }

    // wogender Vorhang rund um den Spieler
    private static void aurora(double px, double py, double pz) {
        int color = Config.color();
        for (int i = 0; i < 9; i++) {
            double a = Math.random() * Math.PI * 2;
            double r = 26 + Math.sin(a * 3 + age * 0.02) * 4;
            double base = 17 + Math.sin(a * 5 + age * 0.05) * 3;
            double x = px + Math.cos(a) * r;
            double z = pz + Math.sin(a) * r;
            spawn(new DustParticleEffect(Mesh.mix(color, 0x50FFC0, 0.55f), 4.0f), x, py + base, z, 0, 0, 0);
            spawn(new DustParticleEffect(color, 3.4f), x, py + base + 1.3 + Math.random(), z, 0, 0, 0);
            spawn(new DustParticleEffect(Mesh.mix(color, 0x101040, 0.35f), 2.4f),
                    x, py + base + 3.0 + Math.random() * 1.5, z, 0, 0, 0);
        }
    }

    private static void spawn(ParticleEffect type, double x, double y, double z, double vx, double vy, double vz) {
        MinecraftClient.getInstance().particleManager.addParticle(type, x, y, z, vx, vy, vz);
    }
}
