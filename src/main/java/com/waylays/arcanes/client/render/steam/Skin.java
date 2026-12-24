package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/**
 * The materials of what is built in blocks (the arcane prosthesis, the harness's arms): 16 x 16 pixels each on one small
 * sheet (tools/steam_assets.py, {@code blocks}). A block's face shows them pixel for pixel, whatever its size: their edge
 * (two pixels wide; one on a small face) goes round it, and what is in their middle stays in its middle.
 */
enum Skin {
    /** Violet enamel framed in gold; plain gold; gold worked all over; steel; dark iron; copper; a violet stone; a wheel's face; wine leather; bronze. */
    ENAMEL(0, 0), GOLD(16, 0), CHASED(32, 0), STEEL(48, 0), IRON(0, 16), COPPER(16, 16), GEM(32, 16), DIAL(48, 16), LEATHER(0, 32), BRONZE(16, 32),
    /** Violet enamel alone; a pink stone. */
    SHELL(0, 48), ROSE_GEM(48, 48),
    /** The shell of a link of the harness's arms and its neck: small pictures, each whole on every face. */
    LINK(32, 32, 6, 4), NECK(40, 32, 6, 4),
    /** The energy that runs through the prosthesis, white: it takes the colour it is drawn in. */
    ENERGY(48, 32, 4, 4);

    static final ResourceLocation SHEET = Metal.tex("blocks");
    private static final float SIDE = 64;
    private static final int FULL = 0xF000F0;
    private final int u, v, w, h;
    private final boolean whole;

    Skin(int u, int v) {
        this(u, v, 16, 16, false);
    }

    Skin(int u, int v, int w, int h) {
        this(u, v, w, h, true);
    }

    Skin(int u, int v, int w, int h, boolean whole) {
        this.u = u;
        this.v = v;
        this.w = w;
        this.h = h;
        this.whole = whole;
    }

    /** How it is lit when what it is on glows: 0 not at all, 1 a little (enamel), 2 from within (a stone). */
    int glow() {
        return switch (this) {
            case GEM, ROSE_GEM, ENERGY -> 2;
            case ENAMEL, SHELL, LINK -> 1;
            default -> 0;
        };
    }

    /** A block from (x0, y0, z0) to (x1, y1, z1), {@code px} pixels to a unit. */
    void block(VertexConsumer c, PoseStack.Pose p, float px, float x0, float y0, float z0, float x1, float y1, float z1) {
        float w = x1 - x0, h = y1 - y0, d = z1 - z0;
        face(c, p, px, x0, y0, z0, w, 0, 0, 0, h, 0, 0, 0, -1);
        face(c, p, px, x0, y0, z1, w, 0, 0, 0, h, 0, 0, 0, 1);
        face(c, p, px, x0, y0, z0, 0, 0, d, 0, h, 0, -1, 0, 0);
        face(c, p, px, x1, y0, z0, 0, 0, d, 0, h, 0, 1, 0, 0);
        face(c, p, px, x0, y0, z0, w, 0, 0, 0, 0, d, 0, -1, 0);
        face(c, p, px, x0, y1, z0, w, 0, 0, 0, 0, d, 0, 1, 0);
    }

    /** One face: its corner, the way across it, the way down it, the way it looks. */
    private void face(VertexConsumer c, PoseStack.Pose p, float px, float x, float y, float z, float ax, float ay, float az, float dx, float dy, float dz, float nx, float ny, float nz) {
        Vector3f o = new Vector3f(x, y, z), a = new Vector3f(ax, ay, az), d = new Vector3f(dx, dy, dz), n = new Vector3f(nx, ny, nz);
        if (whole) {
            part(c, p, o, a, d, n, 0, 1, 0, 1, 0, w, 0, h);
            return;
        }
        float[] across = cuts(a.length() * px), down = cuts(d.length() * px);
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 3; j++) {
                if (across[i + 1] > across[i] && down[j + 1] > down[j]) {
                    part(c, p, o, a, d, n, across[i], across[i + 1], down[j], down[j + 1], across[4 + 2 * i], across[5 + 2 * i], down[4 + 2 * j], down[5 + 2 * j]);
                }
            }
        }
    }

    /**
     * How a side {@code n} pixels long is cut: at which parts of it (0 to 1, four), then from where to where on the picture
     * each of the three pieces is taken.
     */
    private static float[] cuts(float n) {
        n = Math.max(1, Math.round(n));
        float e = n >= 9 ? 2 : n >= 3 ? 1 : n / 2, mid = Math.min(12, n - 2 * e);
        return new float[] {0, e / n, 1 - e / n, 1, 0, e, 8 - mid / 2, 8 + mid / 2, 16 - e, 16};
    }

    private void part(VertexConsumer c, PoseStack.Pose p, Vector3f o, Vector3f a, Vector3f d, Vector3f n, float a0, float a1, float d0, float d1, float s0, float s1, float t0, float t1) {
        // A hair within the picture's own pixels, or its neighbour's would show along the seams
        float i = .02f, u0 = (u + s0 + i) / SIDE, u1 = (u + s1 - i) / SIDE, v0 = (v + t0 + i) / SIDE, v1 = (v + t1 - i) / SIDE;
        BossMesh.quad(c, p, at(o, a, d, a0, d0), at(o, a, d, a0, d1), at(o, a, d, a1, d1), at(o, a, d, a1, d0), u0, v0, u0, v1, u1, v1, u1, v0, 0xFFFFFFFF, 0xFFFFFFFF, FULL, n);
    }

    private static Vector3f at(Vector3f o, Vector3f a, Vector3f d, float s, float t) {
        return new Vector3f(o.x + a.x * s + d.x * t, o.y + a.y * s + d.y * t, o.z + a.z * s + d.z * t);
    }
}
