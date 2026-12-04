package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.vox.Vox;
import com.waylays.arcanes.client.render.vox.VoxMat;
import com.waylays.arcanes.client.render.vox.VoxShape;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The Executioner's Wheel, in cubes: a great wheel of riveted iron studded with gold, eight hooked steel blades round
 * its rim, a gold hub burning white at its heart, wrapped in pixel flames. It forms at the head of its strip spinning
 * faster and faster, then rolls down the whole of it, leaving a furrow of magma cooling behind and throwing sparks; at
 * the end it bursts apart in iron chunks and fire.
 */
public final class WheelModel {
    /** How long it takes to burst at the end (ticks). */
    public static final int BURST = 12;
    private static final int R = 16;
    /** Lying in the XZ plane, its axle along Y: the rim 12.5 cells out, the blades to 16. */
    private static final VoxShape SHAPE = VoxShape.of(2 * R + 1, 5, 2 * R + 1, WheelModel::cell, R + .5f, 2.5f, R + .5f);

    private WheelModel() {}

    private static VoxMat cell(int x, int y, int z) {
        float dx = x - R, dz = z - R;
        float d = Mth.sqrt(dx * dx + dz * dz);
        float a = (float) Math.atan2(dz, dx);
        int dy = Math.abs(y - 2);
        // Rim, gold studs on its faces
        if (d >= 10.5f && d < 12.5f && dy <= 1) {
            return VoxMat.IRON;
        }
        if (d >= 11 && d < 12 && dy == 2 && Math.floorMod(Math.round(a / Mth.TWO_PI * 16), 2) == 0
                && Math.abs(a / Mth.TWO_PI * 16 - Math.round(a / Mth.TWO_PI * 16)) < .2f) {
            return VoxMat.GOLD;
        }
        // Hub
        if (d < 1.6f && dy <= 2) {
            return dy == 0 ? VoxMat.HEAT : VoxMat.GOLD;
        }
        if (d < 3 && dy <= 1) {
            return VoxMat.GOLD;
        }
        // Inner ring and spokes
        if (d >= 6.5f && d < 7.6f && dy == 0) {
            return VoxMat.IRON;
        }
        for (int k = 0; k < 6; k++) {
            float sa = k * Mth.TWO_PI / 6;
            float along = dx * Mth.cos(sa) + dz * Mth.sin(sa);
            float across = -dx * Mth.sin(sa) + dz * Mth.cos(sa);
            if (along > 2 && d < 10.6f && Math.abs(across) < .75f && dy == 0) {
                return VoxMat.IRON;
            }
        }
        // Blades: hooked, sweeping back from the rim
        if (dy == 0 && d >= 12.5f) {
            for (int k = 0; k < 8; k++) {
                for (float t = 0; t <= 1.001f; t += .05f) {
                    float ba = k * Mth.TWO_PI / 8 + .6f * t;
                    float rr = 12.5f + 3.6f * t;
                    float w = 1.5f * (1 - t) + .45f;
                    float ex = Mth.cos(ba) * rr - dx, ez = Mth.sin(ba) * rr - dz;
                    if (ex * ex + ez * ez < w * w) {
                        return t > .7f ? VoxMat.LIGHT : VoxMat.STEEL;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Drawn from the head of its strip (the pose's origin, on the ground); {@code run} the strip (to its far end),
     * {@code radius} the wheel's, {@code age} ticks since it formed, {@code rolled} 0 to 1 how far down the strip it
     * has rolled, {@code since} ticks since it reached the end (negative before).
     */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f run, float radius, float age, float rolled,
                            float since, int seed, int light) {
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();
        float length = run.length();
        Vector3f fwd = new Vector3f(run.x, 0, run.z).normalize();
        Vector3f up = new Vector3f(0, 1, 0);
        Vector3f axis = new Vector3f(up).cross(fwd).normalize();
        float form = BossMesh.ramp(age, 0, 16);
        float burst = BossMesh.ramp(since, 0, BURST);
        float r = radius * (.2f + .8f * form);
        float s = length * rolled;
        Vector3f centre = new Vector3f(fwd).mul(s).add(0, r, 0);
        // Spinning up where it formed, then rolling (a turn for every 2 pi radii it rolls)
        float spin = .004f * age * age + s / Math.max(.5f, radius);
        float fade = 1 - burst;

        if (fade > .01f) {
            // Its own space: the axle along Y, turned by its spin
            Quaternionf frame = new Matrix3f(new Vector3f(fwd), new Vector3f(axis), new Vector3f(fwd).cross(axis).normalize())
                    .getNormalizedRotation(new Quaternionf()).rotateY(spin);
            poseStack.pushPose();
            poseStack.translate(centre.x, centre.y, centre.z);
            poseStack.mulPose(frame);
            float cell = r * (1 + .25f * burst) / 12.5f;
            b.shape(poseStack.last(), SHAPE, cell, fade >= .99f ? 0xFFFFFFFF : Vox.argb(0xFFFFFF, fade), 0xFF7040);
            poseStack.popPose();
            BossVox.halo(b, root, view, centre, r * 2.6f, 0xFF4030, .5f * fade);
        }
        // Pixel flames wrapped round it, streaming back as it rolls
        float rolling = rolled > 0 && rolled < 1 ? 1 : 0;
        for (int k = 0; k < 14; k++) {
            float a = k * Mth.TWO_PI / 14 - spin;
            Vector3f at = new Vector3f(fwd).mul(Mth.cos(a) * r).add(new Vector3f(up).mul(Mth.sin(a) * r)).add(centre);
            Vector3f stream = new Vector3f(up).mul(.8f).add(new Vector3f(fwd).mul(-.9f * rolling - .1f)).normalize();
            float h = (1.3f + .9f * BossMesh.hash(seed + k)) * (r / 2.6f) * (1 + .5f * rolling);
            b.flameAlong(root, view, at, stream, h * .7f, h, Vox.fireFrame(age, seed + k), Vox.lit(k % 4 == 0 ? 0xFFD080 : 0xFF4020, (.7f + .3f * form) * fade));
        }
        // The furrow it burns down the strip: magma, darkening as it cools behind it
        if (s > .1f) {
            float step = .5f;
            for (float x = 0; x < s; x += step) {
                float behind = s - x;
                float heat = (float) Math.exp(-behind / 8) * (1 - .6f * burst);
                if (heat < .05f) {
                    continue;
                }
                Vector3f a = new Vector3f(fwd).mul(x).add(new Vector3f(axis).mul(-.6f));
                Vector3f c = new Vector3f(fwd).mul(Math.min(s, x + step)).add(new Vector3f(axis).mul(.6f));
                b.box(root, Math.min(a.x, c.x), .01f, Math.min(a.z, c.z), Math.max(a.x, c.x), .08f, Math.max(a.z, c.z), VoxMat.MAGMA, 1 / 16f,
                        0xFF000000 | Vox.lit(0xFFFFFF, .35f + .65f * heat));
                if (heat > .4f && BossMesh.hash(seed + (int) (x * 3)) < .35f) {
                    b.flame(root, view, new Vector3f(fwd).mul(x), .6f, .9f * heat, Vox.fireFrame(age, (int) (x * 5)), Vox.lit(0xFF5020, heat));
                }
            }
        }
        // Sparks thrown up behind it where it bites the ground
        if (rolling > 0 || (since > 0 && since < 6)) {
            BossVox.sparks(b, root, new Vector3f(fwd).mul(s), 16, 2.2f, age, 12, seed, 0xFF5030, 1);
        }
        // Bursting apart at the end of its run: iron and steel thrown out, a flash of fire
        if (since > 0) {
            BossVox.chunks(b, poseStack, centre, 10, .35f, since, seed, VoxMat.IRON, r * .3f);
            BossVox.chunks(b, poseStack, centre, 6, .45f, since, seed + 50, VoxMat.STEEL, r * .2f);
            if (since < BURST) {
                BossVox.halo(b, root, view, centre, r * (2.5f + 3 * burst), 0xFF6040, 1 - burst);
                BossVox.halo(b, root, view, centre, r * 1.5f, 0xFFFFFF, (1 - burst) * (1 - burst));
            }
        }
        b.flush(buffer);
    }
}
