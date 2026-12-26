package com.waylays.arcanes.client.render.nexus;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.RenderHelper;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Whoever plays in the film: a player's body as the game has it (six boxes and what is worn over them, from the skin's own layout, 64 by 64), posed by numbers (see {@link Film#body}). It can be drawn
 * only up to some height of itself, or only from there, pixel by pixel: that is how one skin takes the place of another, and how the black climbs.
 */
final class Puppet {
    static final float PX = .9375f / 16;
    /** How it is coloured: lit by the scene; as it is; or handed to the Void's own black (umbra_dark), the colour then being how it looks. */
    static final int LIT = 0, BARE = 1, DARK = 2;
    private final Stage s;
    private final float[] p;
    private final boolean slim;
    private final Matrix4f root = new Matrix4f();
    private VertexConsumer c;
    private int tint, mode;
    /** Where it is cut, in pixels of a body from the feet; which side of that is drawn (1 under, -1 over, 0 all of it, 2 only the very edge). */
    private float line;
    private int side;
    private float glitch;
    /** How far its edge wanders, in pixels. */
    private float ragged = 1.5f;
    private final Vector3f a = new Vector3f(), u = new Vector3f(), w = new Vector3f(), n = new Vector3f(), k0 = new Vector3f(), k1 = new Vector3f(), k2 = new Vector3f(), k3 = new Vector3f();

    Puppet(Stage s, float[] pose, boolean slim) {
        this.s = s;
        this.p = pose;
        this.slim = slim;
        float size = p[Film.SIZE] * PX;
        root.translate(p[Film.X], p[Film.Y] - p[Film.DROP_HIP], p[Film.Z]).rotateY(Mth.PI - p[Film.YAW]).rotateZ(p[Film.TILT]).scale(size * p[Film.WIDE], size, size);
    }

    /** Its rows of pixels slip sideways, each its own way: how much, in pixels. */
    Puppet flawed(float glitch) {
        this.glitch = glitch;
        return this;
    }

    /** Where it is cut, it is cut straight. */
    Puppet straight() {
        this.ragged = 0;
        return this;
    }

    private Matrix4f chest() {
        return new Matrix4f(root).translate(0, 12, 0).rotateX(p[Film.LEAN]).rotateY(p[Film.TWIST]);
    }

    private Matrix4f head() {
        return chest().translate(0, 12, 0).rotateY(p[Film.LOOK]).rotateX(p[Film.NOD]).rotateZ(p[Film.CANT]);
    }

    /** An arm: {@code side} -1 for the right, 1 for the left. */
    private Matrix4f arm(int side) {
        float raise = p[side < 0 ? Film.R_ARM : Film.L_ARM], out = p[side < 0 ? Film.R_OUT : Film.L_OUT];
        return chest().translate(side * (slim ? 5.5f : 6), 10, 0).rotateZ(side * out).rotateX(-raise);
    }

    private Matrix4f leg(int side) {
        return new Matrix4f(root).translate(side * 1.95f, 12, 0).rotateZ(side * p[side < 0 ? Film.R_WIDE : Film.L_WIDE]).rotateX(-p[side < 0 ? Film.R_LEG : Film.L_LEG]);
    }

    private static Vector3f of(Matrix4f m, float x, float y, float z) {
        return m.transformPosition(new Vector3f(x, y, z));
    }

    /** Their chest, before them a little. */
    Vector3f heart() {
        return of(chest(), 0, 8, 2.4f);
    }

    Vector3f middle() {
        return of(chest(), 0, 6, 0);
    }

    /** The end of an arm. */
    Vector3f hand(int side) {
        return of(arm(side), 0, -10, 0);
    }

    Vector3f wrist(int side) {
        return of(arm(side), 0, -7.5f, 0);
    }

    Vector3f elbow(int side) {
        return of(arm(side), 0, -3, 0);
    }

    Vector3f ankle(int side) {
        return of(leg(side), 0, -10, 0);
    }

    /** A place round their body, {@code up} pixels from the feet, {@code a} round it, {@code r} pixels out. */
    Vector3f round(float up, float a, float r) {
        return up > 24 ? of(head(), Mth.sin(a) * r, up - 24, Mth.cos(a) * r) : up > 12 ? of(chest(), Mth.sin(a) * (r + 1.5f), up - 12, Mth.cos(a) * r) : of(root, Mth.sin(a) * r, up, Mth.cos(a) * r);
    }

    // ---------------------------------------------------------------- drawing

    /** All of it. */
    void draw(VertexConsumer c, int tint, int mode) {
        draw(c, tint, mode, 0, 0);
    }

    /** Only one side of {@code line} (see there): {@code side} 1 what is under it, -1 what is over it, 2 its edge. */
    void draw(VertexConsumer c, int tint, int mode, float line, int side) {
        if (side == 1 && line > 35 || side == -1 && line < -2.5f) {
            side = 0;
        } else if (side == 1 && line < -2.5f || side == -1 && line > 35 || side == 2 && (line < -2.5f || line > 35)) {
            return;
        }
        this.c = c;
        this.tint = tint;
        this.mode = mode;
        this.line = line;
        this.side = side;
        int w = slim ? 3 : 4;
        Matrix4f m = chest();
        part(m, -4, 0, -2, 8, 12, 4, 16, 16, 0, 12);
        part(m, -4, 0, -2, 8, 12, 4, 16, 32, .28f, 12);
        m = head();
        part(m, -4, 0, -4, 8, 8, 8, 0, 0, 0, 24);
        part(m, -4, 0, -4, 8, 8, 8, 32, 0, .5f, 24);
        for (int e = -1; e <= 1; e += 2) {
            m = arm(e);
            float x = slim ? -1.5f : -2;
            part(m, x, -10, -2, w, 12, 4, e < 0 ? 40 : 32, e < 0 ? 16 : 48, .01f, 12);
            part(m, x, -10, -2, w, 12, 4, e < 0 ? 40 : 48, e < 0 ? 32 : 48, .26f, 12);
            m = leg(e);
            part(m, -2, -12, -2, 4, 12, 4, e < 0 ? 0 : 16, e < 0 ? 16 : 48, e < 0 ? -.01f : -.02f, 0);
            part(m, -2, -12, -2, 4, 12, 4, 0, e < 0 ? 32 : 48, .24f, 0);
        }
    }

    /** Only their arms: what they see of themselves. */
    void arms(VertexConsumer c, int tint) {
        this.c = c;
        this.tint = tint;
        this.mode = LIT;
        this.side = 0;
        for (int e = -1; e <= 1; e += 2) {
            Matrix4f m = arm(e);
            float x = slim ? -1.5f : -2;
            part(m, x, -10, -2, slim ? 3 : 4, 12, 4, e < 0 ? 40 : 32, e < 0 ? 16 : 48, .01f, 12);
            part(m, x, -10, -2, slim ? 3 : 4, 12, 4, e < 0 ? 40 : 48, e < 0 ? 32 : 48, .26f, 12);
        }
    }

    /** A band of dark round a wrist (0 right, 1 left), an ankle (2, 3), the chest (4), a forearm (5): what a chain ends in. */
    void cuff(VertexConsumer c, int which, int tint, float grown) {
        this.c = c;
        this.tint = tint;
        this.mode = LIT;
        this.line = 0;
        this.side = 0;
        float g = glitch, e = .42f + .5f * (1 - grown), x = slim ? -1.5f : -2;
        glitch = 0;
        int w = slim ? 3 : 4;
        if (which == 4) {
            part(chest(), -4, 5.5f, -2, 8, 3, 4, 0, 0, e + .1f, 12);
        } else if (which == 2 || which == 3) {
            part(leg(which == 2 ? -1 : 1), -2, -11, -2, 4, 2, 4, 0, 0, e, 0);
        } else {
            part(arm(which == 1 ? 1 : -1), x, which == 5 ? -4 : -8.5f, -2, w, 2, 4, 0, 0, e, 12);
        }
        glitch = g;
    }

    /** A box of the skin: its corner, its size, where its picture begins, how much wider than itself it is, how high its foot is on a body at rest. */
    private void part(Matrix4f m, float x, float y, float z, int w, int h, int d, int tu, int tv, float e, int base) {
        float x0 = x - e, x1 = x + w + e, y0 = y - e, y1 = y + h + e, z0 = z - e, z1 = z + d + e;
        int v = tv + d;
        // Front, back, their right, their left: each from its lower left corner
        face(m, x0, y0, z1, x1 - x0, 0, 0, 0, y1 - y0, 0, tu + d, v, w, h, 0, 0, 1, base, base + h, 1);
        face(m, x1, y0, z0, x0 - x1, 0, 0, 0, y1 - y0, 0, tu + 2 * d + w, v, w, h, 0, 0, -1, base, base + h, 2);
        face(m, x0, y0, z0, 0, 0, z1 - z0, 0, y1 - y0, 0, tu, v, d, h, -1, 0, 0, base, base + h, 3);
        face(m, x1, y0, z1, 0, 0, z0 - z1, 0, y1 - y0, 0, tu + d + w, v, d, h, 1, 0, 0, base, base + h, 4);
        // Top, bottom
        face(m, x0, y1, z1, x1 - x0, 0, 0, 0, 0, z0 - z1, tu + d, tv, w, d, 0, 1, 0, base + h, base + h, 5);
        face(m, x0, y0, z1, x1 - x0, 0, 0, 0, 0, z0 - z1, tu + d + w, tv, w, d, 0, -1, 0, base, base, 6);
    }

    /** A face of {@code nw} by {@code nh} pixels: its lower left corner, the way to its right, the way up, where its picture is, which way it looks, how high its foot and its top are on the body. */
    private void face(Matrix4f m, float ax, float ay, float az, float ux, float uy, float uz, float wx, float wy, float wz, int tu, int tv, int nw, int nh, float nx, float ny, float nz, float low, float top, int id) {
        m.transformPosition(a.set(ax, ay, az));
        m.transformDirection(u.set(ux, uy, uz));
        m.transformDirection(w.set(wx, wy, wz));
        m.transformDirection(n.set(nx, ny, nz)).normalize();
        if (side == 0 && glitch <= 0) {
            piece(tu, tv, nw, nh, 0, 0, nw, nh, 0);
            return;
        }
        if (low == top) {
            boolean under = low < line;
            if (side == 0 || side == 1 && under || side == -1 && !under) {
                piece(tu, tv, nw, nh, 0, 0, nw, nh, 0);
            }
            return;
        }
        // Whole where it is all on one side of the line, pixel by pixel about it
        int whole = -1;
        for (int j = 0; j < nh; j++) {
            float h = low + j + .5f;
            boolean all = side == 0 || side == 1 && h < line - 2 || side == -1 && h > line + 2;
            if (all && glitch <= 0) {
                if (whole < 0) {
                    whole = j;
                }
                continue;
            }
            if (whole >= 0) {
                piece(tu, tv, nw, nh, 0, whole, nw, j, 0);
                whole = -1;
            }
            if (all) {
                float seed = Mth.floor(s.t * 14) * 3.7f + (int) h, slips = Film.hash(seed) > .62f ? (Film.hash(seed + 1) - .5f) * 2 * glitch : 0;
                piece(tu, tv, nw, nh, 0, j, nw, j + 1, slips);
                continue;
            }
            if (Math.abs(h - line) > 2.01f) {
                continue;
            }
            for (int i = 0; i < nw; i++) {
                float o = h - line + ragged * Film.drift(s.t * 1.3f, i * 1.9f + id * 5.3f);
                if (side == 2 ? Math.abs(o) < .55f : (o < 0) == (side == 1)) {
                    piece(tu, tv, nw, nh, i, j, i + 1, j + 1, 0);
                }
            }
        }
        if (whole >= 0) {
            piece(tu, tv, nw, nh, 0, whole, nw, nh, 0);
        }
    }

    /** The pixels of a face from (i0, j0) to (i1, j1), counted from its lower left corner, {@code slips} pixels to the side. */
    private void piece(int tu, int tv, int nw, int nh, int i0, int j0, int i1, int j1, float slips) {
        float x0 = (i0 + slips) / nw, x1 = (i1 + slips) / nw, y0 = j0 / (float) nh, y1 = j1 / (float) nh;
        float u0 = (tu + i0) / 64f, u1 = (tu + i1) / 64f, v0 = (tv + nh - j0) / 64f, v1 = (tv + nh - j1) / 64f;
        if (mode == DARK) {
            dark(at(k0, x0, y0), u0, v0);
            dark(at(k1, x1, y0), u1, v0);
            dark(at(k2, x1, y1), u1, v1);
            dark(at(k3, x0, y1), u0, v1);
        } else if (mode == BARE) {
            s.corner(c, at(k0, x0, y0), u0, v0, tint);
            s.corner(c, at(k1, x1, y0), u1, v0, tint);
            s.corner(c, at(k2, x1, y1), u1, v1, tint);
            s.corner(c, at(k3, x0, y1), u0, v1, tint);
        } else {
            s.quad(c, at(k0, x0, y0), at(k1, x1, y0), at(k2, x1, y1), at(k3, x0, y1), u0, v0, u1, v0, u1, v1, u0, v1, tint, n.x, n.y, n.z);
        }
    }

    private Vector3f at(Vector3f to, float x, float y) {
        return to.set(a.x + u.x * x + w.x * y, a.y + u.y * x + w.y * y, a.z + u.z * x + w.z * y);
    }

    private void dark(Vector3f at, float u, float v) {
        RenderHelper.vertex(c, s.p, at.x, at.y, at.z, u, v, tint, Stage.FULL, n.x, n.y, n.z);
    }
}
