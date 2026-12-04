package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.vox.Vox;
import com.waylays.arcanes.client.render.vox.VoxMat;
import com.waylays.arcanes.client.render.vox.VoxShape;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Annihilation Beam, in blocks: a rune engine forms at the head of the strip, facing down it: three rings of black iron
 * studded with gold turning on each other like a gyroscope, faster and faster as it charges, a great crimson gem cut in
 * pixels at their heart drawing the light in, rings of light spinning before it. Then it fires: a thick square beam of
 * crimson energy with a white-hot core rushes down the strip, rings of light racing along it, the ground burning under
 * it, the engine shuddering; and it winds down and folds away.
 */
public final class CannonModel {
    private static final int CRIMSON = 0xFF3048;
    private static final float CELL = .1f;
    private static final float[] RADII = {1.9f, 1.45f, 1.0f};
    private static final VoxShape[] RINGS = new VoxShape[3];
    private static final VoxShape SETTING = ring(6.4f, 5.4f, VoxMat.GOLD);
    /** The gem: two pyramids of crimson glass, a burning core. */
    private static final VoxShape GEM = VoxShape.of(11, 15, 11, (x, y, z) -> {
        float dx = Math.abs(x - 5), dz = Math.abs(z - 5), dy = Math.abs(y - 7);
        float d = dx + dz + dy * .72f;
        return d > 5.6f ? null : d < 3 ? VoxMat.TILE_RED : VoxMat.CRIMSON;
    }, 5.5f, 7.5f, 5.5f);

    static {
        for (int r = 0; r < 3; r++) {
            RINGS[r] = ring(RADII[r] / CELL, RADII[r] / CELL - 2.4f + r * .3f, VoxMat.IRON);
        }
    }

    private CannonModel() {}

    /** A ring of cells lying in the XZ plane, two cells deep, from {@code inner} to {@code outer} cells out. */
    private static VoxShape ring(float outer, float inner, VoxMat mat) {
        int n = (int) Math.ceil(outer);
        return VoxShape.of(2 * n + 1, 2, 2 * n + 1, (x, y, z) -> {
            float dx = x - n, dz = z - n;
            float d = Mth.sqrt(dx * dx + dz * dz);
            return d <= outer && d >= inner ? mat : null;
        }, n + .5f, 1, n + .5f);
    }

