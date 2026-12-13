package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.client.render.wind.WindMesh;
import com.waylays.arcanes.entity.aberration.AberrationScene;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.ElementFx.FULL;

/**
 * Aberration's spells, drawn: the real cracking open. Light split into its colours (every line drawn three times, red,
 * green and blue a little apart, white where they meet), the picture breaking into pixels that jitter and slip, and the
 * void beyond, flat black, drawn solid. Shards of pixels in a fan of wings; a tunnel of streaking light; an iridescent
 * pool; a tear with a black core and prismatic edges; eyes in the air round a foe; a stretch of the world drained of
 * colour behind a wall of static; wings of pixels pouring down in columns, then a beam of white; a pillar of rainbow
 * light round a radiant figure, spectra streaming above and below it.
 */
public class AberrationSceneRenderer extends EntityRenderer<AberrationScene> {
    public static final ResourceLocation PIXEL = ArcanesOublies.id("textures/entity/aberration/pixel.png");
    public static final ResourceLocation EYE = ArcanesOublies.id("textures/entity/aberration/eye.png");
    public static final ResourceLocation OIL = ArcanesOublies.id("textures/entity/aberration/oil.png");
    public static final ResourceLocation STATIC = ArcanesOublies.id("textures/entity/aberration/static.png");
    public static final ResourceLocation SPECTRUM = ArcanesOublies.id("textures/entity/aberration/spectrum.png");
    public static final ResourceLocation VOID = ArcanesOublies.id("textures/entity/aberration/void.png");
    private static final int WHITE = 0xFFFFFF, RED = 0xFF3A3A, GREEN = 0x3AFF6A, BLUE = 0x3A6AFF, VIOLET = 0x9A5CFF;

    public AberrationSceneRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(AberrationScene e, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource out, int packedLight) {
        SceneBuffers buffer = SceneBuffers.begin();
        poseStack.pushPose();
        poseStack.translate(0, ElementFx.floorLift(e), 0);
        float age = e.tickCount + partialTicks;
        WaterMesh.View view = WaterViews.of(this.entityRenderDispatcher, e, partialTicks);
        int seed = e.getId() * 67;
        switch (e.getKind()) {
            case CORRIDOR -> corridor(e, poseStack, buffer, view, age, partialTicks, seed);
        }
        buffer.flush(out);
        poseStack.popPose();
        super.render(e, entityYaw, partialTicks, poseStack, out, packedLight);
    }

    // ---------------------------------------------------------------- the pieces

    /** The colour of hue {@code h} (0 to 1, wrapping round), full and bright. */
    static int hue(float h) {
        float x = RenderHelper.rem(h % 1 + 1, 1) * 6;
        int i = (int) x;
        float f = x - i;
        float r, g, b;
        switch (i) {
            case 0 -> { r = 1; g = f; b = 0; }
            case 1 -> { r = 1 - f; g = 1; b = 0; }
            case 2 -> { r = 0; g = 1; b = f; }
            case 3 -> { r = 0; g = 1 - f; b = 1; }
            case 4 -> { r = f; g = 0; b = 1; }
            default -> { r = 1; g = 0; b = 1 - f; }
        }
        return (int) (r * 255) << 16 | (int) (g * 255) << 8 | (int) (b * 255);
    }

    private static Vector3f right(WaterMesh.View view) {
        return new Vector3f(1, 0, 0).rotate(view.camera());
    }

    private static Vector3f up(WaterMesh.View view) {
        return new Vector3f(0, 1, 0).rotate(view.camera());
    }

    /** A solid square pixel of {@code rgb} facing the eye. */
    private static void pixel(MultiBufferSource buffer, PoseStack poseStack, WaterMesh.View view, Vector3f at, float size, float spin, int rgb) {
        if (size > .005f) {
            RitualMesh.billboard(buffer.getBuffer(RenderType.entityCutoutNoCull(PIXEL)), poseStack, view, at, size, spin, -1, BossMesh.argb(rgb, 1), FULL);
        }
    }

