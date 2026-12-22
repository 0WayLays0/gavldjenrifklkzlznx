package com.waylays.arcanes.client.render.terra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh.View;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** What the drawings of Earth and Stone share: stones placed and turned, the ground's own blocks thrown up, fissures with lava in them. */
final class TerraKit {
    static final int FULL = LightTexture.FULL_BRIGHT, WHITE = 0xFFFFFFFF;
    static final int HOT = 0xFF7A1E, GOLD = 0xFFC23C, VIOLET = 0x9A4DFF, TURQUOISE = 0x46E2D6, DUST = 0xD6C8B0;

    private TerraKit() {}

    static float rnd(int seed, int k) {
        return Rock.rnd(seed, k);
    }

    /** -1 to 1. */
    static float swing(int seed, int k) {
        return Rock.rnd(seed, k) * 2 - 1;
    }

    static float ramp(float x, float a, float b) {
        return BossMesh.ramp(x, a, b);
    }

    /** 0 to 1 as {@code t} does, going a little past it on the way. */
    static float spring(float t) {
        t = Mth.clamp(t, 0, 1) - 1;
        return 1 + t * t * (2.4f * t + 1.4f);
    }

    /** The turn that takes Y to {@code y} and Z to {@code z} (made square to it). */
    static Quaternionf basis(Vector3f y, Vector3f z) {
        Vector3f b = new Vector3f(y).normalize(), a = new Vector3f(b).cross(z);
        if (a.lengthSquared() < 1.0E-6f) {
            a = BossMesh.across(b);
        }
        a.normalize();
        return new Matrix3f(a, b, new Vector3f(a).cross(b)).getNormalizedRotation(new Quaternionf());
    }

    /** The turn that takes Z to {@code z}, X lying flat. */
    static Quaternionf along(Vector3f z) {
        Vector3f c = new Vector3f(z).normalize(), a = Math.abs(c.y) > .98f ? new Vector3f(1, 0, 0) : new Vector3f(0, 1, 0).cross(c).normalize();
        return new Matrix3f(a, new Vector3f(c).cross(a), c).getNormalizedRotation(new Quaternionf());
    }

    static Quaternionf tumble(int seed, float t) {
        return new Quaternionf().rotationXYZ(rnd(seed, 1) * 6 + t * swing(seed, 2), rnd(seed, 3) * 6 + t * swing(seed, 4), rnd(seed, 5) * 6 + t * swing(seed, 6));
    }

    /** At least {@code level} (0 to 15) of a light source's light, the sky's as it is. */
    static int lit(int light, int level) {
        return LightTexture.pack(Math.max(LightTexture.block(light), level), LightTexture.sky(light));
    }

    static int shade(float k) {
        int g = Mth.clamp(Math.round(255 * k), 0, 255);
        return 0xFF000000 | g << 16 | g << 8 | g;
    }

    static VertexConsumer solid(MultiBufferSource buffer, ResourceLocation texture) {
        return buffer.getBuffer(TerraLook.solid(texture));
    }

    static void stone(PoseStack ps, MultiBufferSource buffer, Rock rock, ResourceLocation texture, Vector3f at, Quaternionf turn, float scale, int tint, int light) {
        if (scale > .01f) {
            rock.draw(solid(buffer, texture), ps, at, turn, scale, scale, scale, tint, light);
        }
    }

    /** Gold in the rock: bright whatever the hour, and light on top of that. */
    static void gold(PoseStack ps, MultiBufferSource buffer, Rock rock, Vector3f at, Quaternionf turn, float scale, float light) {
        if (scale > .01f) {
            rock.draw(solid(buffer, TerraLook.RAW_GOLD), ps, at, turn, scale, scale, scale, WHITE, FULL);
            if (light > .02f) {
                rock.draw(BossMesh.light(buffer, TerraLook.RAW_GOLD), ps, at, turn, scale, scale, scale, BossMesh.glow(0xFFB040, light), FULL);
            }
        }
    }

    // ---------------------------------------------------------------- the ground

