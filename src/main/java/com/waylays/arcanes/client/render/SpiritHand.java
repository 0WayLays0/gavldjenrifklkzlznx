package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A ghost's hand: a palm, four fingers and a thumb run into one another like flesh (each point of them is drawn onto the
 * smooth union of all they are made of), long tapering tips, and a forearm that comes apart into rags. Worked out once,
 * for a few hands from wide open to a fist; what is drawn is between two of them. {@link SpiritLook} says what it is made of.
 * In the hand's own space: +z its fingers, +y its back, +x its thumb; the wrist at the origin; one unit from there to
 * the middle of the open fingers' last joints.
 */
final class SpiritHand {
    private static final int POSES = 9, PALM_AROUND = 20, FINGER_AROUND = 12, FINGER_LONG = 15;
    private static final float[] FINGER_X = {.225f, .078f, -.075f, -.218f}, FINGER_LEN = {.94f, 1.04f, .98f, .8f};
    /** The joints of a finger, how much each bends in a fist and at rest (degrees). */
    private static final float[] JOINT_LEN = {.24f, .19f, .27f}, JOINT_BEND = {80, 95, 62}, JOINT_REST = {4, 13, 17};
    /** The wrist: half its width and half its thickness. */
    private static final float WRIST_X = .165f, WRIST_Y = .118f;
    /** Along the palm: where each ring of it is, half its width there. */
    private static final float[][] PALM = {{0, WRIST_X}, {.05f, .172f}, {.10f, .19f}, {.15f, .22f}, {.21f, .26f}, {.3f, .3f}, {.4f, .315f}, {.49f, .32f}, {.56f, .32f}, {.62f, .27f}, {.66f, .17f}, {.67f, 0}};

    /** A stretch of flesh from one point to another, as thick as said at each. */
    private record Limb(float ax, float ay, float az, float bx, float by, float bz, float ra, float rb) {
        float far(float x, float y, float z) {
            float dx = bx - ax, dy = by - ay, dz = bz - az, l = dx * dx + dy * dy + dz * dz;
            float t = l < 1.0E-8f ? 0 : Mth.clamp(((x - ax) * dx + (y - ay) * dy + (z - az) * dz) / l, 0, 1);
            float ex = x - ax - dx * t, ey = y - ay - dy * t, ez = z - az - dz * t;
            return Mth.sqrt(ex * ex + ey * ey + ez * ez) - ra - (rb - ra) * t;
        }
    }

    /** What a ring of points is drawn onto: two bodies run into each other. */
    private record Flesh(Limb[] a, Limb[] b) {
        private static float union(Limb[] all, float x, float y, float z, float soft) {
            float d = 10;
            for (Limb l : all) {
                d = soft(d, l.far(x, y, z), soft);
            }
            return d;
        }

        private static float soft(float a, float b, float k) {
            float h = Math.max(0, k - Math.abs(a - b)) / k;
            return Math.min(a, b) - h * h * k * .25f;
        }

        float far(float x, float y, float z) {
            return soft(union(a, x, y, z, .09f), union(b, x, y, z, .012f), .10f);
        }

        Vector3f out(Vector3f p) {
            float e = .004f, d = far(p.x, p.y, p.z);
            Vector3f n = new Vector3f(far(p.x + e, p.y, p.z) - d, far(p.x, p.y + e, p.z) - d, far(p.x, p.y, p.z + e) - d);
            return n.lengthSquared() < 1.0E-12f ? new Vector3f(0, 1, 0) : n.normalize();
        }

        void settle(Vector3f p, int times) {
            for (int i = 0; i < times; i++) {
                float d = far(p.x, p.y, p.z);
                if (Math.abs(d) < .0008f) {
                    return;
                }
                p.sub(out(p).mul(d * .9f));
            }
        }

        /** The same, without leaving its own slice of the hand (so that no slice runs over the next). */
        void settleFlat(Vector3f p, int times) {
            for (int i = 0; i < times; i++) {
                float d = far(p.x, p.y, p.z);
                if (Math.abs(d) < .0008f) {
                    return;
                }
                Vector3f n = out(p);
                float across = n.x * n.x + n.y * n.y;
                p.sub(n.x * d * .8f / Math.max(.35f, across), n.y * d * .8f / Math.max(.35f, across), 0);
            }
        }
    }

