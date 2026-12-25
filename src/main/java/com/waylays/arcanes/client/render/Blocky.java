package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Shapes built as Minecraft builds its own: boxes with flat sides, sixteen pixels to the block whatever their size, never a
 * rounded skin. Limbs (roots, branches, vines, ribs) are boxes end to end, narrowing by whole pixels; spikes are boxes stacked
 * ever thinner, like pointed dripstone; bones have a shaft and square knobs. Their textures are 16 x 16 and repeat: u goes
 * round a limb, v along it. Drawing only: nothing of the world is read here.
 */
public final class Blocky {
    public static final float PX = 1 / 16f;
    public static final int WHITE = 0xFFFFFFFF;
    private static final Vector3f X = new Vector3f(1, 0, 0), Y = new Vector3f(0, 1, 0), Z = new Vector3f(0, 0, 1);

    private Blocky() {}

    /** Steady noise, 0 to 1. */
    public static float hash(int seed) {
        int h = seed * 0x9E3779B1;
        h ^= h >>> 15;
        h *= 0x85EBCA77;
        h ^= h >>> 13;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }

    /** {@code w} in whole pixels (half pixels when it is thin), never nothing. */
    public static float px(float w) {
        return w < .12f ? Math.max(1, Math.round(w * 32)) / 32f : Math.round(w * 16) / 16f;
    }

    /** {@code rgb} at {@code light} (1: as it is). */
    public static int shade(int argb, float light) {
        int r = Mth.clamp((int) ((argb >> 16 & 255) * light), 0, 255), g = Mth.clamp((int) ((argb >> 8 & 255) * light), 0, 255), b = Mth.clamp((int) ((argb & 255) * light), 0, 255);
        return argb & 0xFF000000 | r << 16 | g << 8 | b;
    }

    /** One flat face round (x, y, z), {@code ha} along {@code a} and {@code hb} along {@code b} from its middle to its sides, turned to a x b (the other way if {@code flip}). */
    private static void face(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, Vector3f a, float ha, Vector3f b, float hb, boolean flip, float u, float v, float du, float dv,
                             int light, int argb) {
        float s = flip ? -1 : 1;
        face(c, p, x, y, z, a, ha, b, hb, flip, (a.y * b.z - a.z * b.y) * s, (a.z * b.x - a.x * b.z) * s, (a.x * b.y - a.y * b.x) * s, u, v, du, dv, light, argb);
    }

    private static void face(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, Vector3f a, float ha, Vector3f b, float hb, boolean flip, float nx, float ny, float nz,
                             float u, float v, float du, float dv, int light, int argb) {
        float ax = a.x * ha, ay = a.y * ha, az = a.z * ha, bx = b.x * hb, by = b.y * hb, bz = b.z * hb, u1 = u + du, v1 = v + dv;
        RenderHelper.vertex(c, p, x - ax - bx, y - ay - by, z - az - bz, u, v1, argb, light, nx, ny, nz);
        if (flip) {
            RenderHelper.vertex(c, p, x - ax + bx, y - ay + by, z - az + bz, u, v, argb, light, nx, ny, nz);
        } else {
            RenderHelper.vertex(c, p, x + ax - bx, y + ay - by, z + az - bz, u1, v1, argb, light, nx, ny, nz);
        }
        RenderHelper.vertex(c, p, x + ax + bx, y + ay + by, z + az + bz, u1, v, argb, light, nx, ny, nz);
        if (flip) {
            RenderHelper.vertex(c, p, x + ax - bx, y + ay - by, z + az - bz, u1, v1, argb, light, nx, ny, nz);
        } else {
            RenderHelper.vertex(c, p, x - ax + bx, y - ay + by, z - az + bz, u, v, argb, light, nx, ny, nz);
        }
    }

    /**
     * A box round (cx, cy, cz), its axes the unit vectors {@code x}, {@code y}, {@code z} (right-handed), {@code hx}, {@code hy}, {@code hz} from its middle to
     * its sides; its texture, whose corner is at (u, v), runs along {@code y}. {@code sides} and {@code caps}: which of its faces.
     */
    public static void box(VertexConsumer c, PoseStack.Pose p, float cx, float cy, float cz, Vector3f x, Vector3f y, Vector3f z, float hx, float hy, float hz,
                           float u, float v, boolean sides, boolean caps, int light, int argb) {
        if (sides) {
            for (int s = -1; s <= 1; s += 2) {
                face(c, p, cx + z.x * hz * s, cy + z.y * hz * s, cz + z.z * hz * s, x, hx, y, hy, s < 0, u + (s < 0 ? hx * 2 : 0), v, hx * 2, hy * 2, light, argb);
                face(c, p, cx + x.x * hx * s, cy + x.y * hx * s, cz + x.z * hx * s, z, hz, y, hy, s > 0, u + hx * 4 + (s < 0 ? hz * 2 : 0), v, hz * 2, hy * 2, light, argb);
            }
        }
        if (caps) {
            for (int s = -1; s <= 1; s += 2) {
                face(c, p, cx + y.x * hy * s, cy + y.y * hy * s, cz + y.z * hy * s, x, hx, z, hz, s > 0, u, v, hx * 2, hz * 2, light, argb);
            }
        }
    }

