package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The Wood Guardian, built like a creature of the game: a body, a face and shoulders carved in cubes of bark, square limbs, roots for feet, twigs for fingers, a
 * heart alight behind the branches of its chest, moss on its back, two boughs for horns in leaf and flower, vines hanging from its arms.
 */
final class GuardianArt {
    static final float HIP = 1.45f, THIGH = .82f, SHIN = .82f, SHOULDER_Y = 2.66f, SHOULDER_X = .86f, UPPER_ARM = .95f, FOREARM = .95f;
    private static final Vector3f NECK = new Vector3f(0, 2.85f, .05f);
    private static final float PX = Blocky.PX;
    private static final ResourceLocation STRAND = ArcanesOublies.id("textures/entity/wood/strand.png");
    private static final int FULL = 0xF000F0;

    private GuardianArt() {}

    /** How it stands: its legs' stride, its head's turn, how long since it raised its arms to slam and to call the roots (ticks). */
    record Stance(float limb, float walk, float headYaw, float slam, float slamTicks, float roots, float age, float formed) {}

    /** The bark's colour at a cube: streaks running up, as on a log. */
    private static int bark(int x, int y, int z, int seed) {
        float h = Blocky.hash(x * 31 + z * 57 + Math.floorDiv(y + (int) (3 * Blocky.hash(x * 7 + z)), 4) * 13 + seed);
        return h < .20f ? 0xFF3E2C18 : h < .52f ? 0xFF5A4326 : h < .84f ? 0xFF6E5432 : 0xFF86683E;
    }

    private static int moss(int x, int y, int z) {
        float h = Blocky.hash(x * 17 + z * 41 + y * 5);
        return h < .3f ? 0xFF4A6A22 : h < .75f ? 0xFF5E8230 : 0xFF7C9C3C;
    }

    /** Its chest, 24 x 18 x 15: broad above, hollow in front, a cage of branches over the hollow. */
    private static final Sculpt CHEST = Sculpt.of(24, 18, 15, (x, y, z) -> {
        float dx = Math.abs(x - 11.5f), dz = z - 7, half = y < 3 ? 7.6f + y * .7f : y > 15 ? 11.6f - (y - 15) * 1.5f : 9.6f + (y - 3) * .17f, deep = 6.4f - Math.max(0, 4 - y) * .5f;
        if (dx > half || Math.abs(dz) > deep || dx > half - 1.5f && Math.abs(dz) > deep - 1.5f) {
            return 0;
        }
        boolean hollow = z > 7 && dx < 5 && y > 4 && y < 14 && !(dx > 3.6f && (y == 5 || y == 13));
        if (hollow) {
            // The cage: three crooked branches down it
            boolean branch = z > 12 && (x == 8 + (y / 3) % 2 || x == 15 - (y / 4) % 2 || y == 9 - x % 2 && x > 8 && x < 15);
            return branch ? 0xFF7A5E38 : 0;
        }
        if (y > 14 && Blocky.hash(x * 3 + z * 7) < .75f || y == 14 && Blocky.hash(x * 5 + z * 3) < .4f || z < 2 && y > 9 && Blocky.hash(x * 9 + y) < .4f) {
            return moss(x, y, z);
        }
        // Deep grooves between its strands
        return (x + (y / 6)) % 5 == 0 ? 0xFF33240F : bark(x, y, z, 3);
    });
    /** Its waist, 15 x 11 x 10, two strands crossing on it. */
    private static final Sculpt WAIST = Sculpt.of(16, 13, 11, (x, y, z) -> {
        float dx = Math.abs(x - 7.5f), dz = Math.abs(z - 5), half = 7.4f - 2.0f * Mth.sin(y / 12f * Mth.PI);
        if (dx > half || dz > 4.4f || dx > half - 1.4f && dz > 3.2f) {
            return 0;
        }
        return Math.abs((x + y) % 7) == 0 ? 0xFF33240F : bark(x, y, z, 9);
    });
    /** Its head, 15 x 16 x 14, looking to +Z: a heavy brow, eyes deep under it, a knot for a nose, a crooked mouth, a beard of moss. */
    private static final Sculpt HEAD = Sculpt.of(15, 18, 15, (x, y, z) -> {
        int dx = Math.abs(x - 7);
        float half = y < 3 ? 4.6f + y * .5f : y > 13 ? 6.4f - (y - 13) * 1.1f : 6.5f, back = 1.5f, front = 12;
        boolean face = z >= 12;
        // Beard
        if (z >= 10 && z <= 12 && y < 5 && dx < 5 && y > (int) (3 * Blocky.hash(x * 3 + z)) + (dx > 3 ? 1 : 0) && z > 10) {
            if (y < 3 || z == 12 && y < 4 && dx > 2) {
                return moss(x, y, z);
            }
        }
        // Brow, nose
        if (z == 13 && (y == 11 || y == 12 && dx > 1) && dx < 7) {
            return bark(x, y, z, 5);
        }
        if (dx == 0 && (z == 13 && y < 11 && y > 6 || z == 14 && y < 9 && y > 6)) {
            return 0xFF86683E;
        }
        if (y < 3 || dx > half || z > front || z < back || dx > half - 1.5f && (z > front - 2 || z < back + 2) && y > 11) {
            return 0;
        }
        // Eyes: two pixels wide, burning at the back of their sockets
        if (y >= 8 && y <= 10 && dx >= 2 && dx <= 4) {
            if (z > 10) {
                return 0;
            }
            return z == 10 ? y == 9 || dx == 3 ? 0xFEE4FFB0 : 0xFE8FE04A : 0xFF20160C;
        }
        // Mouth
        if (z > 10 && y == 5 + (x + 1) % 3 / 2 && dx < 5) {
            return z == 11 ? 0xFE5E9A2E : 0;
        }
        if (y > 14 || y == 14 && Blocky.hash(x * 5 + z) < .6f) {
            return moss(x, y, z);
        }
        return (x + z + y / 5) % 6 == 0 ? 0xFF33240F : bark(x, y, z, 7);
    });
    /** A shoulder, a knot of roots under moss. */
    private static final Sculpt SHOULDER = Sculpt.of(12, 11, 12, (x, y, z) -> {
        float dx = x - 5.5f, dy = (y - 4.5f) * 1.05f, dz = z - 5.5f;
        if (dx * dx + dy * dy + dz * dz > 34 || Math.abs(dx) + Math.abs(dz) > 9.5f) {
            return 0;
        }
        return y > 7 || y > 5 && Blocky.hash(x * 7 + z * 5) < .45f ? moss(x, y, z) : (x + y + z) % 6 == 0 ? 0xFF33240F : bark(x, y, z, 11);
    });