    /** The points of one hand (three numbers each) and which way each faces. */
    private record Pose(float[] at, float[] out) {}

    /** What is the same for all: four points to a face; for each point, where it was on the open hand (its texture) and how far along a finger. */
    private record Shape(Pose[] poses, int[] faces, float[] u, float[] v, float[] tip) {}

    private static volatile Shape shape;

    private SpiritHand() {}

    /** Works it all out beforehand, away from the game's own thread. */
    static void prepare() {
        shape();
    }

    private static Shape shape() {
        Shape s = shape;
        if (s == null) {
            synchronized (SpiritHand.class) {
                s = shape;
                if (s == null) {
                    shape = s = make();
                }
            }
        }
        return s;
    }

    private static Shape make() {
        Pose[] poses = new Pose[POSES];
        List<int[]> faces = new ArrayList<>();
        List<Float> tips = new ArrayList<>();
        for (int i = 0; i < POSES; i++) {
            poses[i] = pose(i / (POSES - 1f), i == 0 ? faces : null, i == 0 ? tips : null);
        }
        int n = tips.size();
        float[] u = new float[n], v = new float[n], tip = new float[n];
        for (int i = 0; i < n; i++) {
            float[] open = poses[0].at;
            u[i] = open[i * 3] + .6f * open[i * 3 + 1];
            v[i] = open[i * 3 + 2];
            tip[i] = tips.get(i);
        }
        return new Shape(poses, faces.stream().flatMapToInt(java.util.Arrays::stream).toArray(), u, v, tip);
    }

