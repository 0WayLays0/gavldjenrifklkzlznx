package com.waylays.arcanes.client.render.terra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.boss.Baked;
import com.waylays.arcanes.client.render.boss.BossMesh;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A piece of stone: a solid cut out of a block by planes, as a stone is, every face flat and closed on its neighbours (so it
 * has no hole, whatever the cuts). Cut once, kept, and drawn anywhere at any size. It wears the game's own block textures,
 * laid flat on each face at the game's own grain: one tile a block, sixteen pixels to it, V along the stone's height.
 */
public final class Rock {
    private static final int[] BOXES = {1, 0, 0, -1, 0, 0, 0, 1, 0, 0, -1, 0, 0, 0, 1, 0, 0, -1};

    private final Baked baked = new Baked();

    private Rock() {}

    // ---------------------------------------------------------------- drawing

    /** Draws it at {@code pose}, {@code scale} its size, coloured by {@code tint}. */
    public void draw(VertexConsumer c, PoseStack.Pose pose, float scale, int tint, int light) {
        baked.draw(c, pose, scale, tint, light);
    }

    /** As {@link #draw}, at {@code at} turned by {@code turn} (in the pose's frame), {@code scale} along its three axes. */
    public void draw(VertexConsumer c, PoseStack ps, Vector3f at, Quaternionf turn, float sx, float sy, float sz, int tint, int light) {
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        ps.mulPose(turn);
        if (sx != sy || sy != sz) {
            ps.scale(sx, sy, sz);
            draw(c, ps.last(), 1, tint, light);
        } else {
            draw(c, ps.last(), sx, tint, light);
        }
        ps.popPose();
    }

    // ---------------------------------------------------------------- the shapes

    /** A lump of rock about {@code rx, ry, rz} from its middle to its sides, broken at {@code cuts} places. */
    public static Rock lump(int seed, float rx, float ry, float rz, int cuts) {
        Cutter k = new Cutter(rx, ry, rz);
        for (int i = 0; i < cuts; i++) {
            Vector3f d = new Vector3f(rnd(seed, i * 3) * 2 - 1, rnd(seed, i * 3 + 1) * 2 - 1, rnd(seed, i * 3 + 2) * 2 - 1);
            if (d.lengthSquared() < .02f) {
                continue;
            }
            d.normalize();
            // How far it reaches that way if it were an egg in its box, cut a little inside or outside of that
            float reach = Mth.sqrt(d.x * d.x * rx * rx + d.y * d.y * ry * ry + d.z * d.z * rz * rz);
            k.cut(d, reach * (.98f + .28f * rnd(seed, 90 + i)));
        }
        return k.done(seed);
    }

    /** A flat slab {@code w} by {@code h} and {@code t} thick (whole sizes), its corners broken off, its face not quite flat. */
    public static Rock slab(int seed, float w, float h, float t) {
        Cutter k = new Cutter(w * .5f, h * .5f, t * .5f);
        for (int i = 0; i < 4; i++) {
            if (rnd(seed, i) < .82f) {
                float sx = (i & 1) == 0 ? 1 : -1, sy = i < 2 ? 1 : -1, bite = .12f + .34f * rnd(seed, i + 10);
                float a = .5f + .9f * rnd(seed, i + 20);
                Vector3f d = new Vector3f(sx * a / w, sy / h, 0).normalize();
                k.cut(d, Math.abs(d.x) * w * .5f + Math.abs(d.y) * h * .5f - bite * Math.min(w, h) * .6f);
            }
        }
        // Its outer face in two or three planes, highest off its middle
        for (int i = 0; i < 3; i++) {
            float a = i * 2.1f + 6.28f * rnd(seed, 31);
            Vector3f d = new Vector3f(Mth.cos(a) * .22f, Mth.sin(a) * .22f, 1).normalize();
            k.cut(d, t * (.40f + .12f * rnd(seed, 40 + i)) + Math.min(w, h) * .03f);
        }
        return k.done(seed);
    }

