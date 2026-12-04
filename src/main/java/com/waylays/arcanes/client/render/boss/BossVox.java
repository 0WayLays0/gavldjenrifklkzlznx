package com.waylays.arcanes.client.render.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.vox.Vox;
import com.waylays.arcanes.client.render.vox.VoxMat;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * The pieces Boss Magic's scenery shares, drawn in cubes: motes of light (small glowing cubes), trails, rings and pools
 * of light on the ground, sparks thrown up, flames, chunks of rock flung out.
 */
public final class BossVox {
    private BossVox() {}

    /** A small cube of pure light, {@code size} across, at {@code at}. */
    public static void mote(Vox.Batch b, PoseStack.Pose p, Vector3f at, float size, int rgb) {
        float h = size / 2;
        b.glowBox(p, at.x - h, at.y - h, at.z - h, at.x + h, at.y + h, at.z + h, VoxMat.LIGHT, size / 2, rgb);
    }

    /** A trail of light through {@code path}, {@code width} across at its head (the first point), thinning to its end. */
    public static void trail(Vox.Batch b, PoseStack.Pose p, Vector3f[] path, float width, int rgb, float alpha) {
        for (int i = 0; i + 1 < path.length; i++) {
            float t = (float) i / (path.length - 1);
            b.beam(p, path[i], path[i + 1], width * (1 - t * .8f), 0, Vox.lit(rgb, alpha * (1 - t)));
        }
    }