    /** A pixel of light. */
    private static void glowPixel(MultiBufferSource buffer, PoseStack poseStack, WaterMesh.View view, Vector3f at, float size, float spin, int rgb, float alpha) {
        if (size > .005f && alpha > .01f) {
            RitualMesh.billboard(BossMesh.light(buffer, PIXEL), poseStack, view, at, size, spin, -1, BossMesh.glow(rgb, alpha), FULL);
        }
    }

    /** A pixel seen through a broken lens: solid, with red, green and blue copies of it slipping off to either side. */
    private static void aberrated(MultiBufferSource buffer, PoseStack poseStack, WaterMesh.View view, Vector3f at, float size, int rgb, float split,
                                  float alpha) {
        pixel(buffer, poseStack, view, at, size * alpha, 0, rgb);
        Vector3f r = right(view).mul(split);
        glowPixel(buffer, poseStack, view, new Vector3f(at).add(r), size, 0, RED, .7f * alpha);
        glowPixel(buffer, poseStack, view, new Vector3f(at).sub(r), size, 0, BLUE, .7f * alpha);
        glowPixel(buffer, poseStack, view, new Vector3f(at).add(0, split * .5f, 0), size * .9f, 0, GREEN, .4f * alpha);
    }

    /** A line of light through {@code pts}, split into its colours: red, green and blue a little apart, white where they meet. */
    private static void prism(MultiBufferSource buffer, PoseStack poseStack, WaterMesh.View view, Vector3f[] pts, float width, float alpha) {
        if (alpha <= .01f || pts.length < 2) {
            return;
        }
        int n = pts.length;
        Vector3f d = new Vector3f(pts[n - 1]).sub(pts[0]);
        Vector3f side = new Vector3f(d).cross(new Vector3f(view.eye()).sub(pts[n / 2]));
        if (side.lengthSquared() < 1.0E-8f) {
            side = right(view);
        }
        side.normalize().mul(width * .7f);
        VertexConsumer c = BossMesh.light(buffer, WindMesh.STREAK);
        int[][] cols = new int[4][n];
        for (int i = 0; i < n; i++) {
            float k = Mth.sin(Mth.PI * i / (n - 1)) * .8f + .2f;
            cols[0][i] = BossMesh.glow(RED, .8f * alpha * k);
            cols[1][i] = BossMesh.glow(GREEN, .8f * alpha * k);
            cols[2][i] = BossMesh.glow(BLUE, .8f * alpha * k);
            cols[3][i] = BossMesh.glow(WHITE, alpha * k);
        }
        Vector3f[] offsets = {new Vector3f(side), new Vector3f(), new Vector3f(side).negate()};
        for (int ch = 0; ch < 3; ch++) {
            Vector3f[] moved = new Vector3f[n];
            for (int i = 0; i < n; i++) {
                moved[i] = new Vector3f(pts[i]).add(offsets[ch]);
            }
            RitualMesh.thread(c, poseStack.last(), view.eye(), moved, width * 2.2f, cols[ch], FULL);
        }
        RitualMesh.thread(c, poseStack.last(), view.eye(), pts, width * .8f, cols[3], FULL);
    }

    /** Cyan, magenta and yellow: the colours a broken lens splits off the edge of a black shard. */
    private static final int[] FRINGE = {0x00E5FF, 0xFF2BD6, 0xFFE600};

    /**
     * A shard of black glass, a triangle from {@code a} and {@code b} to its point {@code tip}, drawn solid, its edges
     * split into colours behind it (cyan, magenta and yellow slipping off it, {@code split} apart, as through a broken
     * lens): the void's own splinters.
     */

    /** A solid triangle (a quad with its last corner doubled), lit as if facing up. */
    private static void tri(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f d, int argb) {
        Vector3f up = new Vector3f(0, 1, 0);
        WaterMesh.put(c, p, a, 0, 1, argb, FULL, up);
        WaterMesh.put(c, p, b, 1, 1, argb, FULL, up);
        WaterMesh.put(c, p, d, .5f, 0, argb, FULL, up);
        WaterMesh.put(c, p, d, .5f, 0, argb, FULL, up);
    }

