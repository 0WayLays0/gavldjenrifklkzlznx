package com.waylays.arcanes.client.render.lotus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Lotus Throne: a great lotus wide open under the caster's feet, turning slowly on a mandala; behind the caster's head a
 * halo of gold, a crown of petals turning in it, rays of light; small petals circling. When it looses a petal, the petal
 * flies off the flower spinning to its target and bursts there.
 */
public final class ThroneModel {
    /** A petal flies to its target in this many ticks. */
    private static final float FLIGHT = 6;

    private ThroneModel() {}

    /** Under the caster (the pose's origin), who faces {@code dir}; its last petal loosed {@code since} ticks ago at {@code target} (or null). */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f dir, float age, int life, float since, Vector3f target, int seed, int light) {
        float k = BossMesh.ramp(age, 0, 12) * (1 - BossMesh.ramp(age, life - 15, life));
        if (k <= .01f) {
            return;
        }
        PoseStack.Pose p = poseStack.last();
        // ---- the mandalas it turns on
        LotusMesh.floor(p, buffer, LotusMesh.MANDALA, .03f, 3.0f * k, age * .008f, .75f * k, .25f * k, light);
        LotusMesh.floor(p, buffer, LotusMesh.HEART_MANDALA, .06f, 1.9f * k, -age * .014f, 0, .6f * k, light);

        // ---- the throne itself, leaves spread under it
        LotusMesh.bloom(poseStack, buffer, view, LotusMesh.THRONE, new Vector3f(0, 0, 0), 1.5f * k, .97f + .04f * Mth.sin(age * .05f), age * .008f, age, 0xFFFFFFFF, 0xFFFFFFFF, .6f,
                LotusMesh.PINK, seed, light);
        VertexConsumer leaf = BossMesh.solid(buffer, LotusMesh.LEAF);
        for (int i = 0; i < 5; i++) {
            float a = i * Mth.TWO_PI / 5 + .5f - age * .004f;
            LotusMesh.leaf(leaf, p, new Vector3f(Mth.cos(a) * 1.55f * k, .09f + .012f * i, Mth.sin(a) * 1.55f * k), .72f * k, a, .22f, seed + i, 0xFFFFFFFF, light);
        }

        // ---- the halo behind the caster's head
        Vector3f f = new Vector3f(dir.x, 0, dir.z);
        if (f.lengthSquared() < 1.0E-6f) {
            f.set(0, 0, 1);
        }
        f.normalize();
        Vector3f side = new Vector3f(f.z, 0, -f.x), halo = new Vector3f(f).mul(-.46f).add(0, 1.62f, 0);
        poseStack.pushPose();
        poseStack.translate(halo.x, halo.y, halo.z);
        PoseStack.Pose h = poseStack.last();
        // Petals of gold-trimmed rose standing round it like rays, long and short in turn
        VertexConsumer solid = BossMesh.solid(buffer, LotusMesh.PETAL);
        for (int i = 0; i < 12; i++) {
            float a = i * Mth.TWO_PI / 12 + age * .012f;
            Vector3f out = new Vector3f(side).mul(Mth.cos(a)).add(0, Mth.sin(a), 0);
            LotusMesh.petal(1, .52f, 0, .3f, 0).placed(LotusMesh.frame(out, f), new Vector3f(out).mul(.40f * k), (i % 2 == 0 ? .50f : .34f) * k).draw(solid, h, 0xFFFFFFFF, 0xFFFFFFFF, light);
        }
        float turn = -age * .02f;
        Vector3f u = new Vector3f(side).mul(Mth.cos(turn)).add(0, Mth.sin(turn), 0), v = new Vector3f(side).mul(-Mth.sin(turn)).add(0, Mth.cos(turn), 0);
        BossMesh.plate(BossMesh.see(buffer, LotusMesh.HALO), h, new Vector3f(f).mul(.05f), u, v, 1.5f * k, 0xFFFFFFFF, light);
        BossMesh.plate(BossMesh.light(buffer, LotusMesh.HALO), h, new Vector3f(f).mul(.07f), u, v, 1.5f * k, BossMesh.glow(0xFFFFFF, .5f + .2f * Mth.sin(age * .08f)), light);
        for (int i = 0; i < 8; i++) {
            float a = i * Mth.TWO_PI / 8 + age * .006f, far = (1.15f + .25f * Mth.sin(age * .07f + i * 2)) * k;
            Vector3f out = new Vector3f(side).mul(Mth.cos(a)).add(0, Mth.sin(a), 0);
            LotusMesh.ray(h, buffer, new Vector3f(out).mul(.8f * k), new Vector3f(out).mul(far), .025f, 0xFFE9A0, .7f * k, light);
        }
        RitualMesh.billboard(BossMesh.light(buffer, BossMesh.GLOW), poseStack, view, new Vector3f(f).mul(-.05f), 1.9f * k, 0, -1, BossMesh.glow(LotusMesh.GOLD, .28f * k), light);
        poseStack.popPose();

        // ---- small petals circling the caster
        solid = BossMesh.solid(buffer, LotusMesh.PETAL);
        for (int i = 0; i < 9; i++) {
            float a = i * Mth.TWO_PI / 9 + age * .05f;
            LotusMesh.loose(solid, p, new Vector3f(Mth.cos(a) * 1.35f, .9f + .5f * Mth.sin(age * .07f + i * 1.3f), Mth.sin(a) * 1.35f), .28f * k, age * .12f + i, 0xFFFFFF, light);
        }

        // ---- a petal loosed at a foe
        if (target != null && since >= 0 && since < FLIGHT + 26) {
            Vector3f from = new Vector3f(0, .9f, 0);
            float t = since / FLIGHT;
            if (t < 1) {
                Vector3f d = new Vector3f(target).sub(from).normalize(), at = new Vector3f(from).lerp(target, t).add(0, Mth.sin(t * Mth.PI) * .6f, 0);
                Quaternionf q = LotusMesh.frame(d, BossMesh.across(d).rotateAxis(since * 1.2f, d.x, d.y, d.z));
                LotusMesh.petal(1, .62f, 0, .3f, -.1f).placed(q, new Vector3f(at).sub(new Vector3f(d).mul(.3f)), .6f).draw(BossMesh.solid(buffer, LotusMesh.PETAL), p, 0xFFFFFFFF, 0xFFFFFFFF, light);
                LotusMesh.ray(p, buffer, at, new Vector3f(at).sub(new Vector3f(d).mul(1.8f)), .05f, LotusMesh.PINK, .9f, light);
                LotusMesh.star(poseStack, buffer, view, new Vector3f(at).add(new Vector3f(d).mul(.3f)), .5f, 0xFFF4C8, 1, light);
            } else {
                LotusMesh.burst(poseStack, buffer, view, target, since - FLIGHT, .8f, 7, target.y - .9f, seed, light);
            }
        }
        LotusMesh.glints(poseStack, buffer, view, new Vector3f(0, .2f, 0), 1.9f, 2.6f, age, 12, k, seed, light);
    }
}
