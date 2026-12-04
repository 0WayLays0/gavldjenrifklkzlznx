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
            case SHARD -> shard(e, poseStack, buffer, view, age, partialTicks, seed);
            case CORRIDOR -> corridor(e, poseStack, buffer, view, age, partialTicks, seed);
            case MELT -> melt(e, poseStack, buffer, view, age, seed);
            case RIFT -> rift(e, poseStack, buffer, view, age, seed);
            case GAZE -> gaze(e, poseStack, buffer, view, age);
            case COLORLESS -> colorless(e, poseStack, buffer, view, age, seed);
            case CASCADE -> cascade(e, poseStack, buffer, view, age, seed);
            case TRANSCEND -> transcend(e, poseStack, buffer, view, age, partialTicks, seed);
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
    private static void shard(MultiBufferSource buffer, PoseStack poseStack, WaterMesh.View view, Vector3f a, Vector3f b, Vector3f tip, float split) {
        VertexConsumer solid = buffer.getBuffer(RenderType.entityCutoutNoCull(PIXEL));
        PoseStack.Pose p = poseStack.last();
        Vector3f r = right(view), u = up(view);
        Vector3f mid = new Vector3f(a).add(b).add(tip).div(3);
        Vector3f away = new Vector3f(mid).sub(view.eye());
        away = away.lengthSquared() < 1.0E-6f ? new Vector3f() : away.normalize().mul(.03f);
        Vector3f[] offsets = {new Vector3f(r).mul(-split).add(new Vector3f(u).mul(split * .4f)), new Vector3f(r).mul(split).add(new Vector3f(u).mul(-split * .3f)),
                new Vector3f(r).mul(split * .3f).add(new Vector3f(u).mul(split))};
        for (int i = 0; i < 3; i++) {
            Vector3f o = new Vector3f(offsets[i]).add(away).add(new Vector3f(away).mul(i * .3f));
            tri(solid, p, new Vector3f(a).add(o), new Vector3f(b).add(o), new Vector3f(tip).add(o), BossMesh.argb(FRINGE[i], 1));
        }
        tri(solid, p, a, b, tip, 0xFF050308);
    }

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

    // ---------------------------------------------------------------- Reality Melt

    private void melt(AberrationScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int seed) {
        float r = AberrationScene.MELT_R * BossMesh.ramp(age, 0, 12);
        float fade = 1 - BossMesh.ramp(age, e.getLife() - 15, e.getLife());
        float shown = fade;
        if (r < .1f || shown <= .01f) {
            return;
        }
        // The ground melted into a sheen of every colour, swirling slowly in towards the middle
        BossMesh.annulus(buffer.getBuffer(RenderType.entityCutoutNoCull(OIL)), poseStack.last(), new Vector3f(0, .04f, 0), new Vector3f(1, 0, 0),
                new Vector3f(0, 0, -1), .01f, r * shown, 64, 3, age * .004f, age * .012f, 0xFFFFFFFF, 0xFFFFFFFF, FULL, false);
        // Ripples of light running in over it
        for (int k = 0; k < 3; k++) {
            float p = RenderHelper.rem(age * .02f + k / 3f, 1);
            float rr = r * (1 - p);
            ElementFx.groundRing(poseStack, buffer, .07f, Math.max(0, rr - .3f), rr, hue(p + age * .01f), .6f * Mth.sin(Mth.PI * p) * shown);
        }
        // Its rim breaking into pixels that jitter and slip
        int jitter = Mth.floor(age / 2);
        for (int k = 0; k < 44; k++) {
            float a = k * Mth.TWO_PI / 44 + age * .01f;
            float j = BossMesh.hash(seed + k * 5 + jitter * 97);
            Vector3f at = new Vector3f(Mth.cos(a) * (r + .2f + j * .5f), .15f + .5f * BossMesh.hash(seed + k * 9 + jitter * 31), Mth.sin(a) * (r + .2f + j * .5f));
            aberrated(buffer, poseStack, view, at, .16f + .1f * j, hue(a / Mth.TWO_PI + age * .01f), .05f, shown);
        }
        // Drops of colour rising off it and coming apart
        for (int k = 0; k < 18; k++) {
            float t = RenderHelper.rem(age * .03f + BossMesh.hash(seed + k), 1);
            float a = BossMesh.hash(seed + k * 3) * Mth.TWO_PI, rr = r * Mth.sqrt(BossMesh.hash(seed + k * 7));
            glowPixel(buffer, poseStack, view, new Vector3f(Mth.cos(a) * rr, .1f + t * 2.2f, Mth.sin(a) * rr), .14f * (1 - t), age * .1f, hue(k / 18f + t),
                    shown * (1 - t));
        }
    }

    // ---------------------------------------------------------------- Rift

    private void rift(AberrationScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int seed) {
        float open = BossMesh.ramp(age, 0, 10) * (1 - BossMesh.ramp(age, e.getLife() - 10, e.getLife()));
        if (open <= .01f) {
            return;
        }
        float H = AberrationScene.RIFT_H * (.3f + .7f * open), W = AberrationScene.RIFT_W * open;
        Vector3f centre = new Vector3f(0, AberrationScene.RIFT_H * .5f + .2f, 0);
        // Turned to face the eye round the upright: a tear standing in the air
        Vector3f toEye = new Vector3f(view.eye()).sub(centre);
        Vector3f n = new Vector3f(toEye.x, 0, toEye.z);
        if (n.lengthSquared() < 1.0E-4f) {
            n.set(0, 0, 1);
        }
        n.normalize();
        Vector3f r = new Vector3f(0, 1, 0).cross(n).normalize(), u = new Vector3f(0, 1, 0);
        // A great white glow behind it
        VertexConsumer glow = BossMesh.light(buffer, BossMesh.GLOW);
        Vector3f gw = new Vector3f(r).mul(W * 1.6f), gh = new Vector3f(u).mul(H * .75f);
        quad(glow, poseStack.last(), new Vector3f(centre).sub(gw).sub(gh), new Vector3f(centre).add(gw).sub(gh), new Vector3f(centre).add(gw).add(gh),
                new Vector3f(centre).sub(gw).add(gh), 0, 0, 1, 1, BossMesh.glow(WHITE, .9f * open), BossMesh.glow(WHITE, .9f * open));
        // Shards of black glass breaking out of the void all round, their edges split into colours, quivering
        int jitter = Mth.floor(age / 2);
        for (int k = 0; k < 28; k++) {
            float th = k * Mth.TWO_PI / 28 + (BossMesh.hash(seed + k) - .5f) * .3f + age * .003f;
            float half = .07f + .09f * BossMesh.hash(seed + k * 3);
            float reach = 1.35f + 1.6f * BossMesh.hash(seed + k * 5) * (.85f + .15f * Mth.sin(age * .3f + k));
            float bend = (BossMesh.hash(seed + k * 7) - .5f) * .25f + (BossMesh.hash(seed + k * 9 + jitter * 41) - .5f) * .04f;
            Vector3f a = new Vector3f(centre).add(new Vector3f(r).mul(Mth.cos(th - half) * W * .47f)).add(new Vector3f(u).mul(Mth.sin(th - half) * H * .47f))
                    .add(new Vector3f(n).mul(.04f));
            Vector3f b = new Vector3f(centre).add(new Vector3f(r).mul(Mth.cos(th + half) * W * .47f)).add(new Vector3f(u).mul(Mth.sin(th + half) * H * .47f))
                    .add(new Vector3f(n).mul(.04f));
            Vector3f tip = new Vector3f(centre).add(new Vector3f(r).mul(Mth.cos(th + bend) * W * .5f * reach)).add(new Vector3f(u).mul(Mth.sin(th + bend) * H
                    * .5f * reach)).add(new Vector3f(n).mul(.04f));
            shard(buffer, poseStack, view, a, b, tip, .07f * open);
        }
        // Splinters adrift round it, drawn in and flung out again
        for (int k = 0; k < 12; k++) {
            float cyc = RenderHelper.rem(age * .02f + BossMesh.hash(seed + k * 19), 1);
            float th = BossMesh.hash(seed + k * 23) * Mth.TWO_PI;
            float s = 2.6f - 1.4f * cyc;
            Vector3f c = new Vector3f(centre).add(new Vector3f(r).mul(Mth.cos(th) * W * .5f * s)).add(new Vector3f(u).mul(Mth.sin(th) * H * .5f * s));
            float sz = .25f * open * (1 - cyc * .5f), spin = age * .15f + k;
            shard(buffer, poseStack, view, rim(c, r, u, spin, sz), rim(c, r, u, spin + 2.2f, sz * .6f), rim(c, r, u, spin + 4.2f, sz * 1.4f), .04f);
        }
        // And pixels of every colour among them, jittering, rows of them slipping sideways
        for (int k = 0; k < 60; k++) {
            float th = BossMesh.hash(seed + k) * Mth.TWO_PI;
            float s = 1.05f + .9f * BossMesh.hash(seed + k * 3) * BossMesh.hash(seed + k * 5);
            float slip = BossMesh.hash(seed + k * 7 + jitter * 131) > .85f ? (BossMesh.hash(seed + k * 11 + jitter) - .5f) * 1.6f : 0;
            Vector3f at = new Vector3f(centre).add(new Vector3f(r).mul(Mth.cos(th) * W * .5f * s + slip)).add(new Vector3f(u).mul(Mth.sin(th) * H * .5f * s))
                    .add(new Vector3f(n).mul(.02f));
            float size = .14f + .22f * BossMesh.hash(seed + k * 13 + jitter * 7);
            int col = hue(th / Mth.TWO_PI + s * .4f + age * .015f);
            if (k % 3 == 0) {
                aberrated(buffer, poseStack, view, at, size, col, .06f, open);
            } else {
                glowPixel(buffer, poseStack, view, at, size, 0, col, .9f * open);
            }
        }
        // Its rim of light, split into its colours
        Vector3f[] rim = new Vector3f[33];
        for (int i = 0; i < rim.length; i++) {
            float th = i * Mth.TWO_PI / (rim.length - 1);
            rim[i] = new Vector3f(centre).add(new Vector3f(r).mul(Mth.cos(th) * W * .52f)).add(new Vector3f(u).mul(Mth.sin(th) * H * .51f))
                    .add(new Vector3f(n).mul(.04f));
        }
        prism(buffer, poseStack, view, rim, .08f, open);
        // The void: flat black, solid, a little in front of all the rest
        VertexConsumer black = buffer.getBuffer(RenderType.entityCutoutNoCull(VOID));
        Vector3f vw = new Vector3f(r).mul(W * .5f), vh = new Vector3f(u).mul(H * .5f), front = new Vector3f(n).mul(.08f);
        quad(black, poseStack.last(), new Vector3f(centre).sub(vw).sub(vh).add(front), new Vector3f(centre).add(vw).sub(vh).add(front),
                new Vector3f(centre).add(vw).add(vh).add(front), new Vector3f(centre).sub(vw).add(vh).add(front), 0, 0, 1, 1, 0xFFFFFFFF, 0xFFFFFFFF);
        // Light being drawn in: threads spiralling into the black
        for (int k = 0; k < 10; k++) {
            float th0 = k * Mth.TWO_PI / 10 + age * .05f;
            Vector3f[] pts = new Vector3f[6];
            for (int i = 0; i < pts.length; i++) {
                float t = (float) i / (pts.length - 1);
                float s = 3 - 2 * t;
                float th = th0 + t * 1.4f;
                pts[i] = new Vector3f(centre).add(new Vector3f(r).mul(Mth.cos(th) * W * .5f * s)).add(new Vector3f(u).mul(Mth.sin(th) * H * .45f * s));
            }
            prism(buffer, poseStack, view, pts, .035f, .7f * open);
        }
        // Its colour spilling over the ground at its foot
        VertexConsumer spill = BossMesh.light(buffer, SPECTRUM);
        for (int k = 0; k < 14; k++) {
            float a = k * Mth.TWO_PI / 14 + BossMesh.hash(seed + k) * .3f;
            float len = (2 + 3 * BossMesh.hash(seed + k * 3)) * open;
            Vector3f d = new Vector3f(Mth.cos(a), 0, Mth.sin(a)), s = new Vector3f(-d.z, 0, d.x).mul(.35f);
            Vector3f a0 = new Vector3f(0, .05f, 0), a1 = new Vector3f(d).mul(len).add(0, .05f, 0);
            ElementFx.flat(spill, poseStack.last(), new Vector3f(a0).sub(s), new Vector3f(a0).add(s), new Vector3f(a1).add(s), new Vector3f(a1).sub(s),
                    age * .02f + k * .07f, 0, age * .02f + k * .07f + .3f, 0, age * .02f + k * .07f + .3f, 1, age * .02f + k * .07f, 1, BossMesh.glow(WHITE, .8f * open),
                    BossMesh.glow(WHITE, 0), FULL);
        }
    }

    // ---------------------------------------------------------------- Eyes Beyond

    private void gaze(AberrationScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age) {
        Entity foe = e.target();
        float height = foe == null ? 1.8f : foe.getBbHeight();
        Vector3f heart = new Vector3f(0, height * .5f, 0);
        int life = e.getLife();
        VertexConsumer eyes = buffer.getBuffer(RenderType.entityCutoutNoCull(EYE));
        for (int k = 0; k < AberrationScene.GAZE_EYES; k++) {
            float a = k * Mth.TWO_PI / AberrationScene.GAZE_EYES + age * .012f;
            float bob = .5f * Mth.sin(k * 1.7f + age * .05f);
            float rr = AberrationScene.GAZE_R + .3f * Mth.sin(k * 2.3f);
            Vector3f at = new Vector3f(Mth.cos(a) * rr, heart.y + bob + (k % 2 == 0 ? .5f : -.3f), Mth.sin(a) * rr);
            // Opening one after another, blinking now and then, shutting at the end
            float t = age - k * 2.5f;
            int frame = t < 0 ? 0 : Math.min(3, (int) (t / 3));
            float blink = (age + k * 17) % 70;
            if (blink < 4) {
                frame = Math.min(frame, blink < 2 ? 1 : 2);
            }
            float closing = life - age;
            if (closing < 10) {
                frame = Math.max(0, Math.min(frame, (int) (closing / 3)));
            }
            float size = 1.05f + .25f * (k % 3) / 2f;
            ElementFx.bloom(poseStack, buffer, view, at, size * .6f, VIOLET, .45f);
            RitualMesh.billboard(eyes, poseStack, view, at, size, 0, frame, 0xFFFFFFFF, FULL);
            // Their gaze, when they strike: a line of split light from each to the foe
            float phase = age % AberrationScene.GAZE_EVERY;
            if (age > 10 && frame == 3 && phase < 5) {
                prism(buffer, poseStack, view, new Vector3f[]{at, new Vector3f(at).lerp(heart, .5f), heart}, .05f, 1 - phase / 5f);
            }
        }
        float phase = age % AberrationScene.GAZE_EVERY;
        if (age > 10 && phase < 5) {
            ElementFx.bloom(poseStack, buffer, view, heart, .9f, VIOLET, 1 - phase / 5f);
        }
    }

    // ---------------------------------------------------------------- Colorless World

    private void colorless(AberrationScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int seed) {
        float R = AberrationScene.COLORLESS_R;
        float shown = BossMesh.ramp(age, 0, 12) * (1 - BossMesh.ramp(age, e.getLife() - 15, e.getLife()));
        if (shown <= .01f) {
            return;
        }
        float rr = R * (.4f + .6f * BossMesh.ramp(age, 0, 12));
        // Its bounds: a broken wall of black-and-white static, flickering
        VertexConsumer wall = buffer.getBuffer(RenderType.entityCutoutNoCull(STATIC));
        int flick = Mth.floor(age / 3);
        int segs = 48;
        for (int s = 0; s < segs; s++) {
            for (int band = 0; band < 3; band++) {
                if (BossMesh.hash(seed + s * 7 + band * 131 + flick * 977) < .45f) {
                    continue;
                }
                float a0 = s * Mth.TWO_PI / segs, a1 = (s + 1) * Mth.TWO_PI / segs;
                float y0 = band * 1.3f * shown, y1 = y0 + 1.15f * shown;
                float v = RenderHelper.rem(flick * .37f + band * .5f, 1);
                quad(wall, poseStack.last(), new Vector3f(Mth.cos(a0) * rr, y0, Mth.sin(a0) * rr), new Vector3f(Mth.cos(a1) * rr, y0, Mth.sin(a1) * rr),
                        new Vector3f(Mth.cos(a1) * rr, y1, Mth.sin(a1) * rr), new Vector3f(Mth.cos(a0) * rr, y1, Mth.sin(a0) * rr), s * .25f, v, s * .25f + .25f,
                        v + .3f, 0xFFFFFFFF, 0xFFFFFFFF);
            }
        }
        // Thin streaks of colour cutting across the grey, here and gone
        int now = Mth.floor(age / 4);
        for (int k = 0; k < 12; k++) {
            float y = .2f + 3.5f * BossMesh.hash(seed + k * 5 + now * 61);
            float a = BossMesh.hash(seed + k * 3 + now * 67) * Mth.TWO_PI;
            float half = rr * (.5f + .45f * BossMesh.hash(seed + k * 11 + now));
            Vector3f d = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
            Vector3f off = new Vector3f(-d.z, 0, d.x).mul((BossMesh.hash(seed + k * 13 + now * 7) - .5f) * rr);
            prism(buffer, poseStack, view, new Vector3f[]{new Vector3f(d).mul(-half).add(off).add(0, y, 0), new Vector3f(off).add(0, y, 0),
                    new Vector3f(d).mul(half).add(off).add(0, y, 0)}, .04f, .8f * shown);
        }
        // Grey pixels drifting up inside it
        for (int k = 0; k < 40; k++) {
            float t = RenderHelper.rem(age * .015f + BossMesh.hash(seed + k), 1);
            float a = BossMesh.hash(seed + k * 3) * Mth.TWO_PI, d = rr * Mth.sqrt(BossMesh.hash(seed + k * 7));
            int gv = (int) (90 + 140 * BossMesh.hash(seed + k * 9));
            pixel(buffer, poseStack, view, new Vector3f(Mth.cos(a) * d, t * 4, Mth.sin(a) * d), .14f * (1 - t) * shown, age * .05f, gv << 16 | gv << 8 | gv);
        }
        ElementFx.groundRing(poseStack, buffer, .06f, rr - .3f, rr, WHITE, .7f * shown);
    }

    // ---------------------------------------------------------------- Pixel Cascade

    private void cascade(AberrationScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, int seed) {
        float R = AberrationScene.CASCADE_R, H = AberrationScene.CASCADE_HEIGHT;
        int life = e.getLife();
        int beamAt = life - AberrationScene.CASCADE_BEAM;
        float appear = BossMesh.ramp(age, 0, 14);
        float fade = 1 - BossMesh.ramp(age, beamAt + 4, life);
        float shown = appear * fade;
        int jitter = Mth.floor(age / 2);
        // The wings: a vast spread of pixels opening over the spot, every colour, shimmering
        if (shown > .01f) {
            for (int k = 0; k < 240; k++) {
                float u = BossMesh.hash(seed + k) * 2 - 1;
                float span = R * 1.15f * appear;
                float lift = (1 - u * u) * 1.6f - Math.abs(u) * .4f;
                float depth = (BossMesh.hash(seed + k * 3) - .5f) * 2.4f * (1 - Math.abs(u) * .6f);
                float thick = (BossMesh.hash(seed + k * 5) - .5f) * 1.4f * (1 - Math.abs(u) * .7f);
                float j = (BossMesh.hash(seed + k * 7 + jitter * 53) - .5f) * .25f;
                Vector3f at = new Vector3f(u * span + j, H + lift + thick, depth);
                int col = hue(u * .45f + .55f + age * .006f);
                float size = (.22f + .25f * BossMesh.hash(seed + k * 9)) * shown;
                if (k % 4 == 0) {
                    aberrated(buffer, poseStack, view, at, size, col, .07f, shown);
                } else {
                    glowPixel(buffer, poseStack, view, at, size, 0, col, .9f * shown);
                }
            }
            // Its heart, white, and a thread of light down from it
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, H + .8f, 0), 2.2f, WHITE, .7f * shown);
            prism(buffer, poseStack, view, new Vector3f[]{new Vector3f(0, H, 0), new Vector3f(0, H * .5f, 0), new Vector3f(0, .1f, 0)}, .04f, .6f * shown);
        }
        // The columns pouring down, each striking where it lands
        for (int k = 0; k * AberrationScene.CASCADE_EVERY < beamAt - 6; k++) {
            int start = k * AberrationScene.CASCADE_EVERY;
            if (start < 10) {
                continue;
            }
            float t = (age - start) / AberrationScene.CASCADE_FALL;
            if (t < 0 || t > 2.2f) {
                continue;
            }
            Vec3 c = AberrationScene.column(e.getId(), k);
            Vector3f base = new Vector3f((float) c.x, 0, (float) c.z);
            int col = hue(AberrationScene.hash(k) + age * .01f);
            if (t <= 1) {
                float head = H * (1 - t);
                for (int i = 0; i < 7; i++) {
                    float y = head + i * .55f;
                    if (y > H) {
                        break;
                    }
                    aberrated(buffer, poseStack, view, new Vector3f(base).add(0, y, 0), .34f - i * .035f, col, .06f, 1 - i / 8f);
                }
            } else {
                float s = (t - 1) / 1.2f;
                for (int i = 0; i < 8; i++) {
                    float a = i * Mth.TWO_PI / 8 + k;
                    glowPixel(buffer, poseStack, view, new Vector3f(base).add(Mth.cos(a) * 1.4f * s, .2f + .8f * s * (1 - s) * 2, Mth.sin(a) * 1.4f * s),
                            .2f * (1 - s), 0, col, 1 - s);
                }
                poseStack.pushPose();
                poseStack.translate(base.x, 0, base.z);
                ElementFx.groundRing(poseStack, buffer, .06f, Math.max(0, 1.6f * s - .3f), 1.6f * s, col, 1 - s);
                poseStack.popPose();
            }
        }
        // The end: a beam of white light, and a wave of every colour running out over the ground
        if (age >= beamAt) {
            float t = Math.min(1, (age - beamAt) / AberrationScene.CASCADE_BEAM);
            float out = 1 - (1 - t) * (1 - t);
            prism(buffer, poseStack, view, new Vector3f[]{new Vector3f(0, H + 6, 0), new Vector3f(0, H * .5f, 0), new Vector3f(0, 0, 0)}, .9f * (1 - t) + .1f,
                    1 - t);
            ElementFx.bloom(poseStack, buffer, view, new Vector3f(0, 1, 0), 4 * (1 - t * .5f), WHITE, 1 - t);
            // Where it strikes, a black sun bursts open, its shards flung out
            blackSun(buffer, poseStack, view, new Vector3f(0, 1.6f, 0), 1.2f, 2.5f, t, seed + 5, age);
            for (int k = 0; k < 4; k++) {
                float rr = (R + 3) * out * (1 - k * .12f);
                ElementFx.groundRing(poseStack, buffer, .07f + k * .01f, Math.max(0, rr - .6f), rr, hue(k * .25f + t), 1 - t);
            }
        }
    }

    // ---------------------------------------------------------------- Transcendence

    private void transcend(AberrationScene e, PoseStack poseStack, MultiBufferSource buffer, WaterMesh.View view, float age, float pt, int seed) {
        Entity saint = e.caster();
        float shown = BossMesh.ramp(age, 0, 14) * (1 - BossMesh.ramp(age, e.getLife() - 15, e.getLife()));
        if (shown <= .01f) {
            return;
        }
        Vector3f at = saint == null ? new Vector3f() : ElementFx.v(saint.getPosition(pt).subtract(e.getPosition(pt)));
        float h = saint == null ? 1.8f : saint.getBbHeight();
        Minecraft mc = Minecraft.getInstance();
        boolean own = saint != null && saint == mc.getCameraEntity() && mc.options.getCameraType().isFirstPerson();
        // The pillar: walls of rainbow light coming down from the sky round the caster, a white heart within
        VertexConsumer light = BossMesh.light(buffer, PIXEL);
        float top = 40;
        int segs = 40;
        for (int layer = 0; layer < 3; layer++) {
            float rr = (1.3f + layer * .8f) * (.6f + .4f * shown);
            for (int s = 0; s < segs; s++) {
                float a0 = s * Mth.TWO_PI / segs, a1 = (s + 1) * Mth.TWO_PI / segs;
                int col = hue(s / (float) segs + layer * .15f + age * .008f);
                float k = (.35f - layer * .08f) * shown * (.75f + .25f * Mth.sin(age * .2f + s * .7f));
                // Brightest low down, fading as it rises, and flaring out at its foot
                float flare = 1 + .6f * (2 - layer) / 2f;
                Vector3f b0 = new Vector3f(Mth.cos(a0) * rr * flare, -.5f, Mth.sin(a0) * rr * flare), b1 = new Vector3f(Mth.cos(a1) * rr * flare, -.5f,
                        Mth.sin(a1) * rr * flare);
                Vector3f m0 = new Vector3f(Mth.cos(a0) * rr, 4, Mth.sin(a0) * rr), m1 = new Vector3f(Mth.cos(a1) * rr, 4, Mth.sin(a1) * rr);
                Vector3f t0 = new Vector3f(Mth.cos(a0) * rr, top, Mth.sin(a0) * rr), t1 = new Vector3f(Mth.cos(a1) * rr, top, Mth.sin(a1) * rr);
                quad(light, poseStack.last(), b0, b1, m1, m0, 0, 0, 1, 1, BossMesh.glow(col, k * .6f), BossMesh.glow(col, k));
                quad(light, poseStack.last(), m0, m1, t1, t0, 0, 0, 1, 1, BossMesh.glow(col, k), BossMesh.glow(col, 0));
            }
        }
        ElementFx.wall(poseStack, buffer, WindMesh.STREAK, .7f, -.3f, top, 4, age, .05f, WHITE, .8f * shown, FULL);
        // Rays of light running out over the ground from its foot
        VertexConsumer spill = BossMesh.light(buffer, SPECTRUM);
        for (int k = 0; k < 24; k++) {
            float a = k * Mth.TWO_PI / 24 + age * .004f;
            float len = (3 + 3 * BossMesh.hash(seed + k)) * shown;
            Vector3f d = new Vector3f(Mth.cos(a), 0, Mth.sin(a)), s = new Vector3f(-d.z, 0, d.x).mul(.25f);
            Vector3f a0 = new Vector3f(0, .04f, 0), a1 = new Vector3f(d).mul(len).add(0, .04f, 0);
            float u = k / 24f + age * .01f;
            ElementFx.flat(spill, poseStack.last(), new Vector3f(a0).sub(s), new Vector3f(a0).add(s), new Vector3f(a1).add(s), new Vector3f(a1).sub(s), u, 0, u + .2f,
                    0, u + .2f, 1, u, 1, BossMesh.glow(WHITE, .9f * shown), BossMesh.glow(WHITE, 0), FULL);
        }
        ElementFx.groundRing(poseStack, buffer, .05f, 0, 2.5f, WHITE, .6f * shown);
        // The caster, radiant: a white light round the body, a star of rays from it, spectra streaming above and below
        poseStack.pushPose();
        poseStack.translate(at.x, at.y, at.z);
        Vector3f heart = new Vector3f(0, h * .55f, 0);
        if (!own) {
            ElementFx.bloom(poseStack, buffer, view, heart, 1.4f, WHITE, shown);
            ElementFx.bloom(poseStack, buffer, view, heart, 2.6f, 0xFFF4D8, .5f * shown);
            for (int k = 0; k < 8; k++) {
                float a = k * Mth.PI / 4 + age * .01f;
                Vector3f d = new Vector3f(right(view)).mul(Mth.cos(a)).add(new Vector3f(up(view)).mul(Mth.sin(a)));
                float len = (k % 2 == 0 ? 2.4f : 1.4f) * shown;
                prism(buffer, poseStack, view, new Vector3f[]{new Vector3f(heart), new Vector3f(d).mul(len * .5f).add(heart), new Vector3f(d).mul(len).add(heart)},
                        .03f, .8f * shown);
            }
        }
        VertexConsumer streaks = BossMesh.light(buffer, WindMesh.STREAK);
        Vector3f across = right(view);
        across.y = 0;
        if (across.lengthSquared() < 1.0E-4f) {
            across.set(1, 0, 0);
        }
        across.normalize();
        for (int band = 0; band < 2; band++) {
            float y0 = band == 0 ? h + .5f : -1.6f;
            for (int k = 0; k < 26; k++) {
                float x = (k / 25f - .5f) * 3.4f;
                float lenK = (.6f + 1.4f * BossMesh.hash(seed + k * 3 + band * 99)) * shown;
                float wave = .25f * Mth.sin(k * .8f + age * .25f);
                Vector3f p0 = new Vector3f(across).mul(x).add(0, y0 + wave, 0), p1 = new Vector3f(p0).add(0, lenK, 0);
                int col = hue(k / 26f + age * .01f);
                RitualMesh.thread(streaks, poseStack.last(), view.eye(), new Vector3f[]{p0, new Vector3f(p0).lerp(p1, .5f), p1}, .12f,
                        new int[]{BossMesh.glow(col, 0), BossMesh.glow(col, .9f * shown), BossMesh.glow(col, 0)}, FULL);
            }
        }
        poseStack.popPose();
        ElementFx.motes(poseStack, buffer, view, BossMesh.MOTE, new Vector3f(), 2.5f, 8, .14f, 40, age * 3, WHITE, shown, seed + 3);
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
