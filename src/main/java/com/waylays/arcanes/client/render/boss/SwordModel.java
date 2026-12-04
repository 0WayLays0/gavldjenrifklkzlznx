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

import java.util.Map;

/**
 * A sword of the Thousand Blades (and the Judgment Blade, bigger): a Minecraft sword grown huge, pixel by pixel, two
 * pixels thick. It hangs point up over its mark, dives up, over and straight down onto it, stands in the ground a
 * moment, then breaks into motes of light.
 */
public final class SwordModel {
    /** How long its dive takes (ticks), ending as its warning runs out. */
    public static final int DIVE = 9;
    /** How long it stands in the ground after (ticks). */
    public static final int STAND = 18;

    /** Point at the top: light along its edges, steel, a white-hot fuller; a winged gold guard with a crystal; a bound grip. */
    private static final String[] ART = {
            ".....L.....",
            "....LSL....",
            "....LHL....",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "...LSHSL...",
            "..LSSHSSL..",
            "G.GGGYGGG.G",
            "GGGOOYOOGGG",
            ".G..GGG..G.",
            "....KKK....",
            "....KGK....",
            "....KKK....",
            "....KGK....",
            "...GOYOG...",
            "....GGG....",
    };
    private static final VoxShape SHAPE = VoxShape.art(ART, Map.of('L', VoxMat.LIGHT, 'S', VoxMat.STEEL, 'H', VoxMat.HEAT, 'G', VoxMat.GOLD,
            'O', VoxMat.GOLD_ORNATE, 'Y', VoxMat.CRYSTAL, 'K', VoxMat.CLOTH), 2, false);

    private SwordModel() {}

