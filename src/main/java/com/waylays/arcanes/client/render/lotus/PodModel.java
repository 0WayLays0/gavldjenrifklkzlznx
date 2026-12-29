package com.waylays.arcanes.client.render.lotus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.Blocky;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Seed Pod: a lotus seed head floats at the caster's shoulder, four square tiers of green widening to its flat pitted top,
 * which it turns toward the foe; its stem hangs beneath it to a small leaf, a halo of gold turns round it. When it shoots, it
 * kicks back, a seed flies from it with a line of light, and where the seed strikes a little lotus springs open and fades.
 */
public final class PodModel {
    /** A seed flies for this many ticks, then a flower opens where it struck for {@link #BLOOM} more. */
    private static final float FLIGHT = 5, BLOOM = 20;
    /** The pod floats this high (as the scene says) and is drawn this big. */
    private static final float HEIGHT = 2.2f, SIZE = .62f;
    /** Its tiers: how high each is, from its middle to its sides, and its colour. */
    private static final float[][] TIERS = {{-.70f, .11f, .12f}, {-.44f, .20f, .16f}, {-.16f, .32f, .14f}, {.07f, .42f, .12f}};
    private static final int[] TINTS = {0x6E9448, 0x88AA50, 0xA6BE5C, 0xC2CC6E};

    private PodModel() {}

    /** At the caster's shoulder (the pose's origin); facing {@code dir}; its last seed shot {@code since} ticks ago at {@code target} (or null). */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f dir, float age, int life, float since, Vector3f target, int seed, int light) {
        float k = BossMesh.ramp(age, 0, 10) * (1 - BossMesh.ramp(age, life - 12, life));
        if (k <= .01f) {
            return;
        }
        Vector3f centre = new Vector3f(0, HEIGHT + .1f * Mth.sin(age * .08f), 0);
        // It turns its top toward where it shoots, else ahead and up
        Vector3f aim = new Vector3f(dir.x, 0, dir.z);
        if (aim.lengthSquared() < 1.0E-6f) {
            aim.set(0, 0, 1);
        }
        aim.normalize();
        boolean shooting = target != null && since >= 0 && since < FLIGHT + BLOOM;
        if (shooting) {
            Vector3f to = new Vector3f(target).sub(centre);
            if (to.lengthSquared() > 1.0E-4f) {
                aim = to.normalize();
            }
        }
        float kick = shooting && since < 6 ? (float) Math.exp(-since / 2) : 0;
        Vector3f axis = new Vector3f(aim).mul(.55f).add(0, .85f, 0).normalize();
        centre.sub(new Vector3f(aim).mul(.25f * kick));
        Quaternionf q = LotusMesh.frame(axis, new Vector3f(aim).negate());
        float s = SIZE * k;

        poseStack.pushPose();
        poseStack.translate(centre.x, centre.y, centre.z);
        poseStack.mulPose(q);
        poseStack.scale(s, s, s);
        PoseStack.Pose p = poseStack.last();
        // ---- the halo turning round it
        LotusMesh.floor(p, buffer, LotusMesh.HALO, .12f, 1.15f + .25f * kick, age * .03f, 1, .12f + .5f * kick, light);
        // ---- the head itself, its flat top with the seeds in their pits, some of them standing out of it
        VertexConsumer fibre = BossMesh.solid(buffer, LotusMesh.FIBRE);
        for (int i = 0; i < TIERS.length; i++) {
            Blocky.box(fibre, p, 0, TIERS[i][0], 0, TIERS[i][1], TIERS[i][2], TIERS[i][1], light, BossMesh.argb(TINTS[i], 1), i * 7);
        }
        for (int side = 0; side < 4; side++) {
            float x = side == 0 ? .42f : side == 1 ? -.42f : 0, z = side == 2 ? .42f : side == 3 ? -.42f : 0;
            Blocky.box(fibre, p, x, .17f, z, x == 0 ? .46f : .04f, .05f, x == 0 ? .04f : .46f, light, BossMesh.argb(0xE0E896, 1), side);
        }
        for (int i = 0; i < 5; i++) {
            float x = i == 4 ? 0 : (i & 1) == 0 ? -.23f : .23f, z = i == 4 ? 0 : i < 2 ? -.23f : .23f, up = .02f * Mth.sin(age * .15f + i * 1.7f);
            Blocky.box(fibre, p, x, .20f + up, z, .05f, .05f, .05f, light, BossMesh.argb(0x7E9A38, 1), i + 20);
        }
        LotusMesh.podTop(BossMesh.solid(buffer, LotusMesh.POD), p, .194f, .40f, light);
        poseStack.popPose();

        // ---- its stem, hanging to a small leaf
        p = poseStack.last();
        Vector3f foot = q.transform(new Vector3f(0, -.78f * s, 0)).add(centre);
        Vector3f end = new Vector3f(foot).add(new Vector3f(aim).mul(-.4f)).add(.15f * Mth.sin(age * .05f), -.75f * k, 0);
        LotusMesh.stem(BossMesh.solid(buffer, LotusMesh.FIBRE), p, LotusMesh.path(foot, new Vector3f(foot).add(q.transform(new Vector3f(0, -.5f * k, 0))), new Vector3f(end).add(.3f, .3f, 0), end, 5),
                .04f * k, light);
        LotusMesh.leaf(BossMesh.solid(buffer, LotusMesh.LEAF), p, end, .32f * k, age * .01f, .35f, seed, 0xFFFFFFFF, light);
        Vector3f mouth = new Vector3f(centre).add(new Vector3f(axis).mul(.2f));
        RitualMesh.billboard(BossMesh.light(buffer, BossMesh.GLOW), poseStack, view, centre, 1.5f * k, 0, -1, BossMesh.glow(LotusMesh.GOLD, .14f + .4f * kick), light);
        LotusMesh.star(poseStack, buffer, view, mouth, 1.3f, 0xFFF4C8, kick, light);
        LotusMesh.glints(poseStack, buffer, view, new Vector3f(centre).add(0, -.5f, 0), .8f, 1, age, 5, k, seed, light);

        // ---- the seed in flight, then the flower where it struck
        if (shooting && since < FLIGHT) {
            float t = since / FLIGHT, t0 = Math.max(0, t - .4f);
            Vector3f at = new Vector3f(mouth).lerp(target, t).add(0, Mth.sin(t * Mth.PI) * .5f, 0);
            LotusMesh.ray(p, buffer, new Vector3f(mouth).lerp(target, t0).add(0, Mth.sin(t0 * Mth.PI) * .5f, 0), at, .05f, LotusMesh.GOLD, .9f, light);
            Blocky.box(BossMesh.solid(buffer, LotusMesh.FIBRE), p, at.x, at.y, at.z, .08f, .08f, .08f, light, BossMesh.argb(0x8AA040, 1), 3);
            LotusMesh.star(poseStack, buffer, view, at, .6f, 0xFFF4C8, .9f, light);
        } else if (shooting) {
            float b = (since - FLIGHT) / BLOOM, shrink = 1 - BossMesh.ramp(b, .6f, 1);
            LotusMesh.bloom(poseStack, buffer, view, LotusMesh.LOTUS, new Vector3f(target).add(0, -.4f, 0), .6f * shrink, .1f + .9f * BossMesh.ramp(b, 0, .35f), since * .05f, age, 0xFFFFFFFF, 0xFFFFFFFF,
                    .6f * shrink, LotusMesh.PINK, seed, light);
            LotusMesh.burst(poseStack, buffer, view, target, since - FLIGHT, .8f, 6, target.y - .9f, seed, light);
        }
    }
}
