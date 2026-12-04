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
 * Reaper's Scythe, in blocks: the Reaper itself rises high over the caster, a stack of black robe in steps, its hem in
 * tatters, a square hood with a skeleton's skull in its shadow, eyes burning. Its bony hands grip a great scythe: a dark
 * haft bound in gold, a little skull at its collar, a long blade of steel built in steps, runes down its flat and light
 * along its edge. It reaps round the caster twice, half a turn in front, then half a turn behind, its jaw falling open,
 * a sheet of light blocks trailing the blade; then it sinks into smoke.
 */
public final class ScytheModel {
    /** Ticks each half-turn takes. */
    private static final float REAP = 6;
    // The scythe in the Reaper's own space (it faces +Z): the haft's top and its collar, the blade's tip
    private static final Vector3f TOP = new Vector3f(-1.3f, 10.6f, -.9f), COLLAR = new Vector3f(.7f, 2.0f, 4.5f), TIP = new Vector3f(-6.2f, 1.5f, 5.4f);
    private static final Vector3f HEAD = new Vector3f(0, 11.55f, .1f);
    /** How high over the caster the Reaper floats (its hem clear of the camera), its scythe reaching down to the ground. */
    private static final float LIFT = 3;
    private static final int BLADE = 16;
    private static final float PX = 1 / 8f;

    private ScytheModel() {}

    /** The Reaper's turn (radians, from the caster's facing round to its left) at {@code hit} ticks after the first reap. */
    private static float angle(float hit, int sweep) {
        if (hit < 0) {
            return Mth.PI * .5f + .35f * BossMesh.ramp(hit, -20, 0);
        }
        if (hit < REAP) {
            return Mth.PI * .5f + .35f - (Mth.PI + .35f) * ease(hit / REAP);
        }
        if (hit < sweep) {
            return -Mth.PI * .5f;
        }
        return -Mth.PI * .5f - Mth.PI * ease(Math.min(1, (hit - sweep) / REAP));
    }

    private static float ease(float t) {
        return t * t * (3 - 2 * t);
    }