    /**
     * A black sun bursting: a solid black disc {@code radius} across facing the eye at {@code at}, black shards breaking
     * out of it all round, their edges split into colours, {@code t} (0 to 1) of the way through the burst.
     */
    private static void blackSun(MultiBufferSource buffer, PoseStack poseStack, WaterMesh.View view, Vector3f at, float radius, float reach, float t,
                                 int seed, float age) {
        Vector3f r = right(view), u = up(view);
        float out = 1 - (1 - t) * (1 - t);
        float shrink = 1 - BossMesh.ramp(t, .6f, 1);
        if (shrink <= .01f) {
            return;
        }
        int spikes = 22;
        for (int k = 0; k < spikes; k++) {
            float th = k * Mth.TWO_PI / spikes + (BossMesh.hash(seed + k) - .5f) * .35f + age * .004f;
            float half = .08f + .1f * BossMesh.hash(seed + k * 3);
            float len = radius * (1.3f + reach * (.4f + .6f * BossMesh.hash(seed + k * 5)) * out) * shrink;
            float bend = (BossMesh.hash(seed + k * 7) - .5f) * .3f;
            Vector3f a = rim(at, r, u, th - half, radius * .92f * shrink), b = rim(at, r, u, th + half, radius * .92f * shrink);
            Vector3f tip = rim(at, r, u, th + bend, len);
            shard(buffer, poseStack, view, a, b, tip, .05f + .05f * shrink);
        }
        // Splinters flung off, turning
        for (int k = 0; k < 9; k++) {
            float th = BossMesh.hash(seed + k * 11) * Mth.TWO_PI;
            float d = radius * (1.6f + reach * 1.3f * out * (.5f + BossMesh.hash(seed + k * 13)));
            Vector3f c = rim(at, r, u, th, d);
            float s = .22f * shrink, spin = age * .2f + k;
            Vector3f p0 = rim(c, r, u, spin, s), p1 = rim(c, r, u, spin + 2.2f, s * .7f), p2 = rim(c, r, u, spin + 4.1f, s * 1.3f);
            shard(buffer, poseStack, view, p0, p1, p2, .04f);
        }
        // The disc itself, in front of its shards
        VertexConsumer black = buffer.getBuffer(RenderType.entityCutoutNoCull(VOID));
        Vector3f toEye = new Vector3f(view.eye()).sub(at);
        Vector3f front = toEye.lengthSquared() < 1.0E-6f ? new Vector3f() : toEye.normalize().mul(.06f);
        Vector3f rr = new Vector3f(r).mul(radius * shrink), uu = new Vector3f(u).mul(radius * shrink);
        quad(black, poseStack.last(), new Vector3f(at).sub(rr).sub(uu).add(front), new Vector3f(at).add(rr).sub(uu).add(front), new Vector3f(at).add(rr).add(uu)
                .add(front), new Vector3f(at).sub(rr).add(uu).add(front), 0, 0, 1, 1, 0xFFFFFFFF, 0xFFFFFFFF);
    }

    /** The point {@code d} from {@code at} in the direction {@code th} round it, in the plane of {@code r} and {@code u}. */
    private static Vector3f rim(Vector3f at, Vector3f r, Vector3f u, float th, float d) {
        return new Vector3f(at).add(new Vector3f(r).mul(Mth.cos(th) * d)).add(new Vector3f(u).mul(Mth.sin(th) * d));
    }

    /** A flat quad from four corners, both sides, drawn into {@code c}. */
    private static void quad(VertexConsumer c, PoseStack.Pose p, Vector3f a, Vector3f b, Vector3f d, Vector3f e, float u0, float v0, float u1, float v1,
                             int argbBottom, int argbTop) {
        Vector3f n = new Vector3f(b).sub(a).cross(new Vector3f(e).sub(a));
        if (n.lengthSquared() < 1.0E-10f) {
            n.set(0, 1, 0);
        }
        n.normalize();
        WaterMesh.put(c, p, a, u0, v1, argbBottom, FULL, n);
        WaterMesh.put(c, p, b, u1, v1, argbBottom, FULL, n);
        WaterMesh.put(c, p, d, u1, v0, argbTop, FULL, n);
        WaterMesh.put(c, p, e, u0, v0, argbTop, FULL, n);
        Vector3f back = new Vector3f(n).negate();
        WaterMesh.put(c, p, e, u0, v0, argbTop, FULL, back);
        WaterMesh.put(c, p, d, u1, v0, argbTop, FULL, back);
        WaterMesh.put(c, p, b, u1, v1, argbBottom, FULL, back);
        WaterMesh.put(c, p, a, u0, v1, argbBottom, FULL, back);
    }