    /**
     * Drawn from the spot it is meant for (the pose's origin, on the ground); {@code from} where it hangs (in the same
     * frame), {@code age} ticks since it appeared, {@code until} ticks until it strikes (negative after),
     * {@code length} its length, {@code color} its light.
     */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f from, float age, float until, float length, int color,
                            int seed, int light) {
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();
        float appear = BossMesh.ramp(age, 0, 8);
        // Hanging point up, leaning toward its mark
        Vector3f lean = new Vector3f(-from.x, 0, -from.z);
        if (lean.lengthSquared() > 1.0E-6f) {
            lean.normalize().mul(.3f);
        }
        Vector3f raised = new Vector3f(0, 1, 0).add(lean).normalize();
        float bob = Vox.snap(.18f * Mth.sin(age * .17f + seed), length / 32);
        Vector3f hang = new Vector3f(raised).mul(length * .5f).add(from).add(0, bob, 0);
        Vector3f tip;
        Vector3f dir;
        float alpha = 1;
        float speed = 0;
        float f = 0;
        if (until > DIVE) {
            tip = hang;
            dir = raised;
        } else if (until > 0) {
            // Up, over, and straight down onto its mark
            f = 1 - until / DIVE;
            float e = f * f * (1.6f - .6f * f);
            tip = path(hang, raised, length, e);
            dir = new Vector3f(path(hang, raised, length, Math.min(1, e + .02f))).sub(path(hang, raised, length, Math.max(0, e - .02f))).normalize();
            speed = f;
        } else {
            tip = new Vector3f(0, -length * .2f, 0);
            dir = new Vector3f(0, -1, 0);
            alpha = 1 - BossMesh.ramp(-until, STAND - 7, STAND);
        }
        float l = length * (.35f + .65f * appear);
        Vector3f flat = BossMesh.across(dir);
        // Turned a little about itself, so the swords of a volley do not all show the same face
        float roll = (BossMesh.hash(seed) - .5f) * 1.2f + (until > DIVE ? .15f * Mth.sin(age * .07f + seed) : 0);
        Vector3f thick = new Vector3f(dir).cross(flat).normalize();
        flat = new Vector3f(flat).mul(Mth.cos(roll)).add(new Vector3f(thick).mul(Mth.sin(roll)));
        thick = new Vector3f(dir).cross(flat).normalize();
        if (alpha > .01f) {
            sword(b, poseStack, view, tip, dir, flat, thick, l, color, alpha * appear);
        }
        // Streaking along its way: a trail of light and loose motes
        if (speed > 0) {
            int n = 8;
            Vector3f[] trail = new Vector3f[n];
            float e = f * f * (1.6f - .6f * f);
            for (int i = 0; i < n; i++) {
                trail[i] = path(hang, raised, length, Math.max(0, e - i / (float) (n - 1) * .45f));
            }
            BossVox.trail(b, root, trail, 1.1f, color, .5f + .4f * speed);
            for (int i = 1; i < n; i++) {
                BossVox.mote(b, root, trail[i], .25f * (1 - i / (float) n), Vox.lit(0xFFFFFF, 1 - i / (float) n));
            }
        }
        // The flash it forms in
        if (age < 12) {
            float k = 1 - age / 12;
            BossVox.halo(b, root, view, new Vector3f(dir).mul(-length * .4f).add(tip), 1.5f + 4 * (1 - k), 0xFFFFFF, k);
        }
        // Where it strikes: a ring racing out, light at its foot as it stands
        if (until <= 0) {
            float since = -until;
            float k = 1 - BossMesh.ramp(since, 0, 8);
            BossVox.ring(b, root, 0, .06f, 0, 1 + 5 * BossMesh.ramp(since, 0, 10), color, k);
            BossVox.pool(b, root, 0, .05f, 0, 2.6f, color, .7f * alpha);
            BossVox.halo(b, root, view, new Vector3f(0, .4f, 0), 3 + 4 * (1 - k), 0xFFFFFF, k);
            BossVox.sparks(b, root, new Vector3f(0, .1f, 0), 10, 1.6f, since, 10, seed, color, k);
        } else if (until < 20) {
            // The spot lights up as it comes
            BossVox.pool(b, root, 0, .05f, 0, 1.2f + 1.4f * (1 - until / 20), color, .5f * (1 - until / 20));
        }
        // Breaking into motes of light
        if (until < -(STAND - 8)) {
            float t = BossMesh.ramp(-until, STAND - 8, STAND);
            for (int k = 0; k < 14; k++) {
                float along = BossMesh.hash(seed + k * 3) * length * .9f;
                Vector3f at = new Vector3f(dir).mul(-along).add(tip);
                Vector3f drift = new Vector3f(BossMesh.hash(seed + k * 5) - .5f, .6f + BossMesh.hash(seed + k * 7), BossMesh.hash(seed + k * 11) - .5f).mul(2.2f * t);
                BossVox.mote(b, root, at.add(drift), .3f * (1 - t * .5f), Vox.lit(k % 3 == 0 ? 0xFFFFFF : color, 1 - t));
            }
        }
        b.flush(buffer);
    }

    /** Where its point is {@code e} (0 to 1) of the way along its dive: up from where it hangs, over, and down onto the origin. */
    private static Vector3f path(Vector3f hang, Vector3f raised, float length, float e) {
        Vector3f p0 = hang;
        Vector3f p1 = new Vector3f(raised).mul(5).add(hang);
        Vector3f p2 = new Vector3f(0, Math.max(hang.y, 6) + 4, 0);
        Vector3f p3 = new Vector3f(0, -length * .2f, 0);
        float u = 1 - e;
        return new Vector3f(p0).mul(u * u * u).add(new Vector3f(p1).mul(3 * u * u * e)).add(new Vector3f(p2).mul(3 * u * e * e)).add(new Vector3f(p3).mul(e * e * e));
    }

    /**
     * The sword alone, its point at {@code tip}, its blade running back from it against {@code dir}, flat across
     * {@code flat}; {@code length} from point to pommel; its light {@code color}; fading with {@code alpha}.
     */
    public static void sword(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f tip, Vector3f dir, Vector3f flat, Vector3f thick,
                             float length, int color, float alpha, int light) {
        Vox.Batch b = new Vox.Batch(light);
        sword(b, poseStack, view, tip, dir, flat, thick, length, color, alpha);
        b.flush(buffer);
    }

    static void sword(Vox.Batch b, PoseStack poseStack, WaterMesh.View view, Vector3f tip, Vector3f dir, Vector3f flat, Vector3f thick, float length,
                      int color, float alpha) {
        float cell = length / ART.length;
        Vector3f x = new Vector3f(flat).normalize();
        Vector3f y = new Vector3f(dir).normalize();
        // A right-handed frame: the sword is the same on both faces, so which way its depth runs does not show
        Quaternionf frame = new Matrix3f(x, y, new Vector3f(x).cross(y).normalize()).getNormalizedRotation(new Quaternionf());
        poseStack.pushPose();
        poseStack.translate(tip.x, tip.y, tip.z);
        poseStack.mulPose(frame);
        poseStack.translate(0, -length, 0);
        int argb = alpha >= .99f ? 0xFFFFFFFF : Vox.argb(0xFFFFFF, alpha);
        b.shape(poseStack.last(), SHAPE, cell, argb, BossMesh.mix(color, 0xFFFFFF, .35f));
        poseStack.popPose();
        // A ring of light behind the guard, and a halo
        Vector3f guard = new Vector3f(dir).mul(-length * (23f / ART.length)).add(tip);
        Vector3f right = view.camera().transform(new Vector3f(1, 0, 0));
        Vector3f up = view.camera().transform(new Vector3f(0, 1, 0));
        b.ring(poseStack.last(), guard, right, up, length * .5f, Vox.lit(color, .8f * alpha));
        BossVox.halo(b, poseStack.last(), view, guard, length * .4f, color, .6f * alpha);
    }
}