    /** The points of its upper body lean about the hips; its head's, about the neck as well. */
    private record Frame(float lean, float headYaw, float breathe) {
        Vector3f upper(Vector3f p) {
            return new Vector3f(p).sub(0, HIP, 0).rotateX(lean).add(0, HIP + breathe, 0);
        }

        Vector3f head(Vector3f p) {
            return upper(new Vector3f(p).sub(NECK).rotateY(headYaw).add(NECK));
        }

        void lean(PoseStack ps) {
            ps.translate(0, HIP + breathe, 0);
            ps.mulPose(Axis.XP.rotation(lean));
            ps.translate(0, -HIP, 0);
        }
    }

    /** One arm or leg: its three joints, its two thicknesses. */
    private record Limb(Vector3f a, Vector3f b, Vector3f c, float w0, float w1) {}

    /** Draws it, its feet on the origin, facing +Z. */
    static void draw(PoseStack ps, MultiBufferSource b, int light, Stance s, int seed) {
        float age = s.age, limb = s.limb, walk = s.walk, slam = s.slam, roots = s.roots;
        float lean = .12f + .05f * walk + (slam >= 4 && slam < s.slamTicks ? .3f : 0) + (roots >= 6 && roots < 14 ? .4f : 0), bob = walk * .07f * Math.abs(Mth.sin(limb * .55f));
        Frame f = new Frame(lean, -s.headYaw * Mth.DEG_TO_RAD, .03f * Mth.sin(age * .08f) - bob);
        PoseStack.Pose p = ps.last();
        // Where its joints are
        Limb[] legs = new Limb[2], arms = new Limb[2];
        float[] curls = new float[2];
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            float phase = limb * .55f + (i == 0 ? 0 : Mth.PI);
            Vector3f hip = new Vector3f(side * .40f, HIP - bob, 0), foot = new Vector3f(side * .50f, .22f + Math.max(0, Mth.cos(phase)) * .38f * walk, .5f * walk * Mth.sin(phase) + .05f);
            legs[i] = new Limb(hip, joint(hip, foot, THIGH, SHIN, new Vector3f(side * .15f, 0, 1)), foot, .44f, .50f);
            float swing = Mth.sin(limb * .55f + (i == 0 ? Mth.PI : 0)) * .45f * walk;
            Vector3f rest = new Vector3f(side * 1.14f, .98f + f.breathe, .32f + swing), hand = rest;
            float curl = .35f;
            if (slam >= 0 && slam < s.slamTicks + 6) {
                Vector3f up = new Vector3f(side * .55f, 4.5f, .4f), down = new Vector3f(side * .46f, .5f, 2);
                hand = slam < 4 ? lerp(rest, up, smooth(slam / 4)) : slam < 7 ? lerp(up, down, (slam - 4) * (slam - 4) / 9) : slam < s.slamTicks ? down : lerp(down, rest, smooth((slam - s.slamTicks) / 6));
                curl = .9f;
            } else if (roots >= 0 && roots < 20) {
                Vector3f up = new Vector3f(side * .75f, 3.8f, .9f), in = new Vector3f(side * .55f, -.2f, 1.6f);
                hand = roots < 6 ? lerp(rest, up, smooth(roots / 6)) : roots < 9 ? lerp(up, in, (roots - 6) / 3) : roots < 14 ? in : lerp(in, rest, smooth((roots - 14) / 6));
                curl = .1f;
            }
            Vector3f shoulder = f.upper(new Vector3f(side * SHOULDER_X, SHOULDER_Y, 0));
            arms[i] = new Limb(shoulder, joint(shoulder, hand, UPPER_ARM, FOREARM, new Vector3f(side * .7f, -.1f, -1)), hand, .375f, .44f);
            curls[i] = curl;
        }
        // Its limbs, square, a thinner root wound round each
        VertexConsumer c = WoodArt.bark(b);
        for (int i = 0; i < 4; i++) {
            Limb l = i < 2 ? legs[i] : arms[i - 2];
            Blocky.beam(c, p, l.a, l.b, l.w0, .06f, light, -1, i * 7);
            Blocky.beam(c, p, l.b, l.c, l.w1, .02f, light, 0xFFF0E4D8, i * 7 + 3);
            Blocky.beam(c, p, new Vector3f(l.b).lerp(l.a, .16f), new Vector3f(l.b).lerp(l.c, .16f), l.w1 + .06f, 0, light, 0xFFD8C8B8, i * 7 + 5);
            wound(c, p, l.a, l.b, l.w0 * .62f, .10f, i, light);
            wound(c, p, l.b, l.c, l.w1 * .62f, .10f, i + 2, light);
        }
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? -1 : 1;
            Vector3f foot = legs[i].c;
            Blocky.box(c, p, foot.x, foot.y - .06f, foot.z + .06f, .31f, .16f, .34f, light, -1, i + 60);
            for (int k = 0; k < 5; k++) {
                // Roots for toes, one for a heel
                float a = k < 4 ? (k - 1.5f) * .42f + side * .15f : Mth.PI + side * .2f, len = k < 4 ? .62f + .10f * Blocky.hash(seed + i * 9 + k) : .46f;
                Vector3f d = new Vector3f(Mth.sin(a), 0, Mth.cos(a));
                Blocky.limb(c, p, new Vector3f[]{new Vector3f(foot).add(d.x * .2f, -.02f, d.z * .2f), new Vector3f(foot).add(d.x * len * .7f, -foot.y + .10f + foot.y * .3f, d.z * len * .7f),
                        new Vector3f(foot).add(d.x * len * 1.15f, -foot.y + .01f, d.z * len * 1.15f)}, .19f, .10f, light, 0xFFE8DCD0, seed + k + i * 5);
            }
            hand(c, p, arms[i].b, arms[i].c, side, curls[i], light, seed + i * 7);
        }
        // Its horns: two boughs, each with a twig
        List<Vector3f> tufts = new ArrayList<>();
        for (int side = -1; side <= 1; side += 2) {
            Vector3f[] bough = {f.head(new Vector3f(side * .24f, 3.62f, 0)), f.head(new Vector3f(side * .52f, 3.98f, -.10f)), f.head(new Vector3f(side * .60f, 4.38f, -.26f)),
                    f.head(new Vector3f(side * .88f, 4.70f, -.30f))};
            Blocky.limb(c, p, bough, .19f, .10f, light, -1, seed + side);
            Vector3f twig = f.head(new Vector3f(side * 1.0f, 4.16f, .06f)), inner = f.head(new Vector3f(side * .30f, 4.52f, .05f));
            Blocky.beam(c, p, bough[1], twig, .10f, light, -1, seed + side + 5);
            Blocky.beam(c, p, bough[2], inner, .09f, light, -1, seed + side + 6);
            tufts.add(bough[3]);
            tufts.add(twig);
            tufts.add(inner);
        }
        // Its carved parts
        VertexConsumer w = WoodArt.white(b);
        ps.pushPose();
        f.lean(ps);
        carve(ps, w, WAIST, 0, HIP - .22f, 0, light);
        carve(ps, w, CHEST, 0, HIP + .42f, .02f, light);
        for (int side = -1; side <= 1; side += 2) {
            carve(ps, w, SHOULDER, side * SHOULDER_X, SHOULDER_Y - .28f, 0, light);
        }
        ps.translate(NECK.x, NECK.y, NECK.z);
        ps.mulPose(Axis.YP.rotation(f.headYaw));
        ps.translate(-NECK.x, -NECK.y, -NECK.z);
        carve(ps, w, HEAD, 0, 2.58f, .14f, light);
        ps.popPose();
        // Its heart, turning behind the cage
        float beat = .5f + .5f * Mth.sin(age * .15f);
        ps.pushPose();
        f.lean(ps);
        ps.translate(0, HIP + .42f + 9.5f * PX, .02f + 3.0f * PX);
        ps.mulPose(Axis.YP.rotation(age * .04f));
        ps.mulPose(Axis.ZP.rotation(.6f));
        float h = (2.7f + .6f * beat) * PX;
        Blocky.box(w, ps.last(), 0, 0, 0, h, h, h, FULL, 0xFFB4F060, 0);
        Blocky.box(w, ps.last(), 0, 0, 0, h * .6f, h * 1.25f, h * .6f, FULL, 0xFFF0FFC8, 0);
        ps.popPose();
        // Leaf, flower, moss and vine
        c = WoodArt.leaves(b, true);
        for (int i = 0; i < tufts.size(); i++) {
            Vector3f t = tufts.get(i);
            WoodArt.tuft(c, p, t.x, t.y + .06f, t.z, i % 3 == 0 ? .26f : .18f, seed + i * 13, light);
        }
        for (int side = -1; side <= 1; side += 2) {
            Vector3f t = f.upper(new Vector3f(side * (SHOULDER_X + .14f), SHOULDER_Y + .36f, -.12f));
            WoodArt.tuft(c, p, t.x, t.y, t.z, .20f, seed + 40 + side, light);
        }
        c = WoodArt.leaf(b);
        for (int k = 0; k < 16; k++) {
            float x = (Blocky.hash(seed + k * 3) - .5f) * 1.2f, z = (Blocky.hash(seed + k * 3 + 1) - .5f) * .7f;
            WoodArt.leafAt(c, p, k < 9 ? f.upper(new Vector3f(x, HIP + .42f + 17.5f * PX, z)) : f.head(new Vector3f(x * .5f, 3.68f, z * .8f + .1f)), .24f, seed + k * 5, age, light);
        }
        c = WoodArt.blossom(b);
        for (int k = 0; k < 5; k++) {
            Vector3f at = k < 3 ? new Vector3f((k - 1) * .42f - .1f, HIP + .42f + 18 * PX, -.18f + .12f * k) : null;
            if (at != null) {
                WoodArt.blossomAt(c, p, f.upper(at), new Vector3f(0, 1, -.2f), .25f, seed + k, light);
            } else {
                WoodArt.blossomAt(c, p, f.head(new Vector3f(k == 3 ? -.27f : .30f, 3.47f, .43f)), new Vector3f(0, .3f, 1), .22f, seed + k, light);
            }
        }
        c = b.getBuffer(RenderType.entityCutoutNoCull(STRAND));
        for (int i = 0; i < 2; i++) {
            Limb l = arms[i];
            for (int k = 0; k < 3; k++) {
                Vector3f at = new Vector3f(k < 2 ? l.a : l.b).lerp(k < 2 ? l.b : l.c, .3f + .35f * (k % 2));
                float len = .28f + .12f * k, sway = .10f * Mth.sin(age * .09f + k + i * 2);
                Blocky.sheet(c, p, at.x, at.y - len - l.w0 * .3f, at.z + sway * .5f, new Vector3f(1, 0, 0), .25f, new Vector3f(0, 1, -sway).normalize(), len, .25f * k, 0, light, -1);
            }
        }
        // The life in it, showing through the bark of its limbs
        c = WoodArt.sap(b);
        for (int i = 0; i < 4; i++) {
            Limb l = i < 2 ? legs[i] : arms[i - 2];
            int k = WoodArt.seen((.4f + .4f * beat) * s.formed);
            Blocky.beam(c, p, l.a, l.b, l.w0 + .008f, .05f, FULL, k, i * 7);
            Blocky.beam(c, p, l.b, l.c, l.w1 + .008f, .01f, FULL, k, i * 7 + 3);
        }
    }

    private static void carve(PoseStack ps, VertexConsumer c, Sculpt s, float x, float y, float z, int light) {
        ps.pushPose();
        ps.translate(x, y, z);
        s.draw(c, ps.last(), PX, light, -1);
        ps.popPose();
    }

    /** A thin root wound once round a limb. */
    private static void wound(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, float r, float w, int turn, int light) {
        Vector3f y = new Vector3f(b).sub(a);
        if (y.lengthSquared() < 1.0E-4f) {
            return;
        }
        Vector3f[] f = Blocky.frame(new Vector3f(y).normalize());
        Vector3f[] pts = new Vector3f[8];
        for (int k = 0; k < pts.length; k++) {
            float u = k / 7f, q = turn * 1.3f + u * 6.6f;
            pts[k] = new Vector3f(y).mul(.08f + .84f * u).add(a).add(new Vector3f(f[0]).mul(Mth.cos(q) * r)).add(new Vector3f(f[1]).mul(Mth.sin(q) * r));
        }
        Blocky.limb(c, p, pts, w, w * .8f, light, 0xFFC4B09A, turn);
    }

    /** A fist of wood: a square palm, four fingers of two joints, a thumb. */
    private static void hand(VertexConsumer c, PoseStack.Pose p, Vector3f elbow, Vector3f wrist, int side, float curl, int light, int seed) {
        Vector3f along = new Vector3f(wrist).sub(elbow).normalize();
        Vector3f across = new Vector3f(along).cross(0, 1, 0);
        if (across.lengthSquared() < 1.0E-4f) {
            across.set(1, 0, 0);
        }
        across.normalize();
        Vector3f back = new Vector3f(across).cross(along).normalize(), palm = new Vector3f(along).mul(.16f).add(wrist);
        Blocky.box(c, p, palm.x, palm.y, palm.z, across, along, new Vector3f(across).cross(along), .25f, .17f, .16f, .3f, .2f, true, true, light, -1);
        for (int k = 0; k < 5; k++) {
            boolean thumb = k == 4;
            float o = thumb ? side * .27f : (k - 1.5f) * .135f;
            Vector3f base = new Vector3f(across).mul(o).add(palm).add(new Vector3f(along).mul(thumb ? .02f : .14f));
            Vector3f d = new Vector3f(across).mul(thumb ? side * .8f : o * .8f).add(along).normalize();
            Vector3f mid = new Vector3f(d).mul(thumb ? .20f : .27f).add(base).add(new Vector3f(back).mul(-curl * .08f));
            Vector3f bent = new Vector3f(d).mul(1 - curl).add(new Vector3f(back).mul(-curl * 1.1f)).normalize();
            Blocky.beam(c, p, base, mid, .125f, .02f, light, 0xFFE8DCD0, seed + k);
            Blocky.beam(c, p, mid, new Vector3f(bent).mul(thumb ? .18f : .26f).add(mid), .095f, .02f, light, 0xFFC8B6A2, seed + k + 9);
        }
    }

    /** The middle joint of a limb from {@code a} to {@code b}, its bones {@code l1} and {@code l2}, bending towards {@code pole}. */
    static Vector3f joint(Vector3f a, Vector3f b, float l1, float l2, Vector3f pole) {
        Vector3f d = new Vector3f(b).sub(a);
        float dist = Mth.clamp(d.length(), .2f, l1 + l2 - .02f);
        d.normalize();
        float x = (l1 * l1 - l2 * l2 + dist * dist) / (2 * dist), h = Mth.sqrt(Math.max(0, l1 * l1 - x * x));
        Vector3f bend = new Vector3f(pole).sub(new Vector3f(d).mul(pole.dot(d)));
        if (bend.lengthSquared() < 1.0E-4f) {
            bend.set(0, 0, 1);
        }
        bend.normalize();
        return new Vector3f(a).add(new Vector3f(d).mul(x)).add(bend.mul(h));
    }

    private static float smooth(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static Vector3f lerp(Vector3f a, Vector3f b, float t) {
        return new Vector3f(a).lerp(b, t);
    }
}