    /** A ring of light lying on the ground round (x, y, z), {@code radius} out. */
    public static void ring(Vox.Batch b, PoseStack.Pose p, float x, float y, float z, float radius, int rgb, float alpha) {
        ring(b, p, new Vector3f(x, y, z), new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), radius, rgb, alpha);
    }

    /** A ring of light round {@code at} in the plane of {@code u} and {@code v}, {@code radius} out. */
    public static void ring(Vox.Batch b, PoseStack.Pose p, Vector3f at, Vector3f u, Vector3f v, float radius, int rgb, float alpha) {
        if (alpha <= .01f || radius <= .01f) {
            return;
        }
        if (radius < 2.5f) {
            b.ring(p, at, u, v, radius * 2 * 16 / 13.5f, Vox.lit(rgb, alpha));
            return;
        }
        // Wide rings as a line of glowing pixels, as thick however far out
        int n = Mth.clamp((int) (radius * 5), 16, 120);
        float w = Mth.clamp(radius * .035f, .14f, .3f);
        float half = radius * Mth.PI / n + .01f;
        Vector3f nu = new Vector3f(u).normalize(), nv = new Vector3f(v).normalize();
        Vector3f normal = new Vector3f(nu).cross(nv).normalize();
        int lit = Vox.lit(rgb, alpha);
        for (int k = 0; k < n; k++) {
            float a = (k + .5f) * Mth.TWO_PI / n;
            Vector3f out = new Vector3f(nu).mul(Mth.cos(a)).add(new Vector3f(nv).mul(Mth.sin(a)));
            Vector3f along = new Vector3f(normal).cross(out).normalize();
            Vector3f mid = new Vector3f(out).mul(radius).add(at);
            Vector3f c0 = new Vector3f(along).mul(-half).add(mid), c1 = new Vector3f(along).mul(half).add(mid);
            segment(b, p, c0, c1, out, normal, w, lit);
        }
    }

    /** A flat bar of light from {@code a} to {@code to}, {@code w} across along {@code across}, lying in the plane square to {@code normal}. */
    private static void segment(Vox.Batch b, PoseStack.Pose p, Vector3f a, Vector3f to, Vector3f across, Vector3f normal, float w, int rgb) {
        Vector3f h = new Vector3f(across).mul(w / 2), t = new Vector3f(normal).mul(w * .2f);
        Vector3f[] q = {new Vector3f(a).sub(h).sub(t), new Vector3f(to).sub(h).sub(t), new Vector3f(to).add(h).sub(t), new Vector3f(a).add(h).sub(t)};
        b.lightQuad(Vox.BEAM, p, q[0], q[3], q[2], q[1], 0, 0, 1, .25f, rgb);
        b.lightQuad(Vox.BEAM, p, q[3], q[0], q[1], q[2], 0, 0, 1, .25f, rgb);
    }

    /** A stepped pool of light lying on the ground round (x, y, z), {@code radius} out. */
    public static void pool(Vox.Batch b, PoseStack.Pose p, float x, float y, float z, float radius, int rgb, float alpha) {
        if (alpha > .01f && radius > .01f) {
            float r = radius * 2;
            b.lightQuad(Vox.HALO, p, new Vector3f(x - r / 2, y, z + r / 2), new Vector3f(x + r / 2, y, z + r / 2), new Vector3f(x + r / 2, y, z - r / 2),
                    new Vector3f(x - r / 2, y, z - r / 2), 0, 0, 1, 1, Vox.lit(rgb, alpha));
        }
    }

    /** A stepped halo of light facing the camera. */
    public static void halo(Vox.Batch b, PoseStack.Pose p, WaterMesh.View view, Vector3f at, float size, int rgb, float alpha) {
        if (alpha > .01f && size > .01f) {
            b.halo(p, view, at, size, Vox.lit(rgb, alpha));
        }
    }

    /**
     * Sparks thrown up from {@code at}, {@code count} of them, each its own arc on a loop of {@code period} ticks:
     * small glowing cubes, white-hot then {@code rgb} as they cool.
     */
    public static void sparks(Vox.Batch b, PoseStack.Pose p, Vector3f at, int count, float spread, float age, float period, int seed, int rgb, float alpha) {
        for (int k = 0; k < count; k++) {
            float life = (age / period + BossMesh.hash(seed + k * 3)) % 1;
            float a = BossMesh.hash(seed + k * 7) * Mth.TWO_PI;
            float out = spread * (.4f + .6f * BossMesh.hash(seed + k * 11));
            float up = .25f + .25f * BossMesh.hash(seed + k * 13);
            float t = life * period;
            Vector3f pos = new Vector3f(at).add(Mth.cos(a) * out * life, up * t - .025f * t * t, Mth.sin(a) * out * life);
            if (pos.y < at.y - .05f) {
                continue;
            }
            mote(b, p, pos, .14f * (1 - life * .5f), Vox.lit(life < .35f ? 0xFFF0C0 : rgb, alpha * (1 - life)));
        }
    }

    /**
     * Chunks of {@code mat} flung out of (x, y, z) {@code since} ticks ago, {@code count} of them: little cubes
     * tumbling on their arcs and settling.
     */
    public static void chunks(Vox.Batch b, PoseStack poseStack, Vector3f at, int count, float speed, float since, int seed, VoxMat mat, float size) {
        if (since < 0) {
            return;
        }
        for (int k = 0; k < count; k++) {
            float a = BossMesh.hash(seed + k * 5) * Mth.TWO_PI;
            float v = speed * (.5f + .5f * BossMesh.hash(seed + k * 9));
            float up = speed * (.8f + .9f * BossMesh.hash(seed + k * 17));
            float t = Math.min(since, up / .03f);
            float y = up * t - .03f * t * t;
            if (y < 0) {
                y = 0;
            }
            float s = size * (.5f + .5f * BossMesh.hash(seed + k * 23));
            poseStack.pushPose();
            poseStack.translate(at.x + Mth.cos(a) * v * t, at.y + y + s / 2, at.z + Mth.sin(a) * v * t);
            if (y > 0) {
                poseStack.mulPose(new org.joml.Quaternionf().rotationXYZ(t * .3f + k, t * .2f, k * 1.7f));
            }
            b.cube(poseStack.last(), 0, 0, 0, s, mat, s / 4, 0xFFFFFFFF);
            poseStack.popPose();
        }
    }

    /**
     * A chain from {@code a} to {@code to}: open links {@code link} long, each turned a quarter from the last, like
     * Minecraft's chain, of {@code mat}.
     */
    public static void chain(Vox.Batch b, PoseStack poseStack, Vector3f a, Vector3f to, float link, VoxMat mat) {
        Vector3f dir = new Vector3f(to).sub(a);
        float len = dir.length();
        if (len < 1e-3f) {
            return;
        }
        dir.div(len);
        int n = Math.max(1, Math.round(len / (link * .8f)));
        org.joml.Quaternionf base = new org.joml.Quaternionf().rotationTo(0, 1, 0, dir.x, dir.y, dir.z);
        float w = link * .5f, t = link * .14f;
        for (int i = 0; i < n; i++) {
            Vector3f at = new Vector3f(dir).mul(len * (i + .5f) / n).add(a);
            poseStack.pushPose();
            poseStack.translate(at.x, at.y, at.z);
            poseStack.mulPose(new org.joml.Quaternionf(base).rotateY(i % 2 == 0 ? 0 : Mth.HALF_PI));
            PoseStack.Pose p = poseStack.last();
            float h = link / 2;
            b.box(p, -w / 2, -h, -t / 2, -w / 2 + t, h, t / 2, mat, t / 2, 0xFFFFFFFF);
            b.box(p, w / 2 - t, -h, -t / 2, w / 2, h, t / 2, mat, t / 2, 0xFFFFFFFF);
            b.box(p, -w / 2 + t, h - t, -t / 2, w / 2 - t, h, t / 2, mat, t / 2, 0xFFFFFFFF);
            b.box(p, -w / 2 + t, -h, -t / 2, w / 2 - t, -h + t, t / 2, mat, t / 2, 0xFFFFFFFF);
            poseStack.popPose();
        }
    }

    /** Runes of three by four pixels, as the tall and the short strokes of a forgotten script. */
    private static final String[] RUNES = {"X.X.X..X.X.X", "XXXX..XX.X..", ".X.XXX.X.X.X", "X..XX.X.XX..", "XXX..X.X.X..", "X.XXXXX.XX.X", ".XXX...X...X",
            "X..X..X.XXXX"};

    /** Whether pixel (col, row) of rune {@code k} is cut (row 0 its top, of 4; col of 3). */
    public static boolean rune(int k, int col, int row) {
        String r = RUNES[Math.floorMod(k, RUNES.length)];
        int i = row * 3 + col;
        return col >= 0 && col < 3 && row >= 0 && row < 4 && r.charAt(i) == 'X';
    }

    /**
     * A line of {@code count} runes cut in the plane z = {@code z} facing +Z, their top left corner at (x, y), each pixel
     * {@code cell} across and standing {@code cell / 2} out of it: tinted {@code argb}, glowing {@code glowRgb}.
     */
    public static void runes(Vox.Batch b, PoseStack.Pose p, float x, float y, float z, int count, float cell, int seed, int argb, int glowRgb) {
        for (int k = 0; k < count; k++) {
            for (int row = 0; row < 4; row++) {
                for (int col = 0; col < 3; col++) {
                    if (rune(seed + k, col, row)) {
                        float x0 = x + (k * 4 + col) * cell, y1 = y - row * cell;
                        b.box(p, x0, y1 - cell, z, x0 + cell, y1, z + cell / 2, VoxMat.LIGHT, cell, argb, glowRgb);
                    }
                }
            }
        }
    }

    /**
     * Cracks burst open in the ground round (0, y, 0): {@code count} jagged lines of light running out {@code reach},
     * dark at their lips, glowing {@code rgb} down their middle.
     */
    public static void cracks(Vox.Batch b, PoseStack poseStack, float y, int count, float reach, float width, int seed, int rgb, float alpha) {
        if (alpha <= .01f || reach <= .05f) {
            return;
        }
        int glow = Vox.lit(rgb, alpha);
        for (int k = 0; k < count; k++) {
            float a = (k + BossMesh.hash(seed + k) * .6f) * Mth.TWO_PI / count;
            float x = 0, z = 0, done = 0;
            float len = reach * (.6f + .4f * BossMesh.hash(seed + k * 3));
            int step = 0;
            while (done < len) {
                float seg = Math.min(len - done, .7f + .5f * BossMesh.hash(seed + k * 7 + step));
                float turn = a + (BossMesh.hash(seed + k * 11 + step * 5) - .5f) * 1.1f;
                float w = width * (1 - .7f * done / len);
                poseStack.pushPose();
                poseStack.translate(x, y, z);
                poseStack.mulPose(new org.joml.Quaternionf().rotationY(-turn));
                PoseStack.Pose p = poseStack.last();
                b.box(p, 0, 0, -w, seg, .05f, w, VoxMat.BLACKSTONE, w, 0xFFFFFFFF);
                b.box(p, 0, .01f, -w * .45f, seg, .07f, w * .45f, VoxMat.LIGHT, w, 0xFF000000 | glow, glow);
                poseStack.popPose();
                x += Mth.cos(turn) * seg;
                z += Mth.sin(turn) * seg;
                done += seg;
                step++;
            }
        }
    }

    /**
     * Dust rolling out from round (0, y, 0) as a ring of cubes {@code radius} out, swelling and rising as {@code t}
     * goes from 0 to 1: see-through, {@code rgb}.
     */
    public static void dust(Vox.Batch b, PoseStack poseStack, float y, int count, float radius, float size, float t, int seed, int rgb, float alpha) {
        if (alpha <= .01f) {
            return;
        }
        for (int k = 0; k < count; k++) {
            float a = (k + BossMesh.hash(seed + k) * .5f) * Mth.TWO_PI / count;
            float r = radius * (.85f + .3f * BossMesh.hash(seed + k * 3));
            float s = size * (.6f + .5f * BossMesh.hash(seed + k * 5)) * (.6f + .7f * t);
            float lift = (.2f + .5f * BossMesh.hash(seed + k * 7)) * t * size;
            puff(b, poseStack, new Vector3f(Mth.cos(a) * r, y + s / 2 + lift, Mth.sin(a) * r), s, a + t, rgb, alpha * (1 - t * .6f));
        }
    }

    /** A puff of dust or smoke: a see-through cube {@code size} across centred on {@code at}, turned {@code spin} about Y. */
    public static void puff(Vox.Batch b, PoseStack poseStack, Vector3f at, float size, float spin, int rgb, float alpha) {
        if (alpha <= .01f) {
            return;
        }
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        poseStack.mulPose(new org.joml.Quaternionf().rotationY(spin));
        b.cube(poseStack.last(), 0, 0, 0, size, VoxMat.WHITE, size / 4, Vox.argb(rgb, alpha));
        poseStack.popPose();
    }

    /** A spike of {@code mat} stepped down to a point, from its base round (0, 0, 0) along +Y, {@code w} across, {@code h} tall. */
    public static void spike(Vox.Batch b, PoseStack.Pose p, float w, float h, int steps, VoxMat mat, VoxMat tip, float px) {
        for (int i = 0; i < steps; i++) {
            float hw = w / 2 * (1 - i / (float) steps);
            float y0 = h * i / steps, y1 = h * (i + 1) / steps;
            b.box(p, -hw, y0, -hw, hw, y1, hw, i == steps - 1 && tip != null ? tip : mat, px, 0xFFFFFFFF);
        }
    }

    /**
     * A bar of {@code mat} from {@code a} to {@code to}, {@code w} across along {@code across} (any direction square to
     * it if null) and {@code d} deep.
     */
    public static void rod(Vox.Batch b, PoseStack poseStack, Vector3f a, Vector3f to, float w, float d, Vector3f across, VoxMat mat, float px, int argb, int glowRgb) {
        Vector3f y = new Vector3f(to).sub(a);
        float len = y.length();
        if (len < 1e-4f) {
            return;
        }
        y.div(len);
        Vector3f x = across == null ? BossMesh.across(y) : new Vector3f(across).sub(new Vector3f(y).mul(across.dot(y)));
        if (x.lengthSquared() < 1e-6f) {
            x = BossMesh.across(y);
        }
        x.normalize();
        poseStack.pushPose();
        poseStack.translate(a.x, a.y, a.z);
        poseStack.mulPose(new org.joml.Matrix3f(x, y, new Vector3f(x).cross(y).normalize()).getNormalizedRotation(new org.joml.Quaternionf()));
        b.box(poseStack.last(), -w / 2, 0, -d / 2, w / 2, len, d / 2, mat, px, argb, glowRgb);
        poseStack.popPose();
    }

    public static void rod(Vox.Batch b, PoseStack poseStack, Vector3f a, Vector3f to, float w, VoxMat mat, float px, int argb) {
        rod(b, poseStack, a, to, w, w, null, mat, px, argb, argb & 0xFFFFFF);
    }

    /**
     * A skull of bone like a skeleton's head, a unit across, its chin at (0, 0, 0), facing +Z: dark sockets with eyes
     * burning {@code eyes} in them, its jaw hanging {@code jaw} radians open.
     */
    public static void skull(Vox.Batch b, PoseStack poseStack, float jaw, int eyes) {
        PoseStack.Pose p = poseStack.last();
        float px = 1 / 8f;
        int white = 0xFFFFFFFF;
        b.box(p, -.5f, .25f, -.5f, .5f, 1.0f, .5f, VoxMat.BONE, px, white);
        b.box(p, -.375f, .25f, -.375f, .375f, .375f, .5f, VoxMat.BONE, px, 0xFFE0D8C8);
        // The sockets and the eyes in them, the nose
        for (int side = -1; side <= 1; side += 2) {
            float x = side * .22f;
            b.box(p, x - .14f, .5f, .44f, x + .14f, .72f, .505f, VoxMat.OBSIDIAN, px, white);
            b.box(p, x - .07f, .54f, .47f, x + .07f, .66f, .51f, VoxMat.LIGHT, px, 0xFF000000 | eyes, eyes);
        }
        b.box(p, -.06f, .4f, .46f, .06f, .5f, .505f, VoxMat.OBSIDIAN, px, white);
        // Upper teeth, then the jaw on its hinge
        b.box(p, -.3f, .2f, .3f, .3f, .27f, .47f, VoxMat.TEETH, px / 2, white);
        poseStack.pushPose();
        poseStack.translate(0, .25f, -.3f);
        poseStack.mulPose(new org.joml.Quaternionf().rotationX(jaw));
        PoseStack.Pose j = poseStack.last();
        b.box(j, -.36f, -.25f, 0, .36f, 0, .76f, VoxMat.BONE, px, 0xFFE8E0D0);
        b.box(j, -.3f, 0, .58f, .3f, .06f, .75f, VoxMat.TEETH, px / 2, white);
        poseStack.popPose();
    }

    /**
     * A tower of fire {@code h} tall and {@code w} across bursting up from (0, 0, 0): embers stirring as it warms
     * ({@code warn} 0 to 1), the column of pixel flames shooting up ({@code rise}) and dying down ({@code fall}).
     */
    public static void fireTower(Vox.Batch b, PoseStack poseStack, WaterMesh.View view, float h, float w, float warn, float rise, float fall, float age, int seed,
                                 int rgb) {
        PoseStack.Pose p = poseStack.last();
        if (warn > 0 && rise <= 0) {
            sparks(b, p, new Vector3f(), 4, w * .6f, age, 14, seed, rgb, warn);
            return;
        }
        float life = rise * (1 - fall);
        if (life <= .01f) {
            return;
        }
        float top = h * rise * (1 - .5f * fall);
        int hot = BossMesh.mix(rgb, 0xFFD060, .6f);
        b.beam(p, new Vector3f(0, 0, 0), new Vector3f(0, top * .8f, 0), w * .3f * (1 - fall), age * .1f, Vox.lit(hot, .35f * life));
        int n = Math.max(1, (int) (top / (w * .9f)));
        for (int i = 0; i < n; i++) {
            float y = top * i / n;
            float fw = w * (1.8f - .8f * i / n);
            Vector3f at = new Vector3f((BossMesh.hash(seed + i) - .5f) * w * .3f, y, (BossMesh.hash(seed + i * 3) - .5f) * w * .3f);
            // Each flame its colour outside, white-hot gold within
            b.flame(p, view, at, fw, fw * 1.4f, Vox.fireFrame(age, seed + i), Vox.lit(rgb, .85f * life));
            b.flame(p, view, at, fw * .55f, fw * .9f, Vox.fireFrame(age, seed + i + 3), Vox.lit(hot, .7f * life));
        }
        for (int k = 0; k < 5; k++) {
            float t = (age * .05f + BossMesh.hash(seed + k * 7)) % 1;
            float a = BossMesh.hash(seed + k * 5) * Mth.TWO_PI;
            mote(b, p, new Vector3f(Mth.cos(a) * w * .6f, top * (.3f + t), Mth.sin(a) * w * .6f), .16f * (1 - t), Vox.lit(hot, life * (1 - t)));
        }
        // Smoke rolling off its top
        for (int k = 0; k < 3; k++) {
            float t = (age * .03f + k / 3f) % 1;
            puff(b, poseStack, new Vector3f((BossMesh.hash(seed + k * 11) - .5f) * w, top + t * 2.5f, (BossMesh.hash(seed + k * 13) - .5f) * w),
                    w * (.7f + t), age * .02f + k, 0x2A2026, .45f * life * (1 - t));
        }
    }

    /** Pixel flames round a circle of {@code radius} on the ground at height {@code y}. */
    public static void fireRing(Vox.Batch b, PoseStack.Pose p, WaterMesh.View view, float y, float radius, int n, float h, float age, int seed, int rgb,
                                float alpha) {
        if (alpha <= .01f) {
            return;
        }
        for (int k = 0; k < n; k++) {
            float a = k * Mth.TWO_PI / n;
            float hh = h * (.7f + .5f * BossMesh.hash(seed + k));
            b.flame(p, view, new Vector3f(Mth.cos(a) * radius, y, Mth.sin(a) * radius), hh * .8f, hh, Vox.fireFrame(age, seed + k), Vox.lit(rgb, alpha));
        }
    }
}