    /** The ground's block at (x, z) torn up: {@code lift} over its place, tipped by {@code turn}, {@code size} of itself. */
    static void torn(PoseStack ps, MultiBufferSource buffer, Land land, float x, float z, float lift, Quaternionf turn, float size, int light) {
        float cx = land.midX(x), cz = land.midZ(z), y = land.y(cx, cz);
        if (Float.isNaN(y) || size < .02f) {
            return;
        }
        ps.pushPose();
        ps.translate(cx, y + lift - .5f, cz);
        ps.mulPose(turn);
        ps.scale(size, size, size);
        land.block(ps, buffer, cx, cz, light);
        ps.popPose();
    }

    /** The game's own cracks over the block at (x, z). */
    static void cracked(PoseStack ps, MultiBufferSource buffer, Land land, float x, float z, boolean many, float alpha, int light) {
        float cx = land.midX(x), cz = land.midZ(z), y = land.y(cx, cz);
        if (alpha > .02f && !Float.isNaN(y)) {
            // Turned another way on each block, not the same crack over and over
            int turn = Math.floorMod(Mth.floor(x + land.fx) * 7 + Mth.floor(z + land.fz) * 13 + Mth.floor(x + land.fx) * Mth.floor(z + land.fz) * 5, 4);
            BossMesh.pool(BossMesh.ground(buffer, many ? TerraLook.CRACKS : TerraLook.FEWER_CRACKS), ps.last(), cx, y + .012f, cz, 1, turn * Mth.HALF_PI, BossMesh.argb(0x5A5048, alpha), light);
        }
    }

    /**
     * The ground split from {@code from} along {@code dir} (flat, unit), {@code len} blocks in all, open as far as {@code reach}:
     * its edges in steps of the game's pixels, lava in it as hot as {@code heat} says at each place, {@code open} (0 to 1) its width.
     */
    static void fissure(PoseStack ps, MultiBufferSource buffer, Land land, Vector3f from, Vector3f dir, float len, float reach, float wide, Heat heat, float open,
                        int seed, float age, int light) {
        if (open <= .01f) {
            return;
        }
        PoseStack.Pose p = ps.last();
        VertexConsumer rock = solid(buffer, TerraLook.COBBLED_DEEPSLATE), lava = solid(buffer, TerraLook.LAVA), glow = BossMesh.light(buffer, BossMesh.GLOW);
        Vector3f side = new Vector3f(-dir.z, 0, dir.x);
        int frame = Mth.floor(age * .5f) % TerraLook.LAVA_FRAMES;
        float step = .25f;
        for (int i = 0; i * step < Math.min(len, reach); i++) {
            float s = i * step, taper = Math.min(1, (len - s) / (len * .55f)) * Math.min(1, .45f + s * .8f);
            float mid = pixel(.24f * Mth.sin(s * 1.9f + seed) + .13f * Mth.sin(s * 4.3f + seed * 2.7f)) * Math.min(1, s);
            float w = Math.max(1 / 16f, pixel(wide * open * taper * (.45f + .75f * rnd(seed, i))));
            float x = from.x + dir.x * s + side.x * mid, z = from.z + dir.z * s + side.z * mid, y = land.y(x + dir.x * .12f, z + dir.z * .12f);
            if (Float.isNaN(y)) {
                continue;
            }
            float h = heat.at(s);
            strip(rock, p, x, y + .014f, z, dir, side, step, w + (rnd(seed, i + 500) < .5f ? 1 : 2) / 16f, 0, s, 1, 0xFF3A3634, light);
            int hue = h > .6f ? BossMesh.mix(0xE08050, 0xFFFFFF, (h - .6f) / .4f) : h > .25f ? BossMesh.mix(0x501E14, 0xE08050, (h - .25f) / .35f) : BossMesh.mix(0x140C0A, 0x501E14, h / .25f);
            strip(lava, p, x, y + .026f, z, dir, side, step, w, frame / (float) TerraLook.LAVA_FRAMES, s, 1f / TerraLook.LAVA_FRAMES, 0xFF000000 | hue, h > .2f ? FULL : light);
            if (h > .1f && i % 3 == 0) {
                BossMesh.pool(glow, p, x, y + .05f, z, 1.3f + w * 3, 0, BossMesh.glow(HOT, .42f * h * open), FULL);
            }
        }
    }