    // ---------------------------------------------------------------- Pixel Shards

    private void shard(AberrationScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed) {
        float h0 = BossMesh.hash(seed);
        Vector3f r = right(view), u = up(view);
        if (e.burst()) {
            // Shattered: splinters of black glass flung out, their edges split into colours, and a few pixels
            float t = Math.min(1, e.sinceBurst(pt) / AberrationScene.SHARD_AFTER);
            float out = 1 - (1 - t) * (1 - t);
            for (int k = 0; k < 12; k++) {
                float a = BossMesh.hash(seed + k * 3) * Mth.TWO_PI, b = (BossMesh.hash(seed + k * 7) - .5f) * 2.4f;
                Vector3f c = new Vector3f(Mth.cos(a) * Mth.cos(b), Mth.sin(b), Mth.sin(a) * Mth.cos(b)).mul(1.5f * out);
                float s2 = .22f * (1 - t), spin = age * .4f + k;
                shard(buffer, poseStack, view, rim(c, r, u, spin, s2), rim(c, r, u, spin + 2.3f, s2 * .6f), rim(c, r, u, spin + 4f, s2 * 1.4f), .04f);
            }
            for (int k = 0; k < 6; k++) {
                float a = BossMesh.hash(seed + k * 17) * Mth.TWO_PI;
                aberrated(buffer, poseStack, view, new Vector3f(Mth.cos(a), BossMesh.hash(seed + k) - .5f, Mth.sin(a)).mul(1.1f * out), .12f * (1 - t),
                        hue(h0 + k / 6f), .05f, 1 - t);
            }
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(), .7f * (1 - t * .5f), WHITE, 1 - t);
            return;
        }
        Vector3f f = ElementFx.v(e.aim());
        float appear = Math.min(1, age / 1.5f);
        // A shard of black glass, turning as it flies, its edges split into colours
        float spin = age * .5f + h0 * 6;
        float size = .42f * appear;
        shard(buffer, poseStack, view, rim(new Vector3f(), r, u, spin, size * .55f), rim(new Vector3f(), r, u, spin + 2.4f, size * .5f),
                rim(new Vector3f(), r, u, spin + 4.3f, size * 1.2f), .06f);
        // The trail: pixels shed behind it, each its own colour, jittering, fading
        int jitter = Mth.floor(age / 2);
        for (int i = 1; i <= 7; i++) {
            float j = BossMesh.hash(seed + i * 11 + jitter * 101) - .5f, j2 = BossMesh.hash(seed + i * 13 + jitter * 103) - .5f;
            Vector3f at = new Vector3f(f).mul(-i * .32f).add(j * .25f, j2 * .25f, (j * j2) * .2f);
            aberrated(buffer, poseStack, view, at, (.2f - i * .02f) * appear, hue(h0 + i * .09f + age * .02f), .05f, 1 - i / 9f);
        }
        prism(buffer, poseStack, view, new Vector3f[]{new Vector3f(f).mul(-2.4f), new Vector3f(f).mul(-1.2f), new Vector3f()}, .05f, .9f * appear);
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(), .45f, WHITE, .5f * appear);
    }

    // ---------------------------------------------------------------- Light Corridor

    private void corridor(AberrationScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed) {
        Vector3f to;
        float fade;
        if (!e.burst()) {
            Entity caster = e.caster();
            if (caster == null) {
                return;
            }
            to = ElementFx.v(caster.getPosition(pt).subtract(e.getPosition(pt)));
            fade = 1;
        } else {
            to = ElementFx.v(e.end());
            fade = Math.max(0, 1 - e.sinceBurst(pt) / AberrationScene.CORRIDOR_AFTER);
        }
        float len = to.length();
        if (len < .3f || fade <= .01f) {
            return;
        }
        Vector3f dir = new Vector3f(to).normalize();
        Vector3f side = new Vector3f(dir).cross(0, 1, 0);
        if (side.lengthSquared() < 1.0E-4f) {
            side.set(1, 0, 0);
        }
        side.normalize();
        Vector3f upv = new Vector3f(side).cross(dir).normalize();
        if (upv.y < 0) {
            upv.negate();
        }
        Vector3f axis0 = new Vector3f(0, 1, 0);
        VertexConsumer c = BossMesh.light(buffer, WindMesh.STREAK);
        // The tunnel: streaks of every colour rushing past round the way, as at a speed beyond speed
        for (int k = 0; k < 56; k++) {
            float h1 = BossMesh.hash(seed + k), h2 = BossMesh.hash(seed + k * 3), h3 = BossMesh.hash(seed + k * 7);
            float a = h1 * Mth.TWO_PI;
            float rr = 1.5f + 1.2f * h2;
            Vector3f off = new Vector3f(side).mul(Mth.cos(a) * rr).add(new Vector3f(upv).mul(Mth.sin(a) * rr * .8f)).add(axis0);
            float along = (RenderHelper.rem(h3 + age * (.08f + .06f * h2), 1)) * (len + 4) - 2;
            float streak = 1.2f + 2.5f * h2;
            Vector3f a0 = new Vector3f(dir).mul(along).add(off), a1 = new Vector3f(dir).mul(along - streak).add(off);
            int col = k % 4 == 0 ? WHITE : hue(h1 + age * .01f);
            RitualMesh.thread(c, poseStack.last(), view.eye(), new Vector3f[]{a1, new Vector3f(a0).lerp(a1, .5f), a0}, .07f,
                    new int[]{BossMesh.glow(col, 0), BossMesh.glow(col, .9f * fade), BossMesh.glow(col, .5f * fade)}, FULL);
        }
        // The floor of the corridor: white lines of light running along it
        for (int k = -4; k <= 4; k++) {
            Vector3f off = new Vector3f(side).mul(k * .35f).add(0, .06f, 0);
            float shift = (age * .4f + k * .3f) % 2;
            for (float s = -shift; s < len; s += 2) {
                Vector3f a0 = new Vector3f(dir).mul(Math.max(0, s)).add(off), a1 = new Vector3f(dir).mul(Math.min(len, s + 1.4f)).add(off);
                RitualMesh.thread(c, poseStack.last(), view.eye(), new Vector3f[]{a0, a1}, .05f,
                        new int[]{BossMesh.glow(0xC8DCFF, .7f * fade), BossMesh.glow(WHITE, .7f * fade)}, FULL);
            }
        }
        // At its end, a doorway of white light
        Vector3f end = new Vector3f(to);
        Vector3f w = new Vector3f(side).mul(1.1f);
        VertexConsumer glow = BossMesh.light(buffer, BossMesh.GLOW);
        quad(glow, poseStack.last(), new Vector3f(end).sub(w), new Vector3f(end).add(w), new Vector3f(end).add(w).add(0, 3, 0), new Vector3f(end).sub(w).add(0, 3,
                0), 0, 0, 1, 1, BossMesh.glow(WHITE, fade), BossMesh.glow(WHITE, fade));
        ElementFx.bloom(poseStack, buffer, view, new Vector3f(end).add(0, 1.5f, 0), 2f, WHITE, .8f * fade);
        prism(buffer, poseStack, view, new Vector3f[]{new Vector3f(0, 1, 0), new Vector3f(to).mul(.5f).add(0, 1, 0), new Vector3f(to).add(0, 1, 0)}, .1f,
                .8f * fade);
    }

    @Override
    public boolean shouldRender(AberrationScene e, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(AberrationScene e) {
        return PIXEL;
    }
}
