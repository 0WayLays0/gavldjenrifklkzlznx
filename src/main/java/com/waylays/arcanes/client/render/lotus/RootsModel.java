package com.waylays.arcanes.client.render.lotus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.Blocky;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Roots of the Mire: a pool of black mud, glistening, bubbles swelling and bursting on it, dark puddles here and there,
 * old leaves half sunk in it; out of it rear the knotted roots of the lotus, swaying, pale and swollen between their
 * knots, thin rootlets at each knot; every second and a half they lash in toward its middle. Out of the mud, pure, a
 * few lotus stand on their stems: the lotus grows out of the mire.
 */
public final class RootsModel {
    /** When the roots first seize, then how often (ticks), as the scene does it. */
    private static final int FIRST = 12, EVERY = 30;

    private RootsModel() {}

    /** On the ground at the pose's origin, {@code radius} round, {@code life} ticks long. */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int life, float radius, int seed, int light) {
        float spread = BossMesh.ramp(age, 0, 10);
        float fade = 1 - BossMesh.ramp(age, life - 12, life);
        float r = radius * spread;
        if (r < .05f || fade <= 0) {
            return;
        }
        PoseStack.Pose p = poseStack.last();

        // ---- the mud: a ragged pool
        LotusMesh.floor(p, buffer, LotusMesh.MIRE, .04f, r * 1.06f, seed, fade, 0, light);

        // ---- bubbles swelling and bursting
        VertexConsumer bubble = BossMesh.solid(buffer, LotusMesh.MUD);
        for (int k = 0; k < 9; k++) {
            float cycle = 24 + 14 * BossMesh.hash(seed + k * 3);
            float t = ((age + k * 11) % cycle) / cycle;
            int round = (int) ((age + k * 11) / cycle);
            float a = BossMesh.hash(seed + k * 7 + round) * Mth.TWO_PI, d = r * .75f * (float) Math.sqrt(BossMesh.hash(seed + k * 13 + round * 5));
            float size = .22f * (float) Math.sin(Math.min(t * 1.15f, 1) * Mth.HALF_PI) * (t > .87f ? 0 : 1) * fade;
            if (size > .01f) {
                Blocky.box(bubble, p, Mth.cos(a) * d, .04f, Mth.sin(a) * d, size * .75f, size, size * .75f, light, 0xFFFFFFFF, k);
                Blocky.box(bubble, p, Mth.cos(a) * d, .04f, Mth.sin(a) * d, size, size * .7f, size, light, 0xFFE8E0D0, k + 3);
            }
        }

        // ---- old leaves, half sunk
        VertexConsumer leaf = BossMesh.solid(buffer, LotusMesh.LEAF);
        for (int k = 0; k < 3; k++) {
            float a = k * 2.2f + 1 + BossMesh.hash(seed + k);
            float d = r * (.5f + .3f * BossMesh.hash(seed + k * 3));
            poseStack.pushPose();
            poseStack.translate(Mth.cos(a) * d, .03f, Mth.sin(a) * d);
            poseStack.mulPose(new org.joml.Quaternionf().rotationY(a).rotateX(.25f + .1f * k));
            LotusMesh.leaf(leaf, poseStack.last(), new Vector3f(), .6f * spread, a, .15f, seed + k, BossMesh.argb(0xB0A070, 1), light);
            poseStack.popPose();
        }

        // ---- the roots
        VertexConsumer root = BossMesh.solid(buffer, LotusMesh.ROOT);
        Vector3f[][] paths = new Vector3f[8][];
        for (int k = 0; k < 8; k++) {
            float a = k * Mth.TWO_PI / 8 + BossMesh.hash(seed + k * 17) * .6f;
            float d = r * (.55f + .3f * BossMesh.hash(seed + k * 19));
            Vector3f out = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
            Vector3f foot = new Vector3f(out).mul(d).add(0, -.4f, 0);
            // Rising out of the mud, then a lash in toward the middle every so often
            float rise = BossMesh.ramp(age, 2 + k * 1.5f, 12 + k * 1.5f) * fade;
            float phase = age - FIRST + 4 - k * .6f;
            float lash = phase < 0 ? 0 : lashCurve((phase % EVERY) / 12f);
            float sway = Mth.sin(age * .09f + k * 1.9f);
            float h = (1.9f + .8f * BossMesh.hash(seed + k * 23)) * rise * (1 + .3f * lash);
            Vector3f side = new Vector3f(-out.z, 0, out.x);
            Vector3f c1 = new Vector3f(foot).add(new Vector3f(out).mul(.5f)).add(0, h * .9f, 0).add(new Vector3f(side).mul(.6f * sway));
            Vector3f tip = new Vector3f(foot).add(new Vector3f(out).mul(-(.4f + 1.6f * lash) * rise)).add(0, h * (1 - .45f * lash), 0)
                    .add(new Vector3f(side).mul(.5f * sway));
            Vector3f c2 = new Vector3f(tip).add(new Vector3f(out).mul(.9f - .3f * lash)).add(new Vector3f(side).mul(-.7f * sway)).add(0, .8f, 0);
            paths[k] = LotusMesh.path(foot, c1, c2, tip, 17);
            LotusMesh.root(root, p, paths[k], .30f * (.6f + .4f * rise), 4, light);
        }
        // Rootlets bristling at the knots
        VertexConsumer hair = BossMesh.solid(buffer, LotusMesh.FIBRE);
        for (int k = 0; k < paths.length; k++) {
            Vector3f[] path = paths[k];
            for (int n = 1; n < 4; n++) {
                int i = Math.min(path.length - 2, n * (path.length - 1) / 4);
                Vector3f at = path[i];
                if (at.y < .05f) {
                    continue;
                }
                for (int h = 0; h < 4; h++) {
                    float a = h * Mth.HALF_PI + k + n;
                    Vector3f end = new Vector3f(at).add(Mth.cos(a) * .25f, -.08f - .1f * BossMesh.hash(k * 7 + n * 3 + h), Mth.sin(a) * .25f);
                    Blocky.beam(hair, p, at, end, .022f, light, BossMesh.argb(0x6A5034, 1), h);
                }
            }
        }

        // ---- lotus standing pure out of the mire, the light of heaven on them
        VertexConsumer fibre = BossMesh.solid(buffer, LotusMesh.FIBRE);
        Vector3f[] heads = new Vector3f[3];
        for (int k = 0; k < 3; k++) {
            float a = k * 2.1f + .4f, d = r * (.22f + .12f * k), h = (.8f + .35f * k) * BossMesh.ramp(age, 4 + 3 * k, 16 + 3 * k) * fade;
            Vector3f foot = new Vector3f(Mth.cos(a) * d, .05f, Mth.sin(a) * d);
            heads[k] = new Vector3f(foot).add(.05f * Mth.sin(age * .06f + k), h, 0);
            LotusMesh.stem(fibre, p, LotusMesh.path(foot, new Vector3f(foot).add(0, h * .5f, 0), new Vector3f(heads[k]).add(0, -h * .3f, 0), heads[k], 4), .03f, light);
        }
        for (int k = 0; k < 3; k++) {
            float s = BossMesh.ramp(age, 4 + 3 * k, 16 + 3 * k) * fade;
            LotusMesh.bloom(poseStack, buffer, view, LotusMesh.LOTUS, heads[k], .55f * s, k == 1 ? .85f : .3f, k, age, 0xFFFFFFFF, 0xFFFFFFFF, .5f * s, LotusMesh.PINK, seed + k, light);
            LotusMesh.pillar(p, buffer, heads[k].x, heads[k].y, heads[k].z, 2.6f * s, .16f * s, LotusMesh.GOLD, .5f * s, light);
        }
        LotusMesh.glints(poseStack, buffer, view, new Vector3f(0, .3f, 0), r * .7f, 1.8f, age, 9, .9f * fade, seed, light);
    }

    /** How far a root has lashed in, {@code t} into its lash (0 to 1 strikes and comes back; past 1, at rest). */
    private static float lashCurve(float t) {
        if (t >= 1) {
            return 0;
        }
        return t < .3f ? BossMesh.ramp(t, 0, .3f) : 1 - BossMesh.ramp(t, .3f, 1);
    }
}