    /** The two ends of a box along {@code y}, one whole texture on each (a log's rings). */
    public static void ends(VertexConsumer c, PoseStack.Pose p, float cx, float cy, float cz, Vector3f x, Vector3f y, Vector3f z, float hx, float hy, float hz, int light, int argb) {
        for (int s = -1; s <= 1; s += 2) {
            face(c, p, cx + y.x * hy * s, cy + y.y * hy * s, cz + y.z * hy * s, x, hx, z, hz, s > 0, 0, 0, 1, 1, light, argb);
        }
    }

    /** A box standing straight round (cx, cy, cz). */
    public static void box(VertexConsumer c, PoseStack.Pose p, float cx, float cy, float cz, float hx, float hy, float hz, int light, int argb, int seed) {
        box(c, p, cx, cy, cz, X, Y, Z, hx, hy, hz, (int) (hash(seed) * 16) * PX, (int) (hash(seed + 1) * 16) * PX, true, true, light, argb);
    }

    /** A box of mist: lit alike on all its sides, whichever way they turn. */
    public static void puff(VertexConsumer c, PoseStack.Pose p, float cx, float cy, float cz, float hx, float hy, float hz, int light, int argb, int seed) {
        float u = (int) (hash(seed) * 16) * PX, v = (int) (hash(seed + 1) * 16) * PX;
        int side = shade(argb, .97f), under = shade(argb, .92f);
        for (int s = -1; s <= 1; s += 2) {
            face(c, p, cx, cy, cz + hz * s, X, hx, Y, hy, s < 0, 0, 1, 0, u, v, hx * 2, hy * 2, light, side);
            face(c, p, cx + hx * s, cy, cz, Z, hz, Y, hy, s > 0, 0, 1, 0, u, v, hz * 2, hy * 2, light, side);
            face(c, p, cx, cy + hy * s, cz, X, hx, Z, hz, s > 0, 0, 1, 0, u, v, hx * 2, hz * 2, light, s > 0 ? argb : under);
        }
    }