    /** How hot the lava is {@code s} blocks along a fissure. */
    interface Heat {
        float at(float s);
    }

    private static float pixel(float x) {
        return Math.round(x * 16) / 16f;
    }

    /** A piece of a strip lying flat, {@code step} long, {@code w} each side, its texture's tile from {@code v0}, {@code tall} high. */
    private static void strip(VertexConsumer c, PoseStack.Pose p, float x, float y, float z, Vector3f d, Vector3f s, float step, float w, float v0, float at, float tall,
                              int argb, int light) {
        float u0 = at - Mth.floor(at), u1 = u0 + step, va = v0 + (.5f - Math.min(w, .5f)) * tall, vb = v0 + (.5f + Math.min(w, .5f)) * tall;
        float ex = x + d.x * step, ez = z + d.z * step;
        RenderHelper.vertex(c, p, x - s.x * w, y, z - s.z * w, u0, va, argb, light, 0, 1, 0);
        RenderHelper.vertex(c, p, x + s.x * w, y, z + s.z * w, u0, vb, argb, light, 0, 1, 0);
        RenderHelper.vertex(c, p, ex + s.x * w, y, ez + s.z * w, u1, vb, argb, light, 0, 1, 0);
        RenderHelper.vertex(c, p, ex - s.x * w, y, ez - s.z * w, u1, va, argb, light, 0, 1, 0);
    }

    // ---------------------------------------------------------------- air

    private static final ResourceLocation[] PUFFS = new ResourceLocation[8];

    static {
        for (int i = 0; i < PUFFS.length; i++) {
            PUFFS[i] = ResourceLocation.withDefaultNamespace("textures/particle/generic_" + (7 - i) + ".png");
        }
    }

    /** A puff of dust, the game's own (what a blast or a landing raises), {@code t} (0 to 1) through its life. */
    static void dust(PoseStack ps, MultiBufferSource buffer, View view, Vector3f at, float size, float t, float alpha, int rgb, int light) {
        if (t > 0 && t < 1) {
            ResourceLocation puff = PUFFS[Mth.clamp((int) (t * t * 8), 0, 7)];
            RitualMesh.billboard(BossMesh.see(buffer, puff), ps, view, at, size, 0, -1, BossMesh.argb(rgb, alpha * (1 - t * t * t)), light);
        }
    }

    /** A glow in the air. */
    static void glow(PoseStack ps, MultiBufferSource buffer, View view, Vector3f at, float size, int rgb, float k) {
        if (k > .01f) {
            RitualMesh.billboard(BossMesh.light(buffer, BossMesh.GLOW), ps, view, at, size, 0, -1, BossMesh.glow(rgb, k), FULL);
        }
    }

    /** Stones thrown from {@code from}: {@code n} of them, {@code out} and {@code up} blocks a tick at most, {@code t} ticks ago. */
    static void thrown(PoseStack ps, MultiBufferSource buffer, Rock[] rocks, ResourceLocation[] textures, Vector3f from, int n, float out, float up, float size, float t,
                       float floor, int seed, int light) {
        for (int i = 0; i < n; i++) {
            int s = seed * 31 + i;
            float vy = up * (.5f + .5f * rnd(s, 1)), y = from.y + vy * t - .028f * t * t, a = rnd(s, 2) * Mth.TWO_PI, v = out * (.35f + .65f * rnd(s, 3));
            if (t <= 0 || y < floor - .2f) {
                continue;
            }
            stone(ps, buffer, rocks[s % rocks.length < 0 ? 0 : s % rocks.length], textures[Math.floorMod(s, textures.length)],
                    new Vector3f(from.x + Mth.cos(a) * v * t, y, from.z + Mth.sin(a) * v * t), tumble(s, t * .5f), size * (.5f + .8f * rnd(s, 4)), WHITE, light);
        }
    }
}
