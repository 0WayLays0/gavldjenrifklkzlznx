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
 * Spectral Kings, in blocks: a dead king in pale plate built like an armour stand of steel boxes rises at the end of his
 * strip, kneeling on his planted greatsword, head bowed under a crown of gold spikes, his royal cape pooled behind him in
 * strips, his legs lost in a mist of cubes. When his time comes he stands, levels the sword and charges through the strip
 * in a blink, the cape streaming, the light of his eyes and the runes on his breastplate leaving a wake of ghost-fire;
 * then he is gone.
 */
public final class KingModel {
    private static final float SCALE = 1.35f;
    private static final int ARMOUR = 0xFF9EA8C6, DARK = 0xFF5A6078, CAPE = 0xFFFF6A88;
    private static final float PX = 1 / 16f;

    private KingModel() {}

    /**
     * From his strip's start (the pose's origin) to {@code to}, facing {@code yaw} (degrees); he charges {@code hit} ticks ago
     * (negative before).
     */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f to, float age, float hit, float yaw, int zone, int seed,
                            int light) {
        float rise = BossMesh.ramp(age, 0, 14);
        float gone = BossMesh.ramp(hit, 5, 12);
        if (gone >= 1 || rise <= 0) {
            return;
        }
        // Kneeling (1) to charging (0): he stands in the last ticks before his strip lands
        float stand = BossMesh.ramp(hit, -7, 0);
        float dash = Mth.clamp(hit / 4, 0, 1);
        dash = dash * dash * (3 - 2 * dash);
        Vector3f at = new Vector3f().lerp(to, dash);
        // He rises out of the ground, then sinks into it when gone
        float sink = (1 - rise) * 3.2f + gone * 3.2f;
        Quaternionf turn = new Quaternionf().rotationY(-yaw * Mth.DEG_TO_RAD);
        Pose pose = new Pose(stand, age);
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();
        int eye = Vox.lit(zone, 1);

        place(poseStack, at, turn, sink);
        armour(b, poseStack, pose, zone, eye);
        sword(b, poseStack, pose);
        cape(b, poseStack, pose, seed);
        poseStack.popPose();

        // ---- light: his eyes, the mist he stands in, the wake of his charge
        Vector3f face = new Quaternionf().rotationX(pose.bow).transform(new Vector3f(0, pose.head - pose.chest - .03f, .28f));
        Vector3f eyes = world(at, turn, sink, face.add(0, pose.chest, pose.lean * .4f));
        BossVox.halo(b, root, view, eyes, 1.3f, zone, .4f);
        BossVox.halo(b, root, view, world(at, turn, sink, new Vector3f(0, 1.6f, 0)), 5.5f, zone, .2f * (1 - gone));
        // The wake: ghost-fire where he has passed
        if (hit > 0) {
            for (int k = 0; k < 14; k++) {
                float t = dash * k / 13f;
                float f = (1 - gone) * (.3f + .7f * k / 13f);
                Vector3f p = new Vector3f().lerp(to, t).add(0, .2f, 0);
                b.flame(root, view, p, 1.1f, 1.6f + Mth.sin(k * 1.7f) * .4f, Vox.fireFrame(age, seed + k), Vox.lit(zone, .7f * f));
                BossVox.mote(b, root, new Vector3f(p).add(0, 1.2f + (k % 3) * .4f, 0), .18f, Vox.lit(BossMesh.mix(zone, 0xFFFFFF, .5f), f));
            }
        }
        for (int k = 0; k < 7; k++) {
            float an = k * Mth.TWO_PI / 7 + age * .05f;
            Vector3f p = world(at, turn, sink, new Vector3f(Mth.cos(an) * .45f, .35f + (k % 3) * .25f, Mth.sin(an) * .45f - pose.lean));
            BossVox.puff(b, poseStack, p, .9f + (k % 2) * .35f, an, BossMesh.mix(zone, 0xFFFFFF, .35f), .5f * (1 - gone));
        }
        BossVox.halo(b, root, view, world(at, turn, sink, new Vector3f(0, .5f, -pose.lean)), 3.2f, zone, .45f * (1 - gone));
        b.flush(buffer);
    }

    /** Where his body's parts are: kneeling (stand 0) to charging (stand 1). */
    private record Pose(float stand, float hips, float chest, float head, float bow, float lean, Vector3f grip, Vector3f blade, float age) {
        Pose(float stand, float age) {
            this(stand, Mth.lerp(stand, .62f, 1.0f), Mth.lerp(stand, 1.62f, 2.0f), Mth.lerp(stand, 2.66f, 3.05f), Mth.lerp(stand, .45f, -.12f),
                    Mth.lerp(stand, 0, .35f), new Vector3f(0, Mth.lerp(stand, 1.85f, 1.75f), Mth.lerp(stand, .62f, .78f)),
                    new Vector3f(0, -Mth.cos(stand * Mth.HALF_PI * .96f), Mth.sin(stand * Mth.HALF_PI * .96f)), age);
        }
    }

    private static void place(PoseStack poseStack, Vector3f at, Quaternionf turn, float sink) {
        poseStack.pushPose();
        poseStack.translate(at.x, at.y - sink, at.z);
        poseStack.mulPose(turn);
        poseStack.scale(SCALE, SCALE, SCALE);
    }

    private static Vector3f world(Vector3f at, Quaternionf turn, float sink, Vector3f local) {
        return turn.transform(new Vector3f(local).mul(SCALE)).add(at).sub(0, sink, 0);
    }

    private static void armour(Vox.Batch b, PoseStack poseStack, Pose pose, int zone, int eye) {
        int white = 0xFFFFFFFF;
        // The tassets: three lames, one over the next, over the mist, a belt of gold on them
        poseStack.pushPose();
        poseStack.translate(0, pose.hips, pose.lean * .2f);
        PoseStack.Pose p = poseStack.last();
        for (int k = 0; k < 3; k++) {
            float y = .2f - k * .2f, r = .38f + k * .05f;
            b.box(p, -r, y - .24f, -r * .8f, r, y + .02f, r * .8f, VoxMat.STEEL, PX, k == 2 ? DARK : ARMOUR);
        }
        b.box(p, -.42f, .18f, -.36f, .42f, .27f, .36f, VoxMat.GOLD, PX, white);
        poseStack.popPose();
        // The breastplate, turned to the bow of his body, runes cut in it
        poseStack.pushPose();
        poseStack.translate(0, pose.chest, pose.lean * .4f);
        poseStack.mulPose(new Quaternionf().rotationX(pose.bow));
        p = poseStack.last();
        b.box(p, -.5f, -.62f, -.3f, .5f, .5f, .36f, VoxMat.STEEL, PX, ARMOUR);
        b.box(p, -.42f, .5f, -.26f, .42f, .58f, .3f, VoxMat.STEEL, PX, DARK);
        int lit = Vox.lit(BossMesh.mix(zone, 0xFFFFFF, .25f), .8f);
        BossVox.runes(b, p, -.27f, .38f, .36f, 2, .0625f, 5, 0xFF000000 | BossMesh.mix(zone, 0xFFFFFF, .6f), lit);
        BossVox.runes(b, p, -.27f, .08f, .36f, 2, .0625f, 2, 0xFF000000 | BossMesh.mix(zone, 0xFFFFFF, .6f), lit);
        // The gorget, the helm with its slit and burning eyes, the crown
        b.box(p, -.24f, .58f, -.22f, .24f, .74f, .24f, VoxMat.STEEL, PX, DARK);
        float hc = pose.head - pose.chest;
        b.box(p, -.27f, hc - .26f, -.27f, .27f, hc + .3f, .27f, VoxMat.STEEL, PX, ARMOUR);
        b.box(p, -.22f, hc - .02f, .27f, .22f, hc + .06f, .29f, VoxMat.OBSIDIAN, PX, white);
        for (int side = -1; side <= 1; side += 2) {
            b.box(p, side * .09f - .045f, hc, .275f, side * .09f + .045f, hc + .05f, .3f, VoxMat.LIGHT, PX, 0xFF000000 | eye, eye);
        }
        b.box(p, -.03f, hc - .22f, .27f, .03f, hc - .02f, .3f, VoxMat.STEEL, PX, DARK);
        float cy = hc + .3f;
        b.box(p, -.3f, cy - .04f, -.3f, .3f, cy + .08f, .3f, VoxMat.GOLD, PX, white);
        for (int k = 0; k < 8; k++) {
            float x = k < 3 ? -.24f + k * .24f : k < 5 ? (k == 3 ? -.24f : .24f) : -.24f + (k - 5) * .24f;
            float z = k < 3 ? .24f : k < 5 ? 0 : -.24f;
            poseStack.pushPose();
            poseStack.translate(x, cy + .08f, z);
            BossVox.spike(b, poseStack.last(), .1f, k % 2 == 0 ? .3f : .18f, 3, VoxMat.GOLD, VoxMat.LIGHT, PX);
            poseStack.popPose();
        }
        b.box(p, -.05f, cy - .02f, .3f, .05f, cy + .07f, .34f, VoxMat.TILE_RED, PX, white, 0xFF6070);
        poseStack.popPose();
        // The pauldrons, a spike on each, the arms down to the hands on the grip
        for (int side = -1; side <= 1; side += 2) {
            Vector3f shoulder = new Vector3f(side * .55f, pose.chest + .38f, pose.lean * .45f);
            poseStack.pushPose();
            poseStack.translate(shoulder.x, shoulder.y, shoulder.z);
            poseStack.mulPose(new Quaternionf().rotationZ(-side * .5f));
            PoseStack.Pose q = poseStack.last();
            b.box(q, -.34f, -.34f, -.3f, .34f, .1f, .3f, VoxMat.STEEL, PX, ARMOUR);
            b.box(q, -.36f, -.36f, -.32f, .36f, -.28f, .32f, VoxMat.GOLD, PX, white);
            b.box(q, -.22f, .1f, -.2f, .22f, .2f, .2f, VoxMat.STEEL, PX, ARMOUR);
            poseStack.translate(0, .2f, 0);
            BossVox.spike(b, poseStack.last(), .14f, .4f, 3, VoxMat.GOLD, VoxMat.LIGHT, PX);
            poseStack.popPose();
            Vector3f hand = new Vector3f(pose.grip).add(side * .07f, side * .06f, 0);
            Vector3f elbow = new Vector3f(shoulder).lerp(hand, .5f).add(side * .22f, -.18f, -.12f);
            BossVox.rod(b, poseStack, new Vector3f(shoulder).add(0, -.12f, 0), elbow, .28f, VoxMat.STEEL, PX, ARMOUR);
            BossVox.rod(b, poseStack, elbow, hand, .26f, VoxMat.STEEL, PX, ARMOUR);
            b.box(poseStack.last(), hand.x - .11f, hand.y - .11f, hand.z - .11f, hand.x + .11f, hand.y + .11f, hand.z + .11f, VoxMat.STEEL, PX, DARK);
        }
    }

    /** His greatsword, its point planted while he kneels, levelled as he charges: a long blade, a gold cross, a wrapped grip, a pommel. */
    private static void sword(Vox.Batch b, PoseStack poseStack, Pose pose) {
        Vector3f d = pose.blade;
        Vector3f base = new Vector3f(pose.grip).add(new Vector3f(d).mul(.27f));
        Vector3f x = new Vector3f(1, 0, 0);
        BossVox.rod(b, poseStack, base, new Vector3f(d).mul(1.95f).add(base), .26f, .07f, x, VoxMat.STEEL, PX, 0xFFFFFFFF, 0xFFFFFF);
        BossVox.rod(b, poseStack, new Vector3f(d).mul(1.95f).add(base), new Vector3f(d).mul(2.2f).add(base), .14f, .06f, x, VoxMat.STEEL, PX, 0xFFFFFFFF, 0xFFFFFF);
        BossVox.rod(b, poseStack, new Vector3f(d).mul(.1f).add(base), new Vector3f(d).mul(1.7f).add(base), .06f, .08f, x, VoxMat.STEEL, PX, 0xFFC8D0E0, 0xFFFFFF);
        Vector3f cross = new Vector3f(pose.grip).add(new Vector3f(d).mul(.22f));
        Vector3f across = new Vector3f(x).sub(new Vector3f(d).mul(x.dot(d))).normalize();
        BossVox.rod(b, poseStack, new Vector3f(across).mul(-.6f).add(cross), new Vector3f(across).mul(.6f).add(cross), .1f, .12f, d, VoxMat.GOLD, PX, 0xFFFFFFFF,
                0xFFFFFF);
        BossVox.rod(b, poseStack, new Vector3f(pose.grip).add(new Vector3f(d).mul(-.45f)), new Vector3f(pose.grip).add(new Vector3f(d).mul(.2f)), .1f, VoxMat.CLOTH, PX,
                0xFF8A7890);
        Vector3f pommel = new Vector3f(pose.grip).add(new Vector3f(d).mul(-.5f));
        b.box(poseStack.last(), pommel.x - .08f, pommel.y - .08f, pommel.z - .08f, pommel.x + .08f, pommel.y + .08f, pommel.z + .08f, VoxMat.GOLD, PX, 0xFFFFFFFF);
    }

    /** His cape, from the shoulders, in strips: pooled behind him while he kneels, streaming back as he charges. */
    private static void cape(Vox.Batch b, PoseStack poseStack, Pose pose, int seed) {
        int cols = 8, rows = 10;
        Vector3f top = new Vector3f(0, pose.chest + .42f, pose.lean * .45f - .32f);
        Vector3f fall = new Vector3f(0, -1, -.25f).lerp(new Vector3f(0, -.35f, -1), pose.stand).normalize();
        float len = Mth.lerp(pose.stand, 2.1f, 2.4f);
        Vector3f x = new Vector3f(1, 0, 0);
        for (int j = 0; j < cols; j++) {
            float u = (j + .5f) / cols - .5f;
            Vector3f prev = null;
            for (int i = 0; i <= rows; i++) {
                float v = (float) i / rows;
                float width = Mth.lerp(v, .95f, 1.5f);
                float wave = Mth.sin(v * 5 - pose.age * (.3f + pose.stand * .6f) + u * 2 + seed) * .14f * v;
                Vector3f at = new Vector3f(top).add(new Vector3f(fall).mul(v * len)).add(u * width, 0, 0);
                // Bellied out at the back, pooling on the ground while he kneels
                at.add(0, wave * pose.stand, -Math.abs(u) * .1f + wave * (1 - pose.stand) - .15f * Mth.sin(v * Mth.PI));
                if (at.y < .02f) {
                    at.z -= (.02f - at.y) * .8f;
                    at.y = .02f;
                }
                if (prev != null) {
                    int c = BossMesh.blend(CAPE, 0xFF401018, v * .6f);
                    BossVox.rod(b, poseStack, prev, at, width / cols + .01f, .06f, x, VoxMat.CLOTH, PX, c, 0xFFFFFF);
                }
                prev = at;
            }
        }
    }
}
