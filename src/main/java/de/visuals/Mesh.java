package de.visuals;

import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Vierecke mit Normalen, beleuchtet mit eigenem Licht (Metall-Glanz). */
public class Mesh {
    private static final Vector3f LIGHT = new Vector3f(0.35f, 0.75f, 0.55f).normalize();

    private record Face(float[] v, float[] n, int[] c, float shine) {}

    private final List<Face> faces = new ArrayList<>();

    /** 4 Ecken (x,y,z), 4 Normalen, 4 Farben. shine &lt; 0: leuchtet selbst. */
    public void face(float[] v, float[] n, int[] c, float shine) {
        faces.add(new Face(v, n, c, shine));
    }

    public void quad(float[] v, int color, float nx, float ny, float nz, float shine) {
        face(v, new float[]{nx, ny, nz, nx, ny, nz, nx, ny, nz, nx, ny, nz},
                new int[]{color, color, color, color}, shine);
    }

    public void glow(float[] v, int color) {
        quad(v, color, 0f, 0f, 1f, -1f);
    }

    public void submit(MatrixStack m, OrderedRenderCommandQueue queue) {
        queue.submitCustom(m, RenderLayers.debugQuads(), (entry, vc) -> {
            Matrix4f p = entry.getPositionMatrix();
            Vector3f view = new Vector3f();
            Vector3f normal = new Vector3f();
            Vector3f half = new Vector3f();
            for (Face f : faces) {
                for (int i = 0; i < 4; i++) {
                    float x = f.v[i * 3], y = f.v[i * 3 + 1], z = f.v[i * 3 + 2];
                    int color = f.c[i];
                    if (f.shine >= 0) {
                        p.transformPosition(x, y, z, view);
                        view.negate(view).normalize();
                        p.transformDirection(f.n[i * 3], f.n[i * 3 + 1], f.n[i * 3 + 2], normal).normalize();
                        if (normal.dot(view) < 0) normal.negate(normal);
                        float diffuse = Math.max(0f, normal.dot(LIGHT));
                        half.set(LIGHT).add(view).normalize();
                        float spec = (float) Math.pow(Math.max(0f, normal.dot(half)), 24) * f.shine * 0.55f;
                        color = lit(color, 0.45f + 0.65f * diffuse, spec);
                    }
                    vc.vertex(p, x, y, z).color(color);
                }
            }
        });
    }

    private static int lit(int c, float f, float spec) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f + 255 * spec));
        int g = Math.min(255, (int) (((c >> 8) & 255) * f + 255 * spec));
        int b = Math.min(255, (int) ((c & 255) * f + 255 * spec));
        return c & 0xFF000000 | r << 16 | g << 8 | b;
    }

    public static int mix(int a, int b, float f) {
        f = Math.max(0f, Math.min(1f, f));
        int r = (int) (((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = (int) (((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = (int) ((a & 255) * (1 - f) + (b & 255) * f);
        return r << 16 | g << 8 | bl;
    }
}
