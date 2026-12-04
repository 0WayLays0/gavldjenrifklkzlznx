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

import java.util.Map;

/**
 * Toppling Columns, in blocks: a square column of an old temple, like a pillar of quartz, rises out of the ground at the
 * head of its strip, as tall as the strip is long: a stepped plinth, a shaft of veined marble built of fluted drums, a
 * capital with its scrolls, a slab on top. Cracks of light open in it; it leans, and topples down the strip, crashing
 * along it; its drums break apart, marble flies, dust rolls out in cubes, and the ruins sink back into the ground.
 */
public final class ColumnModel {
    /** Ticks it takes to fall, ending as its strip's warning runs out. */
    private static final float FALL = 14;
    private static final int DRUMS = 7, FLUTES = 3;
    /** A scroll of the capital, curling in on itself. */
    private static final VoxShape SCROLL = VoxShape.art(new String[] {
            ".XXXX..",
            "X....X.",
            "X.XX..X",
            "X.X.X.X",
            "X..XX.X",
            ".X....X",
            "..XXXX.",
    }, Map.of('X', VoxMat.MARBLE_TRIM), 2, true);

    private ColumnModel() {}

    /**
     * Standing at the head of its strip (the pose's origin), falling toward {@code to}; it lands {@code hit} ticks ago
     * (negative before); {@code width} its strip's width.
     */
    public static void draw(PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, Vector3f to, float age, float hit, float width, int zone, int seed,
                            int light) {
        float rise = BossMesh.ramp(age, 0, 16);
        float sink = BossMesh.ramp(hit, 14, 30);
        if (sink >= 1) {
            return;
        }
        Vector3f along = new Vector3f(to.x, 0, to.z);
        float length = along.length();
        along.normalize();
        float height = length * .97f;
        float r = width * .45f;
        // Leaning, then falling ever faster; a bounce as it lands
        float t = Mth.clamp((hit + FALL) / FALL, 0, 1);
        float lean = hit < -FALL ? BossMesh.ramp(hit, -FALL - 12, -FALL) * .05f : 0;
        float tilt = Math.max(lean, Mth.HALF_PI * t * t);
        if (hit > 0 && hit < 6) {
            tilt -= Mth.sin(hit / 6 * Mth.PI) * .04f;
        }
        float yawRad = (float) Math.atan2(along.x, along.z);
        float crack = BossMesh.ramp(hit, -FALL - 20, -FALL) * (1 - sink);
        float broken = BossMesh.ramp(hit, 0, 10);
        float dropY = (rise - 1) * height - sink * r * 2.5f;
        Vox.Batch b = new Vox.Batch(light);
        PoseStack.Pose root = poseStack.last();

        poseStack.pushPose();
        poseStack.translate(0, dropY, 0);
        poseStack.mulPose(new Quaternionf().rotationY(yawRad));
        // The plinth stays; the rest falls about its front edge
        b.box(poseStack.last(), -r * 1.45f, 0, -r * 1.45f, r * 1.45f, .5f, r * 1.45f, VoxMat.MARBLE, r / 6, 0xFFD8D2CA);
        poseStack.translate(0, .5f, r * 1.2f);
        poseStack.mulPose(new Quaternionf().rotationX(tilt));
        poseStack.translate(0, 0, -r * 1.2f);
        column(b, poseStack, height - .5f, r, broken, crack * (.6f + .4f * Mth.sin(age * .6f)), zone, seed);
        poseStack.popPose();

        // ---- where it lands: marble flung up, dust rolling out down the strip, a flash
        if (hit >= 0) {
            float f = 1 - BossMesh.ramp(hit, 0, 26);
            Vector3f side = new Vector3f(along.z, 0, -along.x);
            for (int k = 0; k < 14; k++) {
                float s = (k + .5f) / 14f;
                Vector3f p = new Vector3f(along).mul(s * length).add(0, .6f + BossMesh.hash(seed + k) * 1.2f + hit * .03f, 0);
                p.add(new Vector3f(side).mul((BossMesh.hash(seed + k * 3) - .5f) * width * 1.6f));
                BossVox.puff(b, poseStack, p, (1.4f + hit * .06f) * (.7f + .5f * BossMesh.hash(seed + k * 5)), k + hit * .02f, 0xD8D0C4, .55f * f);
            }
            for (int k = 0; k < 4; k++) {
                Vector3f p = new Vector3f(along).mul((k + .5f) / 4f * length);
                BossVox.chunks(b, poseStack, p, 5, .3f, hit, seed + k * 13, VoxMat.MARBLE, r * .45f);
            }
            if (hit < 8) {
                for (int k = 0; k < 6; k++) {
                    Vector3f p = new Vector3f(along).mul((k + .5f) / 6f * length).add(0, .4f, 0);
                    BossVox.halo(b, root, view, p, 4 + hit, zone, (1 - hit / 8) * .6f);
                }
            }
        }
        b.flush(buffer);
    }

    /** Where drum {@code d} goes once broken apart: rolled aside, tumbled, a little apart from the next. */
    private static void drum(PoseStack poseStack, int d, float broken, float r, float y0, float y1, int seed) {
        if (broken <= 0) {
            return;
        }
        float side = (BossMesh.hash(seed + d * 5) - .5f) * 2.4f * r;
        float spin = (BossMesh.hash(seed + d * 9) - .5f) * .7f;
        poseStack.translate(side * broken, d * .18f * broken, -r * .3f * broken);
        float mid = (y0 + y1) * .5f;
        poseStack.translate(0, mid, 0);
        poseStack.mulPose(new Quaternionf().rotationZ(spin * broken).rotateX(spin * .5f * broken));
        poseStack.translate(0, -mid, 0);
    }