    /** A pillar from y 0 to {@code h}, {@code sides} sides, {@code r0} thick at its foot and {@code r1} at its top, broken off aslant. */
    public static Rock pillar(int seed, int sides, float r0, float r1, float h) {
        float m = Math.max(r0, r1) * 1.3f;
        Cutter k = new Cutter(-m, 0, -m, m, h, m);
        float slope = (r0 - r1) / h;
        for (int i = 0; i < sides; i++) {
            float a = (i + .5f * (rnd(seed, i) - .5f)) * Mth.TWO_PI / sides;
            Vector3f d = new Vector3f(Mth.cos(a), slope, Mth.sin(a));
            float len = d.length();
            k.cut(d.div(len), r0 * (.92f + .14f * rnd(seed, i + 20)) / len);
        }
        for (int i = 0; i < 2; i++) {
            float a = 6.28f * rnd(seed, 50 + i), tilt = .25f + .55f * rnd(seed, 60 + i);
            Vector3f d = new Vector3f(Mth.cos(a) * tilt, 1, Mth.sin(a) * tilt).normalize();
            k.cut(d, d.y * (h - r1 * (.1f + .7f * i)));
        }
        return k.done(seed);
    }

    /** A crystal standing on y 0, six-sided, {@code h} tall, {@code r} thick, cut to a point off its middle. Its tip is paler. */
    public static Rock crystal(int seed, float r, float h) {
        Cutter k = new Cutter(-r * 1.3f, 0, -r * 1.3f, r * 1.3f, h, r * 1.3f);
        for (int i = 0; i < 6; i++) {
            float a = (i + .18f * (rnd(seed, i) - .5f)) * Mth.TWO_PI / 6;
            Vector3f d = new Vector3f(Mth.cos(a), .02f, Mth.sin(a)).normalize();
            k.cut(d, r * (.84f + .2f * rnd(seed, i + 10)));
            // Its point: a face over each side, some steeper
            float up = .42f + .3f * rnd(seed, i + 30);
            Vector3f t = new Vector3f(Mth.cos(a + .1f), up, Mth.sin(a + .1f)).normalize();
            k.cut(t, t.y * (h - r * .12f * rnd(seed, i + 40)));
        }
        k.pale = h;
        return k.done(seed);
    }

    /** A blade of volcanic glass along Z, point at {@code len} * .62, broken end behind: {@code w} wide (X), {@code t} thick (Y). */
    public static Rock blade(int seed, float len, float w, float t) {
        float tip = len * .62f, back = len * .38f;
        Cutter k = new Cutter(-w * .5f, -t * .5f, -back, w * .5f, t * .5f, tip);
        for (int sx = -1; sx <= 1; sx += 2) {
            // Two faces to each edge, above and below, then drawn in to the point; the root cut aslant
            for (int sy = -1; sy <= 1; sy += 2) {
                Vector3f d = new Vector3f(sx * t, sy * w * (.85f + .3f * rnd(seed, sx + sy * 3 + 9)), 0).normalize();
                k.cut(d, Math.abs(d.x) * w * .5f);
                Vector3f p = new Vector3f(sx * t * .9f, sy * w * .8f, w * t / len * 1.5f).normalize();
                k.cut(p, p.z * tip);
            }
            Vector3f p = new Vector3f(sx, 0, w * .5f / len * (1.1f + .9f * rnd(seed, 20 + sx))).normalize();
            k.cut(p, p.z * tip);
            Vector3f b = new Vector3f(sx * .8f, 0, -.35f - .4f * rnd(seed, 30 + sx)).normalize();
            k.cut(b, -b.z * back * (.95f + .1f * rnd(seed, 33 + sx)));
        }
        return k.done(seed);
    }

    static float rnd(int seed, int k) {
        return BossMesh.hash(seed * 7919 + k * 104729 + 13);
    }

    // ---------------------------------------------------------------- the cutting

    /** One flat face: the way it looks and its corners in order round it. */
    private record Face(Vector3f normal, List<Vector3f> corners) {}

    private static final class Cutter {
        private List<Face> faces = new ArrayList<>();
        /** Over what height the colour goes from deep to pale (0: the same all over). */
        private float pale;

        Cutter(float hx, float hy, float hz) {
            this(-hx, -hy, -hz, hx, hy, hz);
        }

        Cutter(float x0, float y0, float z0, float x1, float y1, float z1) {
            for (int f = 0; f < 6; f++) {
                Vector3f n = new Vector3f(BOXES[f * 3], BOXES[f * 3 + 1], BOXES[f * 3 + 2]);
                Vector3f u = Math.abs(n.y) > .5f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0), v = new Vector3f(n).cross(u);
                List<Vector3f> c = new ArrayList<>();
                for (int[] s : new int[][]{{-1, -1}, {1, -1}, {1, 1}, {-1, 1}}) {
                    Vector3f p = new Vector3f(n).add(new Vector3f(u).mul(s[0])).add(new Vector3f(v).mul(s[1]));
                    c.add(new Vector3f(p.x < 0 ? x0 : x1, p.y < 0 ? y0 : y1, p.z < 0 ? z0 : z1));
                }
                faces.add(new Face(n, c));
            }
        }

