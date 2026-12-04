package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.vox.Vox;
import com.waylays.arcanes.client.render.vox.VoxMat;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Titan's Fist, in blocks: a colossal gauntlet of iron plate built like a golem's arm, edged and riveted with gold,
 * plunges out of a ring of light in the sky, knuckles first, its arm a pillar of light reaching back up into it. Four
 * gold spikes stand on its knuckles; runes cut in the back of its hand burn brighter as it falls. It strikes: the ground
 * cracks open round it in lines of light, rocks fly, dust rolls out in cubes; then it is drawn back up.
 */
public final class FistModel {
    /** How far it leans in as it strikes (radians). */
    private static final float TILT = .62f;
    /** One texel of its plates, in units of the gauntlet. */
    private static final float PX = 1 / 8f;
    private static final float[] FINGERS = {-.75f, -.25f, .25f, .75f};

    private FistModel() {}

    /**
     * Where it lands (the pose's origin), coming from {@code from}; it lands {@code hit} ticks ago (negative before) after
     * falling {@code fall} ticks; facing {@code yaw} (degrees); {@code size} the blow's radius.
     */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f from, float age, float hit, float fall, float yaw, float size,
                            int zone, int seed, int light) {
        // Hangs in the circle a moment, then falls ever faster; after the blow it rests, then is drawn back up
        float hang = Math.max(0, fall - 14);
        float down = hit < 0 ? Mth.clamp((age - hang) / Math.max(1, fall - hang), 0, 1) : 1;
        down = down * down * down;
        float rise = BossMesh.ramp(hit, 18, 40);
        if (rise >= 1) {
            return;
        }
        float s = size * .5f;
        // It strikes leaning toward the caster, its arm reaching back up beyond the target; it falls along its arm
        Quaternionf orient = new Quaternionf().rotationY(-yaw * Mth.DEG_TO_RAD).rotateY(Mth.PI).rotateX(-TILT);
        Vector3f arm = orient.transform(new Vector3f(0, 1, 0));
        Vector3f strike = orient.transform(new Vector3f(0, -1.3f, .1f)).mul(s);
        Vector3f land = new Vector3f(strike).negate().add(0, .05f, 0);
        float dist = (from.y + 4) * (1 - down) + rise * rise * 34;
        Vector3f at = new Vector3f(land).add(new Vector3f(arm).mul(dist));
        float heat = Mth.clamp(age / Math.max(1, fall), 0, 1);
        float glow = .35f + .65f * heat * heat * (1 - rise);
        // A shudder as it bites in
        float shudder = hit >= 0 && hit < 10 ? Mth.sin(hit * 2.6f) * .06f * (1 - hit / 10) : 0;
        Quaternionf facing = new Quaternionf(orient).rotateZ(shudder);
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();

        // ---- the gauntlet
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        poseStack.mulPose(facing);
        poseStack.scale(s, s, s);
        gauntlet(b, poseStack, zone, glow);
        poseStack.popPose();

        // Rocks thrown up by the blow
        if (hit >= 0 && hit < 30) {
            BossVox.chunks(b, poseStack, new Vector3f(0, 0, 0), 14, .42f, hit, seed, VoxMat.OBSIDIAN, .5f);
            BossVox.chunks(b, poseStack, new Vector3f(0, 0, 0), 10, .5f, hit, seed + 40, VoxMat.BLACKSTONE, .4f);
        }

        // ---- light: the arm of light, the ring in the sky, the streaks of its fall, the cracks
        float armFade = (1 - rise) * Mth.clamp(age / 6, 0, 1);
        Vector3f cuff = new Vector3f(at).add(new Vector3f(arm).mul(s * 3.1f));
        Vector3f sky = new Vector3f(land).add(new Vector3f(arm).mul(from.y + 10));
        b.beam(root, cuff, sky, s * 1.7f, age * .05f, Vox.lit(zone, .45f * armFade));
        b.beam(root, cuff, sky, s * .7f, age * .08f, Vox.lit(0xFFFFFF, .45f * armFade));
        if (hit < 0 && down > .05f) {
            for (int k = 0; k < 8; k++) {
                float a = k * Mth.TWO_PI / 8 + seed;
                Vector3f a0 = new Vector3f(at).add(Mth.cos(a) * s * 1.1f, s * .6f, Mth.sin(a) * s * 1.1f);
                b.beam(root, a0, new Vector3f(a0).add(new Vector3f(arm).mul(4 + down * 10)), .22f, 0, Vox.lit(zone, .5f * down));
            }
        }
        Vector3f circleAt = new Vector3f(land).add(new Vector3f(arm).mul(from.y + 8));
        Vector3f cu = BossMesh.across(arm), cv = new Vector3f(arm).cross(cu).normalize();
        Vector3f ru = new Vector3f(cu).mul(Mth.cos(age * .03f)).add(new Vector3f(cv).mul(Mth.sin(age * .03f)));
        Vector3f rv = new Vector3f(arm).cross(ru).normalize();
        BossVox.ring(b, root, circleAt, ru, rv, s * 3.4f, zone, .9f * (1 - rise));
        BossVox.ring(b, root, circleAt, rv, ru, s * 2.2f, BossMesh.mix(zone, 0xFFFFFF, .4f), .7f * (1 - rise));
        if (hit >= 0) {
            float spread = BossMesh.ramp(hit, 0, 8);
            float fade = 1 - BossMesh.ramp(hit, 26, 40);
            BossVox.cracks(b, poseStack, .02f, 9, size * 1.3f * (.4f + .6f * spread), .22f, seed, zone, fade);
            float w = BossMesh.ramp(hit, 0, 12);
            BossVox.ring(b, root, 0, .1f, 0, size * (1 + w * 4) * .5f, 0xFFFFFF, (1 - w) * .9f);
            BossVox.ring(b, root, 0, .12f, 0, size * (1 + w * 2.6f) * .5f, zone, 1 - w);
            BossVox.dust(b, poseStack, 0, 12, s * (1 + 2.6f * BossMesh.ramp(hit, 0, 22)), 1.4f, BossMesh.ramp(hit, 0, 30), seed, 0x7A6C66, .6f * fade);
        }
        BossVox.halo(b, root, view, at, s * 4, zone, .22f * glow);
        b.flush(buffer);
    }

    /**
     * The gauntlet in its own space, {@code s} blocks a unit: the back of its hand to +Z, its knuckles down, its arm up
     * along +Y to the cuff at 3.
     */
    private static void gauntlet(Vox.Batch b, PoseStack poseStack, int zone, float glow) {
        PoseStack.Pose p = poseStack.last();
        int white = 0xFFFFFFFF;
        // The back of the hand and the palm
        b.box(p, -1, -.3f, -.6f, 1, 1.0f, .6f, VoxMat.IRON, PX, white);
        // The fingers, curled: the knuckle plates in front, the tips tucked under into the palm, a gold cap on each knuckle
        for (float c : FINGERS) {
            b.box(p, c - .235f, -1.1f, -.05f, c + .235f, -.25f, .66f, VoxMat.IRON, PX, white);
            b.box(p, c - .21f, -1.0f, -.6f, c + .21f, -.35f, -.05f, VoxMat.STEEL, PX, white);
            b.box(p, c - .2f, -1.18f, .05f, c + .2f, -1.04f, .56f, VoxMat.GOLD, PX, white);
        }
        // The thumb, folded across the front of the fingers
        b.box(p, .84f, -.62f, .3f, 1.14f, .2f, .84f, VoxMat.IRON, PX, white);
        b.box(p, .02f, -.88f, .64f, 1.06f, -.52f, .94f, VoxMat.IRON, PX, white);
        b.box(p, .02f, -.92f, .72f, .2f, -.48f, .98f, VoxMat.GOLD, PX, white);
        // The knuckle guard: a gold bar over the knuckles, a spike on each
        b.box(p, -1.06f, -.5f, .62f, .9f, -.3f, .8f, VoxMat.GOLD, PX, white);
        for (float c : FINGERS) {
            poseStack.pushPose();
            poseStack.translate(c, -.78f, .62f);
            poseStack.mulPose(new Quaternionf().rotationX(Mth.HALF_PI - .45f));
            BossVox.spike(b, poseStack.last(), .3f, .62f, 4, VoxMat.GOLD, VoxMat.LIGHT, PX);
            poseStack.popPose();
        }
        // Rivets down the back of the hand, and a red gem set in it
        for (int k = 0; k < 4; k++) {
            for (int side = -1; side <= 1; side += 2) {
                float x = side * .86f, y = -.1f + k * .33f;
                b.box(p, x - .06f, y - .06f, .6f, x + .06f, y + .06f, .66f, VoxMat.GOLD, PX, white);
            }
        }
        // The runes cut in the back of the hand, burning brighter as it falls
        int lit = Vox.lit(BossMesh.mix(zone, 0xFFFFFF, .25f), glow);
        int ink = 0xFF000000 | BossMesh.mix(0x50402A, 0xFFE8B0, glow);
        BossVox.runes(b, p, -.66f, .9f, .6f, 4, .085f, 3, ink, lit);
        BossVox.runes(b, p, -.66f, .42f, .6f, 4, .085f, 7, ink, lit);
        b.box(p, -.12f, .02f, .6f, .12f, .26f, .7f, VoxMat.TILE_RED, PX, white, Vox.lit(0xFF5040, .5f + .5f * glow));
        // The wrist: lames one over the next, each edged in gold
        for (int k = 0; k < 3; k++) {
            float y0 = 1.0f + k * .37f, hw = .8f + k * .04f;
            b.box(p, -hw, y0, -hw * .75f, hw, y0 + .37f, hw * .75f, VoxMat.IRON, PX, white);
            b.box(p, -hw - .05f, y0 + .29f, -hw * .75f - .05f, hw + .05f, y0 + .37f, hw * .75f + .05f, VoxMat.GOLD, PX, white);
        }
        // The vambrace flaring up to its cuff, a band of runes round it, the cuff's crest of spikes
        for (int k = 0; k < 3; k++) {
            float y0 = 2.11f + k * .27f, hw = .92f + k * .12f;
            b.box(p, -hw, y0, -hw * .8f, hw, y0 + .27f, hw * .8f, VoxMat.IRON, PX, white);
        }
        b.box(p, -1.34f, 2.92f, -1.1f, 1.34f, 3.08f, 1.1f, VoxMat.GOLD, PX, white);
        b.box(p, -1.0f, 3.08f, -.8f, 1.0f, 3.2f, .8f, VoxMat.IRON, PX, 0xFF8A8296);
        for (int face = 0; face < 4; face++) {
            poseStack.pushPose();
            poseStack.mulPose(new Quaternionf().rotationY(face * Mth.HALF_PI));
            poseStack.translate(0, 0, (face % 2 == 0 ? 1.04f * .8f : 1.04f) + .005f);
            BossVox.runes(b, poseStack.last(), -.49f, 2.65f, 0, 4, .066f, face * 4 + 1, ink, lit);
            poseStack.popPose();
        }
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6 + Mth.HALF_PI;
            poseStack.pushPose();
            poseStack.translate(Mth.cos(a) * 1.1f, 3.05f, Mth.sin(a) * .9f);
            poseStack.mulPose(new Quaternionf().rotationTo(0, 1, 0, Mth.cos(a) * .6f, 1, Mth.sin(a) * .6f));
            BossVox.spike(b, poseStack.last(), .26f, .55f, 3, VoxMat.GOLD, VoxMat.LIGHT, PX);
            poseStack.popPose();
        }
    }
}