    private static final int[][] ROUND = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};

    /** Cloth hanging from one level rectangle to another: {@code hx1} by {@code hz1} round (x1, y1, z1) above, {@code hx0} by {@code hz0} round (x0, y0, z0) below; its four sides only. */
    public static void taper(VertexConsumer c, PoseStack.Pose p, float x0, float y0, float z0, float hx0, float hz0, float x1, float y1, float z1, float hx1, float hz1, int light, int argb, int seed) {
        float u = (int) (hash(seed) * 16) * PX, high = y1 - y0;
        for (int k = 0; k < 4; k++) {
            int[] a = ROUND[k], b = ROUND[(k + 1) % 4];
            float nx = (a[0] + b[0]) * .45f, nz = (a[1] + b[1]) * .45f, w = 2 * (k % 2 == 0 ? hx0 : hz0);
            RenderHelper.vertex(c, p, x0 + a[0] * hx0, y0, z0 + a[1] * hz0, u, high, argb, light, nx, .43f, nz);
            RenderHelper.vertex(c, p, x0 + b[0] * hx0, y0, z0 + b[1] * hz0, u + w, high, argb, light, nx, .43f, nz);
            RenderHelper.vertex(c, p, x1 + b[0] * hx1, y1, z1 + b[1] * hz1, u + w, 0, argb, light, nx, .43f, nz);
            RenderHelper.vertex(c, p, x1 + a[0] * hx1, y1, z1 + a[1] * hz1, u, 0, argb, light, nx, .43f, nz);
            u += w;
        }
    }

    /** A box with one whole texture on every face (a block of leaves, of amber). */
    public static void cube(VertexConsumer c, PoseStack.Pose p, float cx, float cy, float cz, float hx, float hy, float hz, int light, int argb) {
        for (int s = -1; s <= 1; s += 2) {
            face(c, p, cx, cy, cz + hz * s, X, hx, Y, hy, s < 0, 0, 0, 1, 1, light, argb);
            face(c, p, cx + hx * s, cy, cz, Z, hz, Y, hy, s > 0, 0, 0, 1, 1, light, argb);
            face(c, p, cx, cy + hy * s, cz, X, hx, Z, hz, s > 0, 0, 0, 1, 1, light, argb);
        }
    }

    /** Two unit vectors that make a right-handed frame with {@code y}: x, then z. */
    public static Vector3f[] frame(Vector3f y) {
        Vector3f x = new Vector3f(y).cross(Math.abs(y.y) > .9f ? Z : Y).normalize();
        return new Vector3f[]{x, new Vector3f(x).cross(y).normalize()};
    }

    /** A beam from {@code a} to {@code b}, {@code w} across, its ends {@code more} beyond them. */
    public static void beam(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, float w, float more, int light, int argb, int seed) {
        Vector3f y = new Vector3f(b).sub(a);
        float len = y.length();
        if (len < 1.0E-4f) {
            return;
        }
        y.div(len);
        Vector3f[] f = frame(y);
        float h = w / 2;
        box(c, p, (a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2, f[0], y, f[1], h, len / 2 + more, h, (int) (hash(seed) * 16) * PX, (int) (hash(seed + 1) * 16) * PX, true, true,
                light, argb);
    }

    public static void beam(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, float w, int light, int argb, int seed) {
        beam(c, p, a, b, w, 0, light, argb, seed);
    }

    /**
     * A limb along {@code pts}: boxes end to end, {@code w0} across at the first and {@code w1} at the last, narrowing by whole pixels, each a little into the
     * next so that no bend opens. Its frame is carried along, so that it does not twist.
     */
    public static void limb(VertexConsumer c, PoseStack.Pose p, Vector3f[] pts, float w0, float w1, int light, int argb, int seed) {
        int n = pts.length - 1;
        Vector3f x = null, y = new Vector3f(), z = new Vector3f();
        float u = (int) (hash(seed) * 16) * PX, v = (int) (hash(seed + 1) * 16) * PX;
        for (int i = 0; i < n; i++) {
            Vector3f a = pts[i], b = pts[i + 1];
            y.set(b).sub(a);
            float len = y.length();
            if (len < 1.0E-4f) {
                continue;
            }
            y.div(len);
            if (x == null) {
                x = frame(y)[0];
            } else {
                x.sub(y.x * x.dot(y), y.y * x.dot(y), y.z * x.dot(y));
                if (x.lengthSquared() < 1.0E-6f) {
                    x = frame(y)[0];
                }
                x.normalize();
            }
            z.set(x).cross(y);
            // (every other box a hair thinner: two in line would fight for the same faces)
            float w = px(Mth.lerp((i + .5f) / n, w0, w1)) * (i % 2 == 0 ? 1 : .965f), h = w / 2;
            box(c, p, (a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2, x, y, z, h, len / 2 + w * .28f, h, u, v, true, true, light, argb);
            v += Math.round(len * 16) * PX;
        }
    }

    /**
     * A spike from {@code base} to {@code tip}, {@code w} across at its foot: boxes stacked ever thinner, each set a little aside from the one below, down to
     * a point of a pixel or two; bowed by {@code bend} at its middle.
     */
    public static void spike(VertexConsumer c, PoseStack.Pose p, Vector3f base, Vector3f tip, float w, Vector3f bend, int light, int argb, int seed) {
        float len = base.distance(tip);
        if (len < .02f) {
            return;
        }
        int n = Mth.clamp(Math.round(len / Math.max(w, .06f) * 1.5f), 3, 9);
        Vector3f a = new Vector3f(base), b = new Vector3f(), y = new Vector3f(tip).sub(base).div(len);
        Vector3f[] f = frame(y);
        for (int k = 0; k < n; k++) {
            float t = (k + 1f) / n, tm = (k + .5f) / n;
            b.set(tip).sub(base).mul(t).add(base).add(bend.x * 4 * t * (1 - t), bend.y * 4 * t * (1 - t), bend.z * 4 * t * (1 - t));
            float wide = Math.max(PX * .75f, px(w * (float) Math.pow(1 - k / (float) n, .9)));
            float ox = k == 0 ? 0 : (hash(seed + k * 3) - .5f) * wide * .22f, oz = k == 0 ? 0 : (hash(seed + k * 3 + 1) - .5f) * wide * .22f;
            Vector3f d = new Vector3f(b).sub(a);
            float l = Math.max(1.0E-4f, d.length());
            d.div(l);
            Vector3f x = new Vector3f(f[0]).sub(new Vector3f(d).mul(f[0].dot(d))).normalize(), z = new Vector3f(x).cross(d);
            box(c, p, (a.x + b.x) / 2 + f[0].x * ox + f[1].x * oz, (a.y + b.y) / 2 + f[0].y * ox + f[1].y * oz, (a.z + b.z) / 2 + f[0].z * ox + f[1].z * oz, x, d, z,
                    wide / 2, l / 2 + wide * .1f, wide / 2 * (.86f + .14f * hash(seed + k)), (int) (hash(seed + k) * 16) * PX, k * .25f, true, true, light, shade(argb, .90f + .10f * tm + .06f * (hash(seed + k * 7) - .5f)));
            a.set(b);
        }
    }

    /** A thorn: two boxes, the second a pixel, from {@code base} to {@code tip}. */
    public static void thorn(VertexConsumer c, PoseStack.Pose p, Vector3f base, Vector3f tip, float w, int light, int argb, int seed) {
        Vector3f mid = new Vector3f(base).lerp(tip, .55f);
        beam(c, p, base, mid, px(w), 0, light, argb, seed);
        beam(c, p, mid, tip, Math.max(PX * .5f, px(w * .5f)), .01f, light, shade(argb, 1.35f), seed + 5);
    }

    /** A bone from {@code a} to {@code b}: a shaft {@code w} across, two square knobs at each end, a notch between them. */
    public static void bone(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, float w, int light, int argb, int seed) {
        Vector3f y = new Vector3f(b).sub(a);
        float len = y.length();
        if (len < 1.0E-3f) {
            return;
        }
        y.div(len);
        Vector3f[] f = frame(y);
        float k = w * .72f, h = w / 2, u = (int) (hash(seed) * 16) * PX, v = (int) (hash(seed + 1) * 16) * PX;
        box(c, p, (a.x + b.x) / 2, (a.y + b.y) / 2, (a.z + b.z) / 2, f[0], y, f[1], h, Math.max(.01f, len / 2 - k * .5f), h, u, v, true, true, light, argb);
        for (int end = -1; end <= 1; end += 2) {
            Vector3f at = end < 0 ? a : b;
            for (int side = -1; side <= 1; side += 2) {
                float o = side * k * .82f, up = end * k * (side < 0 ? .20f : -.05f);
                box(c, p, at.x + f[0].x * o + y.x * up, at.y + f[0].y * o + y.y * up, at.z + f[0].z * o + y.z * up, f[0], y, f[1], k * .8f, k * .8f, k * .84f, u + .25f * side, v + .3f, true, true,
                        light, shade(argb, side < 0 ? 1.04f : .97f));
            }
        }
    }

    /**
     * A vertebra round {@code at}: its body across the spine (which runs along {@code along}), its crest up and back in two steps, a wing on either side.
     */
    public static void vertebra(VertexConsumer c, PoseStack.Pose p, Vector3f at, Vector3f along, Vector3f up, float s, int light, int argb, int seed) {
        Vector3f x = new Vector3f(along).cross(up);
        if (x.lengthSquared() < 1.0E-5f) {
            x = frame(along)[0];
        }
        x.normalize();
        Vector3f y = new Vector3f(x).cross(along).normalize(), z = new Vector3f(x).cross(y);
        float u = (int) (hash(seed) * 16) * PX;
        box(c, p, at.x, at.y, at.z, x, y, z, s * .36f, s * .30f, s * .26f, u, 0, true, true, light, argb);
        for (int k = 0; k < 2; k++) {
            float h = s * (.42f + .32f * k), back = -s * (.06f + .18f * k);
            box(c, p, at.x + y.x * h + along.x * back, at.y + y.y * h + along.y * back, at.z + y.z * h + along.z * back, x, y, z, s * (.13f - .04f * k), s * .20f, s * (.18f - .05f * k), u + .2f,
                    .3f * k, true, true, light, shade(argb, 1.05f));
        }
        for (int side = -1; side <= 1; side += 2) {
            float o = side * s * .50f;
            box(c, p, at.x + x.x * o + y.x * s * .10f, at.y + x.y * o + y.y * s * .10f, at.z + x.z * o + y.z * s * .10f, x, y, z, s * .20f, s * .09f, s * .11f, u + .4f, .1f, true, true, light,
                    shade(argb, .93f));
        }
    }

    /**
     * A hand of bones, its wrist on the origin, its fingers up +Y, its palm to +Z, {@code s} from wrist to knuckles; {@code curl} (0 open, 1 a fist) bends the
     * fingers to the palm. Each finger ends in a claw.
     */
    public static void hand(VertexConsumer c, PoseStack.Pose p, float s, float curl, int light, int argb, int seed) {
        float[] spread = {-.42f, -.14f, .14f, .42f}, lengths = {.92f, 1f, .96f, .8f}, seg = {.5f, .36f, .3f};
        for (int side = -1; side <= 1; side += 2) {
            bone(c, p, new Vector3f(side * .20f * s, -.55f * s, 0), new Vector3f(side * .17f * s, .0f, 0), .12f * s, light, argb, seed + side);
        }
        // The wrist: small square bones in two rows
        for (int k = 0; k < 7; k++) {
            float x = (k < 4 ? k - 1.5f : k - 5) * .16f * s, y = k < 4 ? .17f * s : .04f * s;
            box(c, p, x, y, (hash(seed + k) - .5f) * .05f * s, .085f * s, .075f * s, .095f * s, light, shade(argb, .90f + .14f * hash(seed + k * 3)), seed + k);
        }
        for (int f = 0; f < 4; f++) {
            Vector3f knuckle = new Vector3f(spread[f] * s, .95f * s * lengths[f], 0);
            bone(c, p, new Vector3f(spread[f] * .55f * s, .24f * s, 0), knuckle, .10f * s, light, argb, seed + f * 9);
            Vector3f dir = new Vector3f(spread[f] * .25f, 1, 0).normalize();
            finger(c, p, s, knuckle, dir, seg, lengths[f], curl, false, light, argb, seed + f * 13);
        }
        finger(c, p, s, new Vector3f(.27f * s, .12f * s, .05f * s), new Vector3f(.8f, .6f, .2f).normalize(), new float[]{.42f, .34f, .26f}, 1, curl, true, light, argb, seed + 71);
    }

    private static void finger(VertexConsumer c, PoseStack.Pose p, float s, Vector3f at, Vector3f dir, float[] seg, float length, float curl, boolean thumb, int light, int argb, int seed) {
        for (int k = 0; k < 3; k++) {
            if (thumb) {
                dir.rotateAxis(curl * .9f, 0, 0, 1).rotateAxis(curl * .5f, 1, 0, 0);
            } else {
                dir.rotateAxis(curl * (k == 0 ? 1.25f : 1.1f), 1, 0, 0);
            }
            Vector3f next = new Vector3f(dir).mul(seg[k] * s * length).add(at);
            if (k < 2) {
                bone(c, p, at, next, (.09f - .012f * k) * s, light, argb, seed + k);
            } else {
                spike(c, p, at, new Vector3f(dir).mul(.16f * s).add(next), .12f * s, new Vector3f(0, 0, .05f * s), light, shade(argb, .82f), seed + k);
            }
            at = next;
        }
    }

    /**
     * A picture lying in the plane of {@code a} (its width) and {@code b} (its height), round (x, y, z), seen from both sides: a leaf, a blossom. Lit from above
     * whichever way it is turned, as the game lights its plants.
     */
    public static void card(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, Vector3f a, Vector3f b, float ha, float hb, int light, int argb) {
        face(c, p, x, y, z, a, ha, b, hb, false, 0, 1, 0, 0, 0, 1, 1, light, argb);
    }

    /** A flat piece of a repeating texture round (x, y, z), from (u, v), as many pixels of it as it is large. */
    public static void sheet(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, Vector3f a, float ha, Vector3f b, float hb, float u, float v, int light, int argb) {
        face(c, p, x, y, z, a, ha, b, hb, false, u, v, ha * 2, hb * 2, light, argb);
    }

    /** A picture lying on the ground round (x, y, z), {@code half} from its middle to its sides, turned by {@code turn} quarter turns. */
    public static void ground(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, float half, int turn, int light, int argb) {
        Vector3f a = (turn & 1) == 0 ? new Vector3f(1, 0, 0) : new Vector3f(0, 0, 1), b = (turn & 1) == 0 ? new Vector3f(0, 0, 1) : new Vector3f(1, 0, 0);
        if ((turn & 2) != 0) {
            a.negate();
        }
        face(c, p, x, y, z, a, half, b, half, a.z * b.x - a.x * b.z < 0, 0, 0, 1, 1, light, argb);
    }
}