    private static Pose pose(float curl, @javax.annotation.Nullable List<int[]> faces, @javax.annotation.Nullable List<Float> tips) {
        List<Limb> palm = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            palm.add(new Limb(FINGER_X[i] * .42f, 0, -.05f, FINGER_X[i], .004f, .56f, .082f, .084f));
            palm.add(new Limb(FINGER_X[i], .03f, .575f, FINGER_X[i], .03f, .58f, .072f, .072f));
        }
        palm.add(new Limb(.07f, -.02f, .06f, .25f, -.045f, .23f, .09f, .088f));
        palm.add(new Limb(-.04f, 0, -.15f, .04f, 0, -.15f, .118f, .118f));
        Limb[] body = palm.toArray(new Limb[0]);
        List<Vector3f> at = new ArrayList<>(), out = new ArrayList<>();
        List<Limb> bases = new ArrayList<>();
        List<Runnable> later = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Vector3f[] spine = i < 4 ? finger(i, curl) : thumb(curl);
            float thick = i == 4 ? 1.06f : i == 3 ? .88f : 1;
            float[] r = new float[FINGER_LONG];
            Limb[] limbs = new Limb[FINGER_LONG - 1];
            for (int k = 0; k < FINGER_LONG; k++) {
                float t = k / (FINGER_LONG - 1f);
                // Fuller at its joints, drawn out into a point
                float full = Mth.lerp(t, .076f, .043f) + .007f * (float) Math.exp(-Math.pow((t - .55f) / .07f, 2)) + .006f * (float) Math.exp(-Math.pow((t - .78f) / .05f, 2));
                r[k] = thick * full * (t < .7f ? 1 : (float) Math.pow(Math.max(0, (1 - t) / .3f), .85f)) + .002f;
            }
            for (int k = 0; k < limbs.length; k++) {
                limbs[k] = new Limb(spine[k].x, spine[k].y, spine[k].z, spine[k + 1].x, spine[k + 1].y, spine[k + 1].z, r[k], r[k + 1]);
            }
            for (int k = 0; k < 5; k++) {
                bases.add(limbs[k]);
            }
            Flesh flesh = new Flesh(body, limbs);
            boolean thumb = i == 4;
            later.add(() -> {
                int from = at.size();
                for (int k = 0; k < FINGER_LONG; k++) {
                    Vector3f d = new Vector3f(spine[Math.min(k + 1, FINGER_LONG - 1)]).sub(spine[Math.max(0, k - 1)]).normalize();
                    Vector3f side = new Vector3f(1, 0, 0).sub(new Vector3f(d).mul(d.x)).normalize(), up = new Vector3f(d).cross(side);
                    for (int q = 0; q <= FINGER_AROUND; q++) {
                        float a = q * Mth.TWO_PI / FINGER_AROUND;
                        Vector3f p = new Vector3f(side).mul(Mth.cos(a) * r[k]).add(new Vector3f(up).mul(Mth.sin(a) * r[k])).add(spine[k]);
                        // Where it comes out of the palm; of the thumb, what is deep within stays there, unseen
                        if (k < 7 && (!thumb || flesh.far(p.x, p.y, p.z) > -.034f)) {
                            flesh.settle(p, 4);
                        }
                        at.add(p);
                        out.add(k == FINGER_LONG - 1 ? d : flesh.out(p));
                        if (tips != null) {
                            tips.add(k / (FINGER_LONG - 1f));
                        }
                    }
                }
                rings(faces, from, FINGER_LONG, FINGER_AROUND);
            });
        }
        Flesh flesh = new Flesh(body, bases.toArray(new Limb[0]));
        for (int k = 0; k < PALM.length; k++) {
            for (int q = 0; q <= PALM_AROUND; q++) {
                float a = q * Mth.TWO_PI / PALM_AROUND, c = Mth.cos(a), s = Mth.sin(a);
                Vector3f p = new Vector3f(c * PALM[k][1], s * (k == PALM.length - 1 ? 0 : WRIST_Y), PALM[k][0]);
                if (k == 0) {
                    // Where the forearm goes on from
                    out.add(new Vector3f(c / WRIST_X, s / WRIST_Y, 0).normalize());
                } else {
                    // From the forearm's own round to the hand's, little by little
                    float hand = Mth.clamp(PALM[k][0] / .17f, 0, 1);
                    hand = hand * hand * (3 - 2 * hand);
                    Vector3f round = new Vector3f(p), way = new Vector3f(c / WRIST_X, s / WRIST_Y, 0).normalize();
                    if (PALM[k][0] < .5f) {
                        flesh.settleFlat(p, 7);
                    } else {
                        flesh.settle(p, 5);
                    }
                    way.lerp(flesh.out(p), hand).normalize();
                    p.set(round.lerp(p, hand));
                    out.add(way);
                }
                at.add(p);
                if (tips != null) {
                    tips.add(0f);
                }
            }
        }
        rings(faces, 0, PALM.length, PALM_AROUND);
        later.forEach(Runnable::run);
        return new Pose(flat(at), flat(out));
    }

    private static void rings(@javax.annotation.Nullable List<int[]> faces, int from, int rings, int around) {
        if (faces == null) {
            return;
        }
        for (int k = 0; k < rings - 1; k++) {
            for (int q = 0; q < around; q++) {
                int i = from + k * (around + 1) + q;
                faces.add(new int[]{i, i + 1, i + around + 2, i + around + 1});
            }
        }
    }

    private static float[] flat(List<Vector3f> all) {
        float[] out = new float[all.size() * 3];
        for (int i = 0; i < all.size(); i++) {
            Vector3f p = all.get(i);
            out[i * 3] = p.x;
            out[i * 3 + 1] = p.y;
            out[i * 3 + 2] = p.z;
        }
        return out;
    }

    /** The bones of finger {@code i}: from within the palm to its tip, each joint bending towards the palm. */
    private static Vector3f[] finger(int i, float curl) {
        Vector3f at = new Vector3f(FINGER_X[i], 0, .57f);
        List<Vector3f> bones = new ArrayList<>(List.of(new Vector3f(FINGER_X[i] * .9f, 0, .38f), new Vector3f(at)));
        // Spread when open; no two bent quite alike
        float bent = 0, splay = (1 - curl) * (FINGER_X[i] * 1.15f), own = (1 - curl) * (i == 1 ? 3 : i == 2 ? 8 : i == 3 ? 11 : 0);
        for (int j = 0; j < 3; j++) {
            bent += (curl * JOINT_BEND[j] + (1 - curl) * JOINT_REST[j] + own * .5f) * Mth.DEG_TO_RAD;
            at.add(new Vector3f(splay, -Mth.sin(bent), Mth.cos(bent)).normalize().mul(JOINT_LEN[j] * FINGER_LEN[i]));
            bones.add(new Vector3f(at));
        }
        return along(bones);
    }

    /** The thumb's: out to the side when open, across the folded fingers when shut. */
    private static Vector3f[] thumb(float curl) {
        float[][] open = {{.09f, -.02f, .13f}, {.28f, -.045f, .22f}, {.40f, -.06f, .35f}, {.475f, -.08f, .50f}, {.50f, -.12f, .66f}};
        float[][] shut = {{.09f, -.02f, .13f}, {.28f, -.09f, .25f}, {.29f, -.27f, .43f}, {.13f, -.36f, .53f}, {-.04f, -.35f, .57f}};
        List<Vector3f> bones = new ArrayList<>();
        for (int k = 0; k < open.length; k++) {
            bones.add(new Vector3f(open[k][0], open[k][1], open[k][2]).lerp(new Vector3f(shut[k][0], shut[k][1], shut[k][2]), curl));
        }
        return along(bones);
    }

    /** A smooth way through {@code bones}. */
    private static Vector3f[] along(List<Vector3f> bones) {
        Vector3f[] out = new Vector3f[FINGER_LONG];
        int n = bones.size() - 1;
        for (int k = 0; k < FINGER_LONG; k++) {
            float t = k * n / (FINGER_LONG - 1f);
            int i = Math.min(n - 1, (int) t);
            float f = t - i, f2 = f * f, f3 = f2 * f;
            Vector3f a = bones.get(Math.max(0, i - 1)), b = bones.get(i), c = bones.get(i + 1), d = bones.get(Math.min(n, i + 2));
            // Halfway between the bones themselves and a curve through them, so that a fist keeps its knuckles
            Vector3f curve = new Vector3f(b).mul(2).add(new Vector3f(c).sub(a).mul(f)).add(new Vector3f(a).mul(2).sub(new Vector3f(b).mul(5)).add(new Vector3f(c).mul(4)).sub(d).mul(f2))
                    .add(new Vector3f(b).mul(3).sub(a).sub(new Vector3f(c).mul(3)).add(d).mul(f3)).mul(.5f);
            out[k] = curve.lerp(new Vector3f(b).lerp(c, f), .25f);
        }
        return out;
    }

    // ---------------------------------------------------------------- drawing it

    private static final int ARM_AROUND = 16, ARM_LONG = 18;

    /**
     * See {@link FistMesh#hand}: {@code r}, {@code u}, {@code f} the hand's own axes. {@code grown} pushes its skin out (the
     * glow round it), by as much of its size.
     */
    static void draw(PoseStack.Pose p, VertexConsumer c, Vector3f wrist, Vector3f r, Vector3f u, Vector3f f, Vector3f armDir, float size, float curl, float arm, float grown, float glow, float seen) {
        Shape s = shape();
        float k = Mth.clamp(curl, 0, 1) * (POSES - 1);
        int i0 = Math.min(POSES - 2, (int) k);
        float t = k - i0;
        Pose a = s.poses[i0], b = s.poses[i0 + 1];
        for (int i : s.faces) {
            int j = i * 3;
            float nx = Mth.lerp(t, a.out[j], b.out[j]), ny = Mth.lerp(t, a.out[j + 1], b.out[j + 1]), nz = Mth.lerp(t, a.out[j + 2], b.out[j + 2]);
            float x = (Mth.lerp(t, a.at[j], b.at[j]) + nx * grown) * size, y = (Mth.lerp(t, a.at[j + 1], b.at[j + 1]) + ny * grown) * size, z = (Mth.lerp(t, a.at[j + 2], b.at[j + 2]) + nz * grown) * size;
            point(p, c, wrist, r, u, f, x, y, z, nx, ny, nz, s.u[i], s.v[i], SpiritLook.look(s.tip[i], 0, glow, seen));
        }
        // The forearm: out of the wrist the way the hand points, bending to its own way, coming apart as it goes
        float whole = Math.max(arm, .02f) / size;
        Vector3f way = new Vector3f(armDir).normalize(), back = new Vector3f(f).negate(), end = new Vector3f(way).mul(whole * size), pull = new Vector3f(back).mul(Math.min(.55f, whole * .5f) * size);
        Vector3f[] ring0 = null, ring1;
        Vector3f[] out0 = null, out1;
        float along0 = 0;
        for (int q = 0; q < ARM_LONG; q++) {
            // Closer together near the wrist
            float w = q / (ARM_LONG - 1f), g = w * w * .6f + w * .4f;
            Vector3f at = new Vector3f(pull).mul(2 * g * (1 - g)).add(new Vector3f(end).mul(g * g + 2 * g * (1 - g) * .45f)).add(wrist);
            Vector3f d = new Vector3f(pull).mul(2 - 4 * g).add(new Vector3f(end).mul(2 * g + (2 - 4 * g) * .45f)).normalize();
            Vector3f side = new Vector3f(r).sub(new Vector3f(d).mul(d.dot(r))), up;
            if (side.lengthSquared() < .02f) {
                side = new Vector3f(u).sub(new Vector3f(d).mul(d.dot(u)));
            }
            side.normalize();
            up = new Vector3f(side).cross(d);
            if (up.dot(u) < 0 && q == 0) {
                up.negate();
            } else if (out0 != null && up.dot(new Vector3f(ring0[ARM_AROUND / 4]).sub(new Vector3f(ring0[0]).lerp(ring0[ARM_AROUND / 2], .5f))) < 0) {
                up.negate();
            }
            float far = g * whole, full = 1 + .42f * Mth.sin(Math.min(1, far / 1.1f) * Mth.HALF_PI) - .22f * Mth.clamp((far - 1) / 1.5f, 0, 1);
            float wx = WRIST_X * full * (1 - .10f * Mth.sin(Math.min(1, far / .3f) * Mth.PI)) + grown, wy = WRIST_Y * full + grown;
            ring1 = new Vector3f[ARM_AROUND + 1];
            out1 = new Vector3f[ARM_AROUND + 1];
            for (int e = 0; e <= ARM_AROUND; e++) {
                float o = e * Mth.TWO_PI / ARM_AROUND, cs = Mth.cos(o), sn = Mth.sin(o);
                ring1[e] = new Vector3f(side).mul(cs * wx * size).add(new Vector3f(up).mul(sn * wy * size)).add(at);
                out1[e] = new Vector3f(side).mul(cs / wx).add(new Vector3f(up).mul(sn / wy)).normalize();
            }
            if (ring0 != null) {
                for (int e = 0; e < ARM_AROUND; e++) {
                    arm(p, c, ring0[e], out0[e], e, along0, whole, glow, seen);
                    arm(p, c, ring0[e + 1], out0[e + 1], e + 1, along0, whole, glow, seen);
                    arm(p, c, ring1[e + 1], out1[e + 1], e + 1, far, whole, glow, seen);
                    arm(p, c, ring1[e], out1[e], e, far, whole, glow, seen);
                }
            }
            ring0 = ring1;
            out0 = out1;
            along0 = far;
        }
    }

    private static void arm(PoseStack.Pose p, VertexConsumer c, Vector3f at, Vector3f out, int e, float far, float whole, float glow, float seen) {
        float o = e * Mth.TWO_PI / ARM_AROUND;
        // Whole near the wrist, in rags further off; only shreds of it go all the way
        float torn = Math.max(Mth.clamp((far - .55f) / 1.15f, 0, .66f), Mth.clamp((far - whole + .5f) / .5f, 0, 1) * Math.min(1, whole) * .8f);
        RenderHelper.vertex(c, p, at.x, at.y, at.z, WRIST_X * Mth.cos(o) + .6f * WRIST_Y * Mth.sin(o), -far, SpiritLook.look(0, torn, glow, seen), ElementFx.FULL, out.x, out.y, out.z);
    }

    private static void point(PoseStack.Pose p, VertexConsumer c, Vector3f o, Vector3f r, Vector3f u, Vector3f f, float x, float y, float z, float nx, float ny, float nz, float tu, float tv, int look) {
        RenderHelper.vertex(c, p, o.x + r.x * x + u.x * y + f.x * z, o.y + r.y * x + u.y * y + f.y * z, o.z + r.z * x + u.z * y + f.z * z, tu, tv, look, ElementFx.FULL,
                r.x * nx + u.x * ny + f.x * nz, r.y * nx + u.y * ny + f.y * nz, r.z * nx + u.z * ny + f.z * nz);
    }
}
