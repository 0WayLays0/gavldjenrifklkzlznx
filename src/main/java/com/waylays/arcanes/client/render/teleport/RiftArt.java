package com.waylays.arcanes.client.render.teleport;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.ElementFx;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.umbra.VoidBody;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import static com.waylays.arcanes.client.render.boss.BossMesh.hash;

/** Teleportation as it is seen, from plain numbers: places are from the scene's own, along the world's axes, {@code age} in ticks. */
final class RiftArt {
    static final int NIGHT = 0x15112A, VIOLET = 0xA45CFF, ROSE = 0xFF8AE6, BLUE = 0x62A0FF;
    private static final int FULL = LightTexture.FULL_BRIGHT;

    private RiftArt() {}

    static float ramp(float x, float a, float b) {
        float t = Mth.clamp((x - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static int look(float r, float g, float b, float a) {
        return Math.round(Mth.clamp(a, 0, 1) * 255) << 24 | Math.round(Mth.clamp(r, 0, 1) * 255) << 16 | Math.round(Mth.clamp(g, 0, 1) * 255) << 8 | Math.round(Mth.clamp(b, 0, 1) * 255);
    }

    /** A gate at {@code at} that faces {@code way}: half as wide and half as tall as said, {@code torn} 0 to .8, {@code open} 0 to 1. */
    static void gate(PoseStack ps, MultiBufferSource b, Vector3f at, Vector3f way, float wide, float tall, float torn, float alive, float open, int seed) {
        if (open < .02f) {
            return;
        }
        Vector3f x = Math.abs(way.y) > .95f ? new Vector3f(1, 0, 0) : new Vector3f(way).cross(0, 1, 0).normalize(), y = new Vector3f(x).cross(way).normalize();
        float over = 2.6f;
        x.mul(wide * over);
        y.mul(tall * over);
        int look = look(torn, alive, hash(seed), open);
        VertexConsumer c = RiftLook.of(b);
        BossMesh.quad(c, ps.last(), new Vector3f(at).sub(x).sub(y), new Vector3f(at).add(x).sub(y), new Vector3f(at).add(x).add(y), new Vector3f(at).sub(x).add(y),
                -over, -over, over, -over, over, over, -over, over, look, look, FULL, way);
    }

    /** The light it throws on the ground before it. */
    static void spill(PoseStack ps, MultiBufferSource b, Vector3f at, float size, int rgb, float k) {
        for (int i = 0; i < 4; i++) {
            BossMesh.annulus(BossMesh.light(b, VoidBody.WHITE), ps.last(), at, new Vector3f(1, 0, 0), new Vector3f(0, 0, 1), size * i / 4, size * (i + 1) / 4, 28, 1, 0, 0, BossMesh.glow(rgb, k * (4 - i) / 4 * (4 - i) / 4),
                    BossMesh.glow(rgb, k * (3 - i) / 4 * (3 - i) / 4), FULL, false);
        }
    }

    /** Which way a body is cut, as the eye sees it: from high on the right to low on the left. */
    static Vector3f cutAcross(WaterMesh.View view) {
        Vector3f r = view.camera().transform(new Vector3f(1, 0, 0)), u = view.camera().transform(new Vector3f(0, 1, 0));
        return r.mul(.95f).sub(u.mul(.31f)).normalize();
    }

    /** The two bolts a body is cut by, on either side of the cut, {@code apart} from it, {@code tall} high; {@code k}: how much of them is left. */
    static void bolts(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f mid, float tall, float apart, float k) {
        if (k < .02f) {
            return;
        }
        Vector3f across = cutAcross(view), to = new Vector3f(view.eye()).sub(mid).normalize(), along = new Vector3f(to).cross(across).normalize();
        if (along.y < 0) {
            along.negate();
        }
        Vector3f before = new Vector3f(to).mul(.42f).add(mid);
        VertexConsumer dark = BossMesh.see(b, VoidBody.WHITE), light = BossMesh.light(b, VoidBody.WHITE);
        for (int s = -1; s <= 1; s += 2) {
            Vector3f c = new Vector3f(before).add(new Vector3f(across).mul(s * apart));
            bolt(light, ps, c, along, across, tall * 1.05f, .085f * k, BossMesh.glow(VIOLET, .85f * k));
            bolt(dark, ps, new Vector3f(to).mul(.01f).add(c), along, across, tall, .038f, BossMesh.argb(NIGHT, k));
            bolt(light, ps, new Vector3f(to).mul(.02f).add(c), along, across, tall * .8f, .011f, BossMesh.glow(0xF4E8FF, k));
        }
        ElementFx.bloom(ps, b, view, before, tall * .9f, VIOLET, .45f * k);
    }

    /** One bolt: two long thin points that miss each other at the middle, joined by a step. */
    private static void bolt(VertexConsumer c, PoseStack ps, Vector3f mid, Vector3f along, Vector3f across, float half, float w, int argb) {
        for (int s = -1; s <= 1; s += 2) {
            Vector3f tip = new Vector3f(along).mul(s * half).add(mid).add(new Vector3f(across).mul(s * w * .5f));
            Vector3f a = new Vector3f(along).mul(-s * half * .10f).add(mid).add(new Vector3f(across).mul(s * w * 1.7f)), d = new Vector3f(along).mul(s * half * .06f).add(mid).sub(new Vector3f(across).mul(s * w * 1.2f));
            BossMesh.quad(c, ps.last(), tip, a, d, tip, 0, 0, 1, 0, 1, 1, 0, 1, argb, argb, FULL, new Vector3f(0, 1, 0));
        }
    }

    /** The wind out of a gate: strokes of it that spread as they go, and three long lines of ink. */
    static void gale(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f from, Vector3f way, float reach, float k, float age, int seed) {
        Vector3f x = Math.abs(way.y) > .95f ? new Vector3f(1, 0, 0) : new Vector3f(way).cross(0, 1, 0).normalize(), y = new Vector3f(x).cross(way).normalize();
        VertexConsumer c = RiftLook.of(b);
        for (int i = 0; i < 46; i++) {
            float life = 9 + 7 * hash(seed + i * 3), t = (age / life + hash(seed + i * 5)) % 1, a = hash(seed + i * 7 + (int) (age / life + hash(seed + i * 5)) * 13) * Mth.TWO_PI, off = Mth.sqrt(hash(seed + i * 11));
            float far = reach * t, long_ = 2.2f + 3.4f * hash(seed + i * 13), wide = (.10f + .34f * hash(seed + i * 17)) * (1 + t);
            Vector3f side = new Vector3f(x).mul(Mth.cos(a)).add(new Vector3f(y).mul(Mth.sin(a) * 1.3f)), dir = new Vector3f(side).mul(.42f * off).add(way).normalize();
            Vector3f p = new Vector3f(side).mul(off * .85f).add(from).add(new Vector3f(dir).mul(far)), q = new Vector3f(dir).mul(long_).add(p);
            stroke(c, ps, view, p, q, wide, look(1, 1, hash(seed + i * 19), k * (1 - t) * Math.min(1, t * 6)));
        }
        VertexConsumer ink = BossMesh.see(b, VoidBody.WHITE);
        for (int i = 0; i < 3; i++) {
            Vector3f last = null;
            for (int s = 0; s <= 14; s++) {
                float f = s / 14f, w = (i - 1) * (.25f + 2.6f * f) + .45f * Mth.sin(f * 5 + i * 2 - age * .25f) * f;
                Vector3f p = new Vector3f(way).mul(reach * .9f * f).add(from).add(new Vector3f(x).mul(w * .55f)).add(new Vector3f(y).mul(w * .5f));
                if (last != null) {
                    stroke(ink, ps, view, last, p, .012f + .035f * f, BossMesh.argb(NIGHT, .85f * k * (1 - f * f)));
                }
                last = p;
            }
        }
    }

    /** A flat piece from {@code a} to {@code b}, turned to the eye. */
    private static void stroke(VertexConsumer c, PoseStack ps, WaterMesh.View view, Vector3f a, Vector3f b, float half, int argb) {
        Vector3f w = new Vector3f(b).sub(a).cross(new Vector3f(view.eye()).sub(a));
        if (w.lengthSquared() < 1.0E-8f) {
            return;
        }
        w.normalize(half);
        BossMesh.quad(c, ps.last(), new Vector3f(a).sub(w), new Vector3f(a).add(w), new Vector3f(b).add(w), new Vector3f(b).sub(w), 0, 0, 0, 1, 1, 1, 1, 0, argb, argb, FULL, new Vector3f(0, 1, 0));
    }

    /** What is left in the air: motes that rise and go out. */
    static void motes(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f at, float wide, float tall, float t, float last, int many, int seed) {
        for (int i = 0; i < many; i++) {
            float k = 1 - t / (last * (.5f + .5f * hash(seed + i)));
            if (k > 0) {
                float a = hash(seed + i * 3) * Mth.TWO_PI, r = wide * (.3f + .9f * hash(seed + i * 5)) * (1 + t * .06f);
                ElementFx.bloom(ps, b, view, new Vector3f(Mth.cos(a) * r, tall * hash(seed + i * 7) + t * .045f, Mth.sin(a) * r).add(at), .10f + .10f * hash(seed + i * 9), i % 3 == 0 ? ROSE : i % 3 == 1 ? BLUE : VIOLET, k);
            }
        }
    }
}
