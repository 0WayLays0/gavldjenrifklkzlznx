package com.waylays.arcanes.client.render.nexus;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Whoever plays in the film: a player's body in their own skin (its two layers), with elbows, knees and fingers the game's own has not, so that a hand can close. Posed by numbers (see {@link Film#body});
 * worked out from the skin's own layout, 64 by 64.
 */
final class Puppet {
    private static final float PX = .9375f / 16;
    /** What else is done to them: pulled out of shape (the doubles), by how much and from which seed. */
    private final Stage s;
    private final float[] p;
    private final boolean slim;
    private final Matrix4f root = new Matrix4f();
    private VertexConsumer c;
    /** Every colour is multiplied by this; {@code even}: not lit, as it is. */
    private int tint;
    private boolean even;
    private float wild, seed;

    Puppet(Stage s, float[] pose, boolean slim) {
        this.s = s;
        this.p = pose;
        this.slim = slim;
        root.translate(p[Film.X], p[Film.Y] - p[Film.DROP_HIP], p[Film.Z]).rotateY(Mth.PI - p[Film.YAW]).rotateZ(p[Film.TILT]).scale(PX);
    }

    /** Pulled about, as if what they are made of were being torn. */
    Puppet torn(float wild, float seed) {
        this.wild = wild;
        this.seed = seed;
        return this;
    }

    private Matrix4f chest() {
        Matrix4f m = new Matrix4f(root).translate(0, 12, 0).rotateX(p[Film.LEAN]).rotateY(p[Film.TWIST]);
        return stretch(m, 1);
    }

    private Matrix4f stretch(Matrix4f m, int part) {
        if (wild > .01f) {
            float a = 1 + wild * .9f * Math.max(-.5f, Film.drift(s.t * 7 + part, seed + part * 5));
            m.translate(wild * 3 * Film.drift(s.t * 9, seed + part), 0, wild * 2 * Film.drift(s.t * 8, seed + part + 40)).scale(1 / Mth.sqrt(a), a, 1 / Mth.sqrt(a));
        }
        return m;
    }

    private Matrix4f head() {
        return stretch(chest().translate(0, 12, 0).rotateY(p[Film.LOOK]).rotateX(p[Film.NOD]).rotateZ(p[Film.CANT]), 2);
    }

    /** The upper arm: {@code side} -1 for the right, 1 for the left. */
    private Matrix4f arm(int side) {
        float raise = p[side < 0 ? Film.R_ARM : Film.L_ARM], out = p[side < 0 ? Film.R_OUT : Film.L_OUT];
        return stretch(chest().translate(side * (slim ? 5.5f : 6), 10, 0).rotateZ(side * out).rotateX(-raise), 3 + side);
    }

    private Matrix4f fore(int side) {
        float bend = p[side < 0 ? Film.R_ELBOW : Film.L_ELBOW];
        return arm(side).translate(0, -4, 0).rotateX(-bend).rotateY(side < 0 ? p[Film.R_TURN] : 0);
    }

    private Matrix4f thigh(int side) {
        return stretch(new Matrix4f(root).translate(side * 1.95f, 12, 0).rotateZ(side * p[side < 0 ? Film.R_WIDE : Film.L_WIDE]).rotateX(-p[side < 0 ? Film.R_LEG : Film.L_LEG]), 6 + side);
    }

    private Matrix4f shin(int side) {
        return thigh(side).translate(0, -6, 0).rotateX(p[side < 0 ? Film.R_KNEE : Film.L_KNEE]);
    }

    private static Vector3f of(Matrix4f m, float x, float y, float z) {
        return m.transformPosition(new Vector3f(x, y, z));
    }

    /** Their chest, before them a little. */
    Vector3f heart() {
        return of(chest(), 0, 8.5f, 2.2f);
    }

    Vector3f middle() {
        return of(chest(), 0, 6, 0);
    }

    Vector3f face() {
        return of(head(), 0, 4, 4);
    }

    /** The end of the fingers of one hand. */
    Vector3f fingers(int side) {
        return of(fore(side), side * .2f, -8.6f, 0);
    }

    Vector3f wrist(int side) {
        return of(fore(side), 0, -4.8f, 0);
    }

    Vector3f ankle(int side) {
        return of(shin(side), 0, -4.5f, 0);
    }

    /** A place round their body, {@code up} (0 at the feet, 1 at the neck), {@code a} round it, {@code r} pixels out. */
    Vector3f round(float up, float a, float r) {
        float h = up * 24;
        return h > 12 ? of(chest(), Mth.sin(a) * (r + 1.6f), h - 12, Mth.cos(a) * r) : of(root, Mth.sin(a) * r, h, Mth.cos(a) * r);
    }

    // ---------------------------------------------------------------- drawing

    /** Drawn whole with {@code c}; the picture is laid out as a skin. */
    void draw(VertexConsumer c, int tint, boolean even) {
        this.c = c;
        this.tint = tint;
        this.even = even;
        int w = slim ? 3 : 4;
        Matrix4f m = chest();
        part(m, -4, 0, -2, 8, 12, 4, 16, 16, 12, 0, 0, true, true);
        part(m, -4, 0, -2, 8, 12, 4, 16, 32, 12, 0, .28f, true, true);
        m = head();
        part(m, -4, 0, -4, 8, 8, 8, 0, 0, 8, 0, 0, true, true);
        part(m, -4, 0, -4, 8, 8, 8, 32, 0, 8, 0, .5f, true, true);
        for (int side = -1; side <= 1; side += 2) {
            float x = slim ? -1.5f : -2;
            int u = side < 0 ? 40 : 32, v = side < 0 ? 16 : 48, u2 = side < 0 ? 40 : 48, v2 = side < 0 ? 32 : 48;
            m = arm(side);
            part(m, x, -4, -2, w, 6, 4, u, v, 12, 0, 0, true, false);
            part(m, x, -4, -2, w, 6, 4, u2, v2, 12, 0, .26f, true, false);
            m = fore(side);
            part(m, x, -6, -2, w, 6, 4, u, v, 12, 6, -.02f, true, true);
            part(m, x, -6, -2, w, 6, 4, u2, v2, 12, 6, .24f, false, true);
            hand(m, side, w, u, v, p[side < 0 ? Film.R_CURL : Film.L_CURL]);
            u = side < 0 ? 0 : 16;
            u2 = 0;
            v2 = side < 0 ? 32 : 48;
            m = thigh(side);
            part(m, -2, -6, -2, 4, 6, 4, u, v, 12, 0, side * .004f, true, true);
            part(m, -2, -6, -2, 4, 6, 4, u2, v2, 12, 0, .25f, true, true);
            m = shin(side);
            part(m, -2, -6, -2, 4, 6, 4, u, v, 12, 6, -.02f, true, true);
            part(m, -2, -6, -2, 4, 6, 4, u2, v2, 12, 6, .23f, true, true);
        }
    }

    /** Four fingers and a thumb, of two bones each, the colour of the end of the arm; {@code curl} 0 open, 1 a fist. */
    private void hand(Matrix4f fore, int side, int w, int u, int v, float curl) {
        for (int i = 0; i < 4; i++) {
            float fw = w / 4f * .90f, x = -w / 2f + (i + .5f) * w / 4f, bend = curl * (1.45f + .12f * i) + .05f * i * (1 - curl), l = i == 0 || i == 3 ? 1.35f : 1.6f;
            Matrix4f m = new Matrix4f(fore).translate(x, -5.95f, -.35f).rotateZ((i - 1.5f) * .06f * (1 - curl)).rotateX(bend);
            bone(m, fw, l, 1.5f, u + 4 + i % w, v + 14);
            bone(m.translate(0, -l, 0).rotateX(bend * 1.1f), fw * .96f, l * .85f, 1.4f, u + 4 + i % w, v + 15);
        }
        Matrix4f m = new Matrix4f(fore).translate(-side * (w / 2f - .1f), -4.6f, -.6f).rotateZ(-side * (.75f - .5f * curl)).rotateX(curl * .9f);
        bone(m, 1.05f, 1.5f, 1.3f, u + 4, v + 14);
        bone(m.translate(0, -1.5f, 0).rotateZ(side * .35f * curl).rotateX(curl * .8f), 1.0f, 1.2f, 1.2f, u + 4, v + 15);
    }

    private void bone(Matrix4f m, float w, float l, float d, int u, int v) {
        float x0 = -w / 2, x1 = w / 2, z0 = -d / 2, z1 = d / 2, a = u / 64f + .002f, b = (u + 1) / 64f - .002f, e = v / 64f + .002f, f = (v + 1) / 64f - .002f;
        face(m, x0, -l, z1, x1, -l, z1, x1, 0, z1, x0, 0, z1, a, f, b, e, 0, 0, 1, 1);
        face(m, x1, -l, z0, x0, -l, z0, x0, 0, z0, x1, 0, z0, a, f, b, e, 0, 0, -1, .92f);
        face(m, x1, -l, z1, x1, -l, z0, x1, 0, z0, x1, 0, z1, a, f, b, e, 1, 0, 0, .86f);
        face(m, x0, -l, z0, x0, -l, z1, x0, 0, z1, x0, 0, z0, a, f, b, e, -1, 0, 0, .86f);
        face(m, x0, -l, z0, x1, -l, z0, x1, -l, z1, x0, -l, z1, a, f, b, e, 0, -1, 0, .8f);
    }

    /**
     * A box of the skin: its corner, its size, where its picture begins, how high it is there, how far down in it this piece starts, how much wider than itself it is; whether it has a top and a bottom.
     */
    private void part(Matrix4f m, float x, float y, float z, int w, int h, int d, int u, int v, int whole, int down, float e, boolean top, boolean bottom) {
        float x0 = x - e, x1 = x + w + e, y0 = y - e, y1 = y + h + e, z0 = z - e, z1 = z + d + e, v0 = (v + d + down) / 64f, v1 = (v + d + down + h) / 64f;
        face(m, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, (u + d) / 64f, v1, (u + d + w) / 64f, v0, 0, 0, 1, 1);
        face(m, x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, (u + 2 * d + w) / 64f, v1, (u + 2 * d + 2 * w) / 64f, v0, 0, 0, -1, 1);
        face(m, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, u / 64f, v1, (u + d) / 64f, v0, -1, 0, 0, 1);
        face(m, x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, (u + d + w) / 64f, v1, (u + 2 * d + w) / 64f, v0, 1, 0, 0, 1);
        if (top) {
            float a = down == 0 ? (u + d) / 64f : (u + d) / 64f, b = (u + d + w) / 64f, f = down == 0 ? v / 64f : v0, g = down == 0 ? (v + d) / 64f : v0 + 1 / 64f;
            face(m, x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, a, g, b, f, 0, 1, 0, 1);
        }
        if (bottom) {
            boolean end = down + h == whole;
            float a = end ? (u + d + w) / 64f : (u + d) / 64f, b = end ? (u + d + 2 * w) / 64f : (u + d + w) / 64f, f = end ? v / 64f : v1 - 1 / 64f, g = end ? (v + d) / 64f : v1;
            face(m, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, a, f, b, g, 0, -1, 0, 1);
        }
    }

    private void face(Matrix4f m, float ax, float ay, float az, float bx, float by, float bz, float dx, float dy, float dz, float ex, float ey, float ez, float u0, float v1, float u1, float v0, float nx, float ny,
                      float nz, float dim) {
        Vector3f a = of(m, ax, ay, az), b = of(m, bx, by, bz), d = of(m, dx, dy, dz), e = of(m, ex, ey, ez), n = m.transformDirection(new Vector3f(nx, ny, nz)).normalize();
        int col = tint;
        if (dim < 1) {
            col = tint & 0xFF000000 | (int) ((tint >> 16 & 255) * dim) << 16 | (int) ((tint >> 8 & 255) * dim) << 8 | (int) ((tint & 255) * dim);
        }
        if (even) {
            s.corner(c, a, u0, v1, col);
            s.corner(c, b, u1, v1, col);
            s.corner(c, d, u1, v0, col);
            s.corner(c, e, u0, v0, col);
        } else {
            s.quad(c, a, b, d, e, u0, v1, u1, v1, u1, v0, u0, v0, col, n.x, n.y, n.z);
        }
    }

    /** Their mouth, drawn on their face: a smile (1), a line (0). */
    void mouth(VertexConsumer c, float smiles, float k) {
        this.c = c;
        this.even = false;
        Matrix4f m = head();
        this.tint = Stage.seen(0x3A1A20, k);
        float z = 4.03f, y = 1.55f, o = .02f;
        for (int i = -2; i < 2; i++) {
            float lift = (i == -2 || i == 1 ? 1f : 0) * smiles;
            face(m, i, y + lift * .62f, z, i + 1 + o, y + lift * .62f, z, i + 1 + o, y + .55f + lift * .62f, z, i, y + .55f + lift * .62f, z, 0, 1, 1, 0, 0, 0, 1, 1);
        }
    }
}