        /** What lies further than {@code dist} along {@code n} is cut away, the cut closed by a face. */
        void cut(Vector3f n, float dist) {
            List<Face> out = new ArrayList<>();
            List<Vector3f> rim = new ArrayList<>();
            boolean any = false, left = false;
            for (Face f : faces) {
                List<Vector3f> kept = new ArrayList<>();
                int m = f.corners.size();
                for (int i = 0; i < m; i++) {
                    Vector3f a = f.corners.get(i), b = f.corners.get((i + 1) % m);
                    float da = a.dot(n) - dist, db = b.dot(n) - dist;
                    if (da <= 1.0E-6f) {
                        kept.add(a);
                    } else {
                        any = true;
                    }
                    if (da > 1.0E-6f && db < -1.0E-6f || da < -1.0E-6f && db > 1.0E-6f) {
                        Vector3f x = new Vector3f(a).lerp(b, da / (da - db));
                        kept.add(x);
                        rim.add(x);
                    } else if (Math.abs(da) <= 1.0E-6f) {
                        rim.add(a);
                    }
                }
                if (kept.size() >= 3) {
                    out.add(new Face(f.normal, kept));
                    left = true;
                }
            }
            if (!any || !left || rim.size() < 3) {
                return;
            }
            // The rim's corners in order round their middle
            Vector3f mid = new Vector3f();
            rim.forEach(mid::add);
            mid.div(rim.size());
            Vector3f u = BossMesh.across(new Vector3f(n)), v = new Vector3f(n).cross(u);
            rim.sort((a, b) -> Float.compare(angle(a, mid, u, v), angle(b, mid, u, v)));
            List<Vector3f> closed = new ArrayList<>();
            for (Vector3f p : rim) {
                if (closed.isEmpty() || closed.getLast().distanceSquared(p) > 1.0E-9f && closed.getFirst().distanceSquared(p) > 1.0E-9f) {
                    closed.add(p);
                }
            }
            if (closed.size() >= 3) {
                out.add(new Face(new Vector3f(n), closed));
            }
            faces = out;
        }

        private static float angle(Vector3f p, Vector3f mid, Vector3f u, Vector3f v) {
            float x = p.x - mid.x, y = p.y - mid.y, z = p.z - mid.z;
            return (float) Mth.atan2(x * v.x + y * v.y + z * v.z, x * u.x + y * u.y + z * u.z);
        }

        /** Its faces recorded. */
        Rock done(int seed) {
            Rock r = new Rock();
            for (int i = 0; i < faces.size(); i++) {
                record(r.baked, faces.get(i), rnd(seed, 300 + i));
            }
            return r;
        }

        private void record(Baked out, Face f, float luck) {
            Vector3f n = f.normal;
            Vector3f v = Math.abs(n.y) > .93f ? new Vector3f(0, 0, 1) : new Vector3f(0, 1, 0);
            Vector3f u = new Vector3f(v).cross(n).normalize();
            v = new Vector3f(n).cross(u);
            // Each broken face is a shade of its own, and shows another part of the block (by whole pixels)
            float shade = .86f + .14f * luck, du = (int) (luck * 16) / 16f, dv = (int) (luck * 256 % 16) / 16f;
            List<Vector3f> c = f.corners;
            for (int i = 1; i + 1 < c.size(); i += 2) {
                Vector3f[] q = {c.get(0), c.get(i), c.get(i + 1), c.get(Math.min(i + 2, c.size() - 1))};
                for (Vector3f p : q) {
                    float s = shade;
                    if (pale > 0) {
                        s *= .62f + .38f * Mth.clamp(p.y / pale, 0, 1);
                    }
                    int g = Math.min(255, Math.round(255 * s));
                    RenderHelper.vertex(out, Baked.space(), p.x, p.y, p.z, p.dot(u) + du, -p.dot(v) + dv, 0xFF000000 | g << 16 | g << 8 | g, 0, n.x, n.y, n.z);
                }
            }
        }
    }
}