    /** Round the caster (the pose's origin), facing {@code yaw} (degrees); {@code hit} ticks since the first reap; reaching {@code radius}. */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float hit, float yaw, float radius, int sweep, int zone,
                            int seed, int light) {
        float appear = BossMesh.ramp(age, 0, 16);
        float gone = BossMesh.ramp(hit, sweep + REAP + 6, sweep + REAP + 18);
        float size = (1 - (1 - appear) * (1 - appear)) * (1 - gone * gone);
        if (size < .02f) {
            return;
        }
        float face = -yaw * Mth.DEG_TO_RAD;
        float a = angle(hit, sweep);
        float reaping = Math.max(hit >= 0 && hit < REAP ? Mth.sin(hit / REAP * Mth.PI) : 0, hit >= sweep && hit < sweep + REAP ? Mth.sin((hit - sweep) / REAP * Mth.PI) : 0);
        float bob = Mth.sin(age * .12f) * .2f;
        float wind = .4f + reaping * 1.6f;
        float jaw = .1f + .4f * reaping + .05f * Mth.sin(age * .5f);
        Quaternionf turn = new Quaternionf().rotationY(face + a);
        float k = radius / 9f * size;
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();
        int eyes = Vox.lit(zone, .9f + .1f * Mth.sin(age * .9f));

        poseStack.pushPose();
        poseStack.mulPose(turn);
        poseStack.translate(0, bob, 0);
        poseStack.scale(k, k, k);
        reaper(b, poseStack, age, wind, jaw, eyes, seed);
        scythe(b, poseStack, zone, reaping);
        poseStack.popPose();

        // ---- light: the haze round its eyes and round it
        Vector3f head = world(new Vector3f(HEAD).add(0, -.05f, .5f), turn, k, bob);
        BossVox.halo(b, root, view, head, 2.2f * k, zone, .35f);
        BossVox.halo(b, root, view, world(new Vector3f(0, 5.5f + LIFT, 0), turn, k, bob), 12 * k, zone, .1f);
        // The sheet of light the blade leaves as it reaps: the ground it has just swept, in slabs of light
        if (reaping > .01f) {
            float now = face + a;
            int n = 20;
            for (int i = 0; i < n; i++) {
                float t0 = (float) i / n, t1 = (float) (i + 1) / n;
                float w0 = now + .9f * t0 - .45f, w1 = now + .9f * t1 - .45f;
                float chord = radius * .95f * (w1 - w0) * .5f + .05f;
                poseStack.pushPose();
                poseStack.mulPose(new Quaternionf().rotationY((w0 + w1) * .5f));
                b.glowBox(poseStack.last(), -chord, 1.5f, radius * .25f, chord, 1.62f, radius * .95f, VoxMat.LIGHT, .5f,
                        Vox.lit(zone, reaping * (1 - (t0 + t1) * .5f) * .7f));
                poseStack.popPose();
            }
        }
        // Smoke where it rose and where it sinks, wisps under its hem
        float puff = Math.max(1 - appear, gone);
        for (int i = 0; i < 10; i++) {
            float an = i * Mth.TWO_PI / 10 + age * .02f;
            float r = 1.6f + BossMesh.hash(seed + i) * 1.2f;
            float y = 2.4f + LIFT + (age * .04f + BossMesh.hash(seed + i * 5) * 3) % 3;
            BossVox.puff(b, poseStack, new Vector3f(Mth.cos(an) * r, y, Mth.sin(an) * r), (1.1f + puff * 2) * (.7f + .5f * BossMesh.hash(seed + i * 3)), an, 0x1A1024,
                    (.35f + puff * .5f) * Math.max(size, puff));
        }
        b.flush(buffer);
    }

    /** The Reaper in its own space: its robe in steps and tatters, the hood, the skull, the sleeves and bony hands. */
    private static void reaper(Vox.Batch b, PoseStack poseStack, float age, float wind, float jaw, int eyes, int seed) {
        PoseStack.Pose p = poseStack.last();
        int white = 0xFFFFFFFF;
        float top = 7.7f + LIFT, bottom = 3.0f + LIFT;
        int layers = 6;
        float step = (top - bottom) / layers;
        // The robe: wider and wider toward the hem, the lower layers blown back by the wind of its reaping
        for (int i = 0; i < layers; i++) {
            float y1 = top - i * step, y0 = y1 - step - .02f;
            float hw = .85f + 1.25f * (i + .5f) / layers, hz = hw * .78f;
            float back = -wind * .12f * i * i / layers;
            b.box(p, -hw, y0, -hz + back, hw, y1, hz + back, VoxMat.CLOTH, PX, white);
        }
        // Its hem in tatters: strips of cloth hanging and flapping
        float hw = 2.1f, hz = hw * .78f, back = -wind * .12f * (layers - 1) * (layers - 1) / layers;
        for (int side = 0; side < 4; side++) {
            for (int s = 0; s < 5; s++) {
                float along = -1 + (s + .5f) * 2 / 5f;
                float len = .4f + 1.3f * BossMesh.hash(seed + side * 11 + s * 3);
                float flap = (wind * .25f + .1f) * Mth.sin(age * .25f + side * 2 + s * 1.3f);
                poseStack.pushPose();
                poseStack.translate(0, bottom, back);
                poseStack.mulPose(new Quaternionf().rotationY(side * Mth.HALF_PI));
                float edge = side % 2 == 0 ? hz : hw, span = side % 2 == 0 ? hw : hz;
                poseStack.translate(along * span, 0, edge - .12f);
                poseStack.mulPose(new Quaternionf().rotationX(flap));
                b.box(poseStack.last(), -span / 5.5f, -len, -.12f, span / 5.5f, .02f, .12f, VoxMat.CLOTH, PX, white);
                poseStack.popPose();
            }
        }
        // The mantle over its shoulders
        b.box(p, -1.38f, top - 1.15f, -1.0f, 1.38f, top - .25f, 1.0f, VoxMat.CLOTH, PX, 0xFFE8E0F0);
        // The hood: back, sides, top and a peak falling back; darkness inside
        float hy0 = top - .1f, hy1 = top + 1.85f;
        b.box(p, -.82f, hy0, -.82f, .82f, hy1, -.52f, VoxMat.CLOTH, PX, 0xFFF0E8F8);
        b.box(p, -.82f, hy0, -.52f, -.6f, hy1 - .1f, .68f, VoxMat.CLOTH, PX, 0xFFF0E8F8);
        b.box(p, .6f, hy0, -.52f, .82f, hy1 - .1f, .68f, VoxMat.CLOTH, PX, 0xFFF0E8F8);
        b.box(p, -.82f, hy1 - .3f, -.52f, .82f, hy1, .72f, VoxMat.CLOTH, PX, 0xFFF0E8F8);
        b.box(p, -.3f, hy1 - .1f, -1.05f, .3f, hy1 + .25f, -.55f, VoxMat.CLOTH, PX, 0xFFF0E8F8);
        b.box(p, -.6f, hy0, -.52f, .6f, hy1 - .3f, -.38f, VoxMat.OBSIDIAN, PX, 0xFF606060);
        // The skull in its shadow
        poseStack.pushPose();
        poseStack.translate(HEAD.x, HEAD.y - .72f, HEAD.z - .2f);
        poseStack.mulPose(new Quaternionf().rotationX(.15f));
        poseStack.scale(.95f, .95f, .95f);
        BossVox.skull(b, poseStack, jaw, eyes);
        poseStack.popPose();
        // The sleeves, flaring at their cuffs, and the bony hands on the haft
        Vector3f gripR = grip(.3f), gripL = grip(.52f);
        sleeve(b, poseStack, new Vector3f(-1.0f, 7.3f + LIFT, .1f), new Vector3f(-1.5f, 6.3f + LIFT, .4f), gripR);
        sleeve(b, poseStack, new Vector3f(1.0f, 7.3f + LIFT, .1f), new Vector3f(1.45f, 5.6f + LIFT, 1.0f), gripL);
        Vector3f along = new Vector3f(COLLAR).sub(TOP).normalize();
        for (Vector3f g : new Vector3f[] {gripR, gripL}) {
            BossVox.rod(b, poseStack, new Vector3f(along).mul(-.22f).add(g), new Vector3f(along).mul(.22f).add(g), .4f, VoxMat.BONE, PX / 2, white);
            Vector3f knuckles = new Vector3f(BossMesh.across(along)).mul(.2f).add(g);
            BossVox.rod(b, poseStack, new Vector3f(along).mul(-.2f).add(knuckles), new Vector3f(along).mul(.2f).add(knuckles), .16f, VoxMat.BONE, PX / 2, 0xFFE0D8C8);
        }
    }

    /** The scythe: its haft bound in gold, a spike at its pommel, a skull at its collar, the blade in steps, runes and light on it. */
    private static void scythe(Vox.Batch b, PoseStack poseStack, int zone, float reaping) {
        int white = 0xFFFFFFFF;
        Vector3f[] haft = haft();
        for (int i = 0; i + 1 < haft.length; i++) {
            BossVox.rod(b, poseStack, haft[i], new Vector3f(haft[i + 1]).lerp(haft[i], -.08f), .26f, VoxMat.WOOD, PX / 2, 0xFF5A4A62);
        }
        Vector3f along = new Vector3f(COLLAR).sub(TOP).normalize();
        for (float t : new float[] {.04f, .16f, .42f, .66f, .9f}) {
            Vector3f at = point(haft, t);
            BossVox.rod(b, poseStack, new Vector3f(along).mul(-.1f).add(at), new Vector3f(along).mul(.1f).add(at), .38f, VoxMat.GOLD, PX / 2, white);
        }
        // The pommel's spike, the collar's socket and its skull
        poseStack.pushPose();
        poseStack.translate(TOP.x, TOP.y, TOP.z);
        poseStack.mulPose(new Quaternionf().rotationTo(0, 1, 0, -along.x, -along.y, -along.z));
        BossVox.spike(b, poseStack.last(), .36f, .9f, 4, VoxMat.GOLD, VoxMat.LIGHT, PX / 2);
        poseStack.popPose();
        BossVox.rod(b, poseStack, new Vector3f(along).mul(-.45f).add(COLLAR), new Vector3f(along).mul(.2f).add(COLLAR), .52f, VoxMat.GOLD, PX / 2, white);
        poseStack.pushPose();
        poseStack.translate(COLLAR.x - .1f, COLLAR.y + .3f, COLLAR.z + .1f);
        poseStack.mulPose(new Quaternionf().rotationY(-.6f));
        poseStack.scale(.42f, .42f, .42f);
        BossVox.skull(b, poseStack, .2f, Vox.lit(zone, .8f));
        poseStack.popPose();
        // The blade: steel in steps from the collar out to its tip, its edge burning, runes down its flat
        Vector3f[] blade = blade();
        int edge = Vox.lit(BossMesh.mix(zone, 0xFFFFFF, .4f), .7f + .3f * reaping);
        int rune = Vox.lit(zone, .7f + .3f * reaping);
        for (int i = 0; i + 1 < BLADE; i++) {
            float t = (float) i / (BLADE - 1);
            float width = .62f * (float) Math.pow(1 - t, .7f) * (.75f + .5f * Mth.sin(Mth.PI * Math.min(1, t * 1.6f))) + .06f;
            float thick = .1f * (1 - t) + .04f;
            Vector3f tan = new Vector3f(blade[i + 1]).sub(blade[i]).normalize();
            Vector3f s = new Vector3f(0, 0, -1);
            s.sub(new Vector3f(tan).mul(s.dot(tan))).normalize();
            Vector3f a0 = new Vector3f(blade[i]).add(new Vector3f(s).mul(width * .4f)).sub(new Vector3f(tan).mul(.04f));
            Vector3f a1 = new Vector3f(blade[i + 1]).add(new Vector3f(s).mul(width * .4f)).add(new Vector3f(tan).mul(.04f));
            BossVox.rod(b, poseStack, a0, a1, width, thick, s, VoxMat.STEEL, PX / 2, white, 0xFFFFFF);
            Vector3f e0 = new Vector3f(blade[i]).add(new Vector3f(s).mul(width * .92f)), e1 = new Vector3f(blade[i + 1]).add(new Vector3f(s).mul(width * .92f));
            BossVox.rod(b, poseStack, e0, e1, .1f, thick + .02f, s, VoxMat.LIGHT, PX / 2, 0xFF000000 | edge, edge);
            if (i > 0 && i < BLADE - 4) {
                for (int row = 1; row < 3; row++) {
                    if (BossVox.rune(i / 3, i % 3, row)) {
                        Vector3f at = new Vector3f(blade[i]).lerp(blade[i + 1], .5f).add(new Vector3f(s).mul(width * (.2f + row * .14f)));
                        BossVox.rod(b, poseStack, at, new Vector3f(tan).mul(.16f).add(at), .1f, thick + .03f, s, VoxMat.LIGHT, PX / 2, 0xFF000000 | rune, rune);
                    }
                }
            }
        }
    }

    private static Vector3f world(Vector3f local, Quaternionf turn, float k, float bob) {
        return turn.transform(new Vector3f(local).mul(k).add(0, bob, 0));
    }

    private static Vector3f[] haft() {
        Vector3f mid = new Vector3f(TOP).lerp(COLLAR, .5f).add(.35f, .3f, 0);
        return Sculpt.curve(TOP, mid, COLLAR, 6);
    }

    private static Vector3f point(Vector3f[] pts, float t) {
        float f = t * (pts.length - 1);
        int i = Math.min(pts.length - 2, (int) f);
        return new Vector3f(pts[i]).lerp(pts[i + 1], f - i);
    }

    private static Vector3f grip(float t) {
        return point(haft(), t);
    }

    private static Vector3f[] blade() {
        Vector3f c1 = new Vector3f(COLLAR).add(-2.4f, .25f, .9f), c2 = new Vector3f(TIP).add(2.2f, .05f, 1.3f);
        return Sculpt.bezier(new Vector3f(COLLAR).add(-.1f, 0, 0), c1, c2, TIP, BLADE);
    }

    /** A sleeve from the shoulder by the elbow to the wrist (just short of the grip), its cuff flaring. */
    private static void sleeve(Vox.Batch b, PoseStack poseStack, Vector3f shoulder, Vector3f elbow, Vector3f grip) {
        Vector3f wrist = new Vector3f(grip).lerp(elbow, .22f);
        BossVox.rod(b, poseStack, shoulder, elbow, .72f, VoxMat.CLOTH, PX, 0xFFFFFFFF);
        BossVox.rod(b, poseStack, elbow, wrist, .64f, VoxMat.CLOTH, PX, 0xFFE0D8E8);
        Vector3f d = new Vector3f(wrist).sub(elbow).normalize();
        BossVox.rod(b, poseStack, new Vector3f(d).mul(-.4f).add(wrist), new Vector3f(d).mul(.05f).add(wrist), 1.0f, VoxMat.CLOTH, PX, 0xFFC8C0D0);
    }
}