    /**
     * At the head of the strip (the pose's origin), its engine {@code height} up, facing down the strip along {@code forward};
     * {@code charge} 0 to 1 while it charges, {@code firing} ticks since it fired (negative before), lasting
     * {@code duration}; the beam {@code length} long and {@code width} wide.
     */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f forward, float height, float charge, float firing, int duration,
                            float age, float length, float width, int light) {
        boolean fired = firing >= 0;
        float end = 1 - Mth.clamp((firing - duration) / 8f, 0, 1);
        float form = Math.min(1, age / 10f) * end;
        if (form <= 0) {
            return;
        }
        Vector3f f = new Vector3f(forward).normalize();
        // High over the strip just ahead of the caster: clear of them, of the ground, and of a camera behind them
        Vector3f centre = new Vector3f(0, height + 3.2f, 0).add(new Vector3f(f).mul(2.5f));
        // The engine's own space: its axis (local Y) down the strip
        Quaternionf facing = new Quaternionf().rotationTo(new Vector3f(0, 1, 0), f);
        float spin = fired ? age * .5f : age * (.05f + .3f * charge * charge);
        float shake = fired && firing < duration ? .05f * Mth.sin(age * 3.1f) : 0;
        float s = form * (.6f + .4f * Math.min(1, charge + (fired ? 1 : 0))) * .8f;
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();
        int white = 0xFFFFFFFF;

        // ---- the rings: black iron, gold studs standing out of them
        for (int r = 0; r < 3; r++) {
            place(poseStack, centre, facing, s, shake);
            ring(poseStack, r, spin);
            b.shape(poseStack.last(), RINGS[r], CELL, white);
            float big = RADII[r];
            for (int k = 0; k < 8; k++) {
                float a = k * Mth.TWO_PI / 8;
                poseStack.pushPose();
                poseStack.translate(Mth.cos(a) * big, 0, Mth.sin(a) * big);
                poseStack.mulPose(new Quaternionf().rotationY(-a).rotateZ(-Mth.HALF_PI));
                BossVox.spike(b, poseStack.last(), .14f, .35f - r * .06f, 2, VoxMat.GOLD, VoxMat.LIGHT, CELL / 2);
                poseStack.popPose();
            }
            poseStack.popPose();
        }
        // ---- the gem at its heart, in its gold setting
        place(poseStack, centre, facing, s, shake);
        poseStack.mulPose(new Quaternionf().rotationY(spin * .7f));
        b.shape(poseStack.last(), SETTING, CELL, white);
        b.shape(poseStack.last(), GEM, CELL, white, Vox.lit(CRIMSON, fired ? 1 : .4f + .6f * charge));
        poseStack.popPose();

        // ---- light: the rings of light before it, motes drawn in, the beam, its rings
        Vector3f muzzle = new Vector3f(centre).add(new Vector3f(f).mul(1.2f));
        Vector3f u = BossMesh.across(f), v = new Vector3f(f).cross(u).normalize();
        float cs = Mth.cos(spin * 1.5f), sn = Mth.sin(spin * 1.5f);
        Vector3f ru = new Vector3f(u).mul(cs).add(new Vector3f(v).mul(sn)), rv = new Vector3f(u).mul(-sn).add(new Vector3f(v).mul(cs));
        float circle = (fired ? 2.7f : 1 + 1.5f * charge) * end;
        float lit = (fired ? 1 : .5f + .5f * charge) * end;
        BossVox.ring(b, root, muzzle, ru, rv, circle, CRIMSON, lit);
        BossVox.ring(b, root, new Vector3f(f).mul(.3f).add(muzzle), rv, ru, circle * .62f, 0xFF8090, lit * .8f);
        BossVox.halo(b, root, view, centre, (1.5f + 3 * charge + (fired ? 3 : 0)) * end, CRIMSON, fired ? 1 : .35f + .65f * charge);
        if (!fired) {
            for (int k = 0; k < 20; k++) {
                float t = (age * .05f + BossMesh.hash(k * 7)) % 1;
                float a = BossMesh.hash(k * 13) * Mth.TWO_PI + t * 3;
                float rr = 5 * (1 - t);
                Vector3f at = new Vector3f(centre).add(new Vector3f(u).mul(Mth.cos(a) * rr)).add(new Vector3f(v).mul(Mth.sin(a) * rr));
                BossVox.mote(b, root, at, .2f, Vox.lit(k % 3 == 0 ? 0xFFFFFF : CRIMSON, Mth.sin(t * Mth.PI) * charge));
            }
        } else if (end > 0) {
            Vector3f to = new Vector3f(muzzle).add(new Vector3f(f).mul(length));
            // Sloping down to the strip's far end, at the height of a body
            to.y = height;
            float flicker = .88f + .12f * Mth.sin(age * 2.3f) + .06f * Mth.sin(age * 5.7f);
            float burst = firing < 6 ? 1 + (1 - firing / 6) * .8f : 1;
            float w = width * end * flicker * burst;
            // A wide haze, the crimson body, the white-hot core
            b.beam(root, muzzle, to, w * 2.2f, age * .2f, Vox.lit(CRIMSON, .3f * end));
            b.beam(root, muzzle, to, w * 1.3f, age * .3f, Vox.lit(CRIMSON, end));
            b.beam(root, muzzle, to, w * .45f, age * .4f, Vox.lit(0xFFF4F0, end));
            // Rings of light racing down it
            Vector3f dir = new Vector3f(to).sub(muzzle).normalize();
            Vector3f bu = BossMesh.across(dir), bv = new Vector3f(dir).cross(bu).normalize();
            for (int k = 0; k < 12; k++) {
                float t = (age * .1f + k / 12f) % 1;
                BossVox.ring(b, root, new Vector3f(muzzle).lerp(to, t), bu, bv, w * (.95f + .45f * Mth.sin(t * Mth.PI)), k % 2 == 0 ? 0xFFFFFF : CRIMSON, (1 - t) * end);
            }
            // The ground it burns along: a furrow of magma
            float yaw = (float) Math.atan2(f.x, f.z);
            poseStack.pushPose();
            poseStack.mulPose(new Quaternionf().rotationY(yaw));
            int segs = Math.max(2, (int) (length / 2));
            for (int i = 0; i < segs; i++) {
                float z0 = 1.5f + length * i / segs, z1 = 1.5f + length * (i + 1) / segs;
                float heat = .6f + .4f * Mth.sin(age * .4f - i);
                b.box(poseStack.last(), -w * .9f, .01f, z0, w * .9f, .08f, z1, VoxMat.MAGMA, w / 4, 0xFF000000 | Vox.lit(0xFFFFFF, .5f + .5f * heat),
                        Vox.lit(0xFF5040, end * heat));
            }
            poseStack.popPose();
            // Where it strikes the far end: a blaze, a shock rolling out, sparks
            float throb = .8f + .2f * Mth.sin(age * 1.9f);
            BossVox.halo(b, root, view, to, w * 5 * throb, CRIMSON, end);
            BossVox.halo(b, root, view, to, w * 2.2f * throb, 0xFFFFFF, end);
            BossVox.halo(b, root, view, muzzle, w * 1.5f * burst, 0xFFE0E0, .7f * end);
            float wave = (age * .12f) % 1;
            BossVox.ring(b, root, to.x, .1f, to.z, w * (1 + 3 * wave), CRIMSON, (1 - wave) * end);
            BossVox.sparks(b, root, new Vector3f(to.x, .1f, to.z), 24, 4, age, 14, 7, CRIMSON, end);
        }
        b.flush(buffer);
    }

    private static void place(PoseStack poseStack, Vector3f centre, Quaternionf facing, float s, float shake) {
        poseStack.pushPose();
        poseStack.translate(centre.x + shake, centre.y + shake * .5f, centre.z);
        poseStack.mulPose(facing);
        poseStack.scale(s, s, s);
    }

    /** Turns ring {@code r} of the gyroscope: the outer about the engine's axis, the next two about crossing axes. */
    private static void ring(PoseStack poseStack, int r, float spin) {
        if (r == 0) {
            poseStack.mulPose(new Quaternionf().rotationY(spin));
        } else if (r == 1) {
            poseStack.mulPose(new Quaternionf().rotationX(spin * 1.3f + .6f));
        } else {
            poseStack.mulPose(new Quaternionf().rotationZ(-spin * 1.7f + 1.2f));
        }
    }

}