    /**
     * The column standing on the origin, {@code height} tall: stepped mouldings, drums of fluted shaft, the capital and
     * its scrolls, the slab; cracks of light {@code crack} open in its drums.
     */
    private static void column(Vox.Batch b, PoseStack poseStack, float height, float r, float broken, float crack, int zone, int seed) {
        int white = 0xFFFFFFFF, shade = 0xFFC8C0B8;
        float px = r / 6;
        PoseStack.Pose p = poseStack.last();
        // The base's mouldings, stepping in
        float[][] steps = {{1.34f, 0, .14f}, {1.2f, .14f, .3f}, {1.1f, .3f, .4f}, {1.02f, .4f, .4f + px * 2}};
        for (float[] st : steps) {
            b.box(p, -r * st[0], st[1], -r * st[0], r * st[0], st[2], r * st[0], VoxMat.MARBLE, px, st[0] > 1.15f ? shade : white);
        }
        // The shaft: drums of fluted marble, narrowing a little toward the top
        float shaft0 = .4f + px * 2, shaft1 = height - 1.6f;
        int glow = Vox.lit(BossMesh.mix(zone, 0xFFFFFF, .3f), crack);
        int seam = 0xFF000000 | BossMesh.mix(0x9A9088, BossMesh.mix(zone, 0xFFFFFF, .55f), Mth.clamp(crack * 1.5f, 0, 1));
        for (int d = 0; d < DRUMS; d++) {
            float y0 = Mth.lerp((float) d / DRUMS, shaft0, shaft1), y1 = Mth.lerp((float) (d + 1) / DRUMS, shaft0, shaft1);
            float rr = r * (1 - .1f * (d + .5f) / DRUMS);
            poseStack.pushPose();
            drum(poseStack, d, broken, r, y0, y1, seed);
            PoseStack.Pose q = poseStack.last();
            float in = rr - px;
            b.box(q, -in, y0 + .02f, -in, in, y1 - .02f, in, VoxMat.MARBLE, px, white);
            // The flutes: ribs standing out of each face, the corners whole
            for (int face = 0; face < 4; face++) {
                poseStack.pushPose();
                poseStack.mulPose(new Quaternionf().rotationY(face * Mth.HALF_PI));
                PoseStack.Pose f = poseStack.last();
                b.box(f, in - px, y0 + .02f, in, rr, y1 - .02f, rr, VoxMat.MARBLE, px, white);
                for (int k = 0; k < FLUTES; k++) {
                    float x = -in + (k + 1) * 2 * in / (FLUTES + 1);
                    b.box(f, x - px * .5f, y0 + .02f, in, x + px * .5f, y1 - .02f, rr, VoxMat.MARBLE, px, white);
                }
                // A crack of light zigzagging down it
                if (crack > .01f && BossMesh.hash(seed + d * 13 + face * 3) < .7f) {
                    float x = (BossMesh.hash(seed + d * 7 + face) - .5f) * in;
                    int n = Math.max(2, (int) ((y1 - y0) / (px * 2)));
                    for (int i = 0; i < n; i++) {
                        float ya = Mth.lerp(i / (float) n, y1 - .02f, y0 + .02f), yb = Mth.lerp((i + 1) / (float) n, y1 - .02f, y0 + .02f);
                        x = Mth.clamp(x + (BossMesh.hash(seed + d * 31 + face * 7 + i) - .5f) * px * 2.4f, -in + px, in - px);
                        b.box(f, x - px * .35f, yb, rr - px * .3f, x + px * .35f, ya, rr + px * .15f, VoxMat.LIGHT, px, seam, glow);
                    }
                }
                poseStack.popPose();
            }
            poseStack.popPose();
        }
        // The capital: a necking ring, the echinus stepping out, the scrolls at its corners, the slab
        poseStack.pushPose();
        drum(poseStack, DRUMS, broken, r, shaft1, height, seed);
        p = poseStack.last();
        b.box(p, -r * .96f, shaft1, -r * .96f, r * .96f, shaft1 + .18f, r * .96f, VoxMat.MARBLE_TRIM, px, shade);
        b.box(p, -r * 1.02f, shaft1 + .18f, -r * 1.02f, r * 1.02f, shaft1 + .6f, r * 1.02f, VoxMat.MARBLE, px, white);
        b.box(p, -r * 1.18f, shaft1 + .6f, -r * 1.18f, r * 1.18f, shaft1 + .95f, r * 1.18f, VoxMat.MARBLE, px, shade);
        for (int side = -1; side <= 1; side += 2) {
            for (int front = -1; front <= 1; front += 2) {
                poseStack.pushPose();
                poseStack.translate(side * r * 1.18f, shaft1 + .78f, front * r * 1.0f);
                poseStack.mulPose(new Quaternionf().rotationY(Mth.HALF_PI));
                b.shape(poseStack.last(), SCROLL, r * .09f, white);
                poseStack.popPose();
            }
        }
        b.box(p, -r * 1.45f, shaft1 + .95f, -r * 1.45f, r * 1.45f, height, r * 1.45f, VoxMat.MARBLE, px, white);
        b.box(p, -r * 1.5f, height - .12f, -r * 1.5f, r * 1.5f, height, r * 1.5f, VoxMat.MARBLE_TRIM, px, white);
        poseStack.popPose();
    }
}
