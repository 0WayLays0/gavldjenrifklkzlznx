package com.waylays.arcanes.client.render.steam;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import com.waylays.arcanes.entity.steam.SteamScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

/** The machines of Arcane Steampunk, each drawn from plain numbers: where it is, how old, how tightly wound. */
final class Machines {
    private static final int FULL = 0xF000F0;
    private static final ResourceLocation PUFF = com.waylays.arcanes.ArcanesOublies.id("textures/entity/rune/smoke.png");
    static final ResourceLocation FLARE = com.waylays.arcanes.ArcanesOublies.id("textures/entity/rune/glow.png");
    private static final Vector3f X = new Vector3f(1, 0, 0), Y = new Vector3f(0, 1, 0), Z = new Vector3f(0, 0, 1);

    private Machines() {}

    // ---------------------------------------------------------------- what they are all made of

    static Vector3f v(double x, double y, double z) {
        return new Vector3f((float) x, (float) y, (float) z);
    }

    static float ramp(float x, float a, float b) {
        return BossMesh.ramp(x, a, b);
    }

    private static float hash(int seed) {
        return BossMesh.hash(seed);
    }

    /** From 0 to 1, a little past it, and back. */
    static float settle(float t) {
        t = Mth.clamp(t, 0, 1) - 1;
        return 1 + t * t * (2.7f * t + 1.7f);
    }

    private static VertexConsumer light(MultiBufferSource b, ResourceLocation texture) {
        return BossMesh.light(b, texture);
    }

    static void mote(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f at, float size, int rgb, float k) {
        if (k > .01f && size > .005f) {
            // A spark is a few pixels; anything larger, a soft light
            RitualMesh.billboard(light(b, size > .45f ? FLARE : BossMesh.MOTE), ps, view, at, size, 0, -1, BossMesh.glow(rgb, k), FULL);
        }
    }

    /** One puff of steam. */
    static void steam(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f at, float size, float spin, float k, int light) {
        if (k > .01f && size > .01f) {
            RitualMesh.billboard(BossMesh.see(b, PUFF), ps, view, at, size, spin, -1, BossMesh.argb(Metal.STEAM, k), light);
        }
    }

    /** A ring of light flat in the plane of {@code u} and {@code w}. */
    static void ring(PoseStack ps, MultiBufferSource b, ResourceLocation texture, Vector3f at, Vector3f u, Vector3f w, float r0, float r1, float tiles, int in, int out) {
        BossMesh.annulus(light(b, texture), ps.last(), at, u, w, r0, r1, 40, tiles, 0, 0, in, out, FULL, true);
    }

    /** A disc of circuits of light, whole across, {@code r} wide, flat on the ground, turned by {@code turn}. */
    static void circuit(PoseStack ps, MultiBufferSource b, Vector3f at, float r, float turn, int argb) {
        float c = Mth.cos(turn), s = Mth.sin(turn);
        BossMesh.plate(light(b, Metal.CIRCUIT), ps.last(), at, v(c, 0, s), v(-s, 0, c), r, argb, FULL);
    }

    /** Lightning from {@code a} to {@code b}, struck anew every other tick. */
    static void bolt(PoseStack ps, MultiBufferSource b, Vector3f eye, Vector3f from, Vector3f to, float width, float rough, int seed, float time, float k) {
        if (k <= .01f) {
            return;
        }
        int n = Math.max(4, Math.min(14, (int) (from.distance(to) * 1.6f)));
        Vector3f[] pts = BossMesh.jagged(from, to, n, rough * .28f, seed + (int) (time * .5f) * 31);
        int[] c = new int[pts.length], h = new int[pts.length];
        for (int i = 0; i < pts.length; i++) {
            c[i] = BossMesh.glow(Metal.BRIGHT, k);
            h[i] = BossMesh.glow(Metal.POWER, k * .7f);
        }
        RitualMesh.thread(light(b, BossMesh.BEAM), ps.last(), eye, pts, width * 3.2f, h, FULL);
        RitualMesh.thread(light(b, BossMesh.BEAM), ps.last(), eye, pts, width, c, FULL);
    }

    /** Turned so that what faced along Z faces {@code way}. */
    static void face(PoseStack ps, Vector3f way) {
        ps.mulPose(Axis.YP.rotation((float) Mth.atan2(way.x, way.z)));
        ps.mulPose(Axis.XP.rotation((float) -Math.asin(Mth.clamp(way.y / Math.max(1.0E-4f, way.length()), -1, 1))));
    }

    // ---------------------------------------------------------------- the wheels

    private static Piece sun, planet, planet2, rim, saw, step, stepSmall;

    private static void wheels() {
        sun = Piece.of(p -> {
            p.wheel(Metal.GOLD_DIAL, .50f, .075f, 20, .05f, .40f, .17f, 6);
            for (int s = -1; s <= 1; s += 2) {
                p.ps.pushPose();
                p.ps.mulPose(Axis.XP.rotation(s * Mth.HALF_PI));
                p.ps.translate(0, .05f, 0);
                p.ps.mulPose(Axis.XP.rotation(Mth.PI));
                p.stone(.12f);
                p.ps.popPose();
            }
        });
        planet = Piece.of(p -> {
            p.wheel(Metal.COPPER_DIAL, .33f, .07f, 14, .04f, .26f, .10f, 5);
            p.ball(Metal.GEM, 0, 0, .04f, .055f);
            p.ball(Metal.GEM, 0, 0, -.04f, .055f);
        });
        planet2 = Piece.of(p -> {
            p.wheel(Metal.BRASS_DIAL, .33f, .07f, 14, .04f, .26f, .10f, 4);
            p.ball(Metal.GEM, 0, 0, .04f, .055f);
            p.ball(Metal.GEM, 0, 0, -.04f, .055f);
        });
        rim = Piece.of(p -> {
            // The frame of the shield: a band of worked gold, four violet stones, a leaf of enamel out from each
            p.ps.mulPose(Axis.XP.rotation(Mth.HALF_PI));
            p.turned(Metal.CHASED, 56, 9, 1.24f, -.05f, 1.34f, -.075f, 1.44f, -.04f, 1.44f, .04f, 1.34f, .075f, 1.24f, .05f, 1.24f, -.05f);
            p.turned(Metal.GOLD, 56, 9, Works.bead(1.45f, 0, .035f));
            p.turned(Metal.GOLD, 56, 9, Works.bead(1.235f, 0, .03f));
            for (int i = 0; i < 4; i++) {
                p.ps.pushPose();
                p.ps.mulPose(Axis.YP.rotation(i * Mth.HALF_PI + .785f));
                p.ps.translate(1.34f, 0, 0);
                p.ps.pushPose();
                p.ps.translate(0, -.07f, 0);
                p.stone(.11f);
                p.ps.popPose();
                p.ps.pushPose();
                p.ps.translate(0, .07f, 0);
                p.ps.mulPose(Axis.XP.rotation(Mth.PI));
                p.stone(.11f);
                p.ps.popPose();
                p.pipe(Metal.LAME, .3f, new Vector3f(0, 0, 1), new float[]{.05f, .13f, .10f, .005f}, new Vector3f(.08f, 0, 0), new Vector3f(.22f, 0, 0), new Vector3f(.36f, 0, 0), new Vector3f(.56f, 0, 0));
                for (int s = -1; s <= 1; s += 2) {
                    p.pipe(Metal.GOLD, 1, null, new float[]{.035f, .03f, .025f, .02f, .004f}, new Vector3f(.08f, 0, s * .16f), new Vector3f(.22f, 0, s * .22f), new Vector3f(.36f, 0, s * .20f),
                            new Vector3f(.42f, 0, s * .12f), new Vector3f(.36f, 0, s * .08f));
                }
                p.ps.popPose();
            }
        });
        saw = Piece.of(p -> {
            p.wheel(Metal.GOLD_DIAL, .58f, .17f, 13, .04f, .44f, .18f, 5);
            p.ball(Metal.GEM, 0, 0, .04f, .10f);
            p.ball(Metal.GEM, 0, 0, -.04f, .10f);
        });
        step = Piece.of(p -> {
            p.wheel(Metal.GOLD_DIAL, .50f, .08f, 18, .045f, .40f, .16f, 6);
            p.ball(Metal.GEM, 0, 0, .03f, .09f);
        });
        stepSmall = Piece.of(p -> p.wheel(Metal.COPPER_DIAL, .20f, .06f, 10, .035f, .14f, .07f, 4));
    }

    /**
     * The aegis, about the origin, its face along Z: {@code made} of it come together, its wheels turned by {@code turn},
     * {@code wound} (0 to 1), {@code hit} the flash of a blow just stopped, {@code gone} how far it has come apart.
     * {@code open}: seen from behind it by the one it covers, whose view its wheels are not to fill.
     */
    static void aegis(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float made, float turn, float wound, float hit, float gone, boolean open, float age, int light) {
        if (rim == null) {
            wheels();
        }
        float k = settle(made) * (1 - gone);
        if (k < .02f) {
            return;
        }
        ps.pushPose();
        ps.scale(k, k, k);
        int glow = Metal.lit(Math.min(1, .15f + .6f * wound + .5f * hit));
        ps.pushPose();
        ps.mulPose(Axis.ZP.rotation(-turn * .22f));
        rim.draw(ps, b, glow, light);
        ps.popPose();
        if (!open) {
            ps.pushPose();
            ps.mulPose(Axis.ZP.rotation(turn));
            sun.draw(ps, b, glow, light);
            ps.popPose();
        }
        // Four wheels between the middle one and the frame, meshed with both
        for (int i = 0; i < 4; i++) {
            float a = i * Mth.HALF_PI + turn * .18f, at = settle((made - .25f - i * .12f) / .4f);
            if (at < .02f) {
                continue;
            }
            float d = open ? 1.36f : .87f;
            ps.pushPose();
            ps.translate(Mth.cos(a) * d, Mth.sin(a) * d, open ? .06f : 0);
            ps.scale(at, at, at);
            ps.mulPose(Axis.ZP.rotation(-turn * 1.52f + i * .4f));
            (i % 2 == 0 ? planet : planet2).draw(ps, b, glow, light);
            ps.popPose();
        }
        // A film of light across it, runes round it that brighten as it is wound
        float film = (open ? .05f : .10f) + .10f * wound + .5f * hit;
        ring(ps, b, BossMesh.GLOW, v(0, 0, 0), X, Y, open ? .7f : .1f, 1.25f, 1, BossMesh.glow(Metal.POWER, open ? 0 : film * .4f), BossMesh.glow(Metal.POWER, film));
        float c = Mth.cos(turn * .5f), s = Mth.sin(turn * .5f);
        ring(ps, b, Metal.SCRIPT, v(0, 0, .02f), v(c, s, 0), v(-s, c, 0), 1.06f, 1.22f, 3, BossMesh.glow(Metal.POWER, .35f + .65f * wound), BossMesh.glow(Metal.BRIGHT, .35f + .65f * wound));
        if (hit > .02f) {
            ring(ps, b, BossMesh.GLOW, v(0, 0, .05f), X, Y, 1.5f - hit * .9f, 1.75f - hit * .6f, 1, 0, BossMesh.glow(Metal.SPARK, hit));
        }
        ps.popPose();
        if (wound > .3f) {
            for (int i = 0; i < 6; i++) {
                float t = (age * .05f + hash(i * 7)) % 1, a = hash(i * 13) * Mth.TWO_PI + t * 2;
                mote(ps, b, view, v(Mth.cos(a) * (1.3f + .4f * t), Mth.sin(a) * (1.3f + .4f * t), .1f), .06f * (1 - t), Metal.SPARK, wound * Mth.sin(t * Mth.PI));
            }
        }
    }

    /** A wheel thrown along {@code way}, tilted by {@code tilt}. */
    static void saw(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f way, float tilt, float wound, float age, int light) {
        if (saw == null) {
            wheels();
        }
        ps.pushPose();
        face(ps, way);
        ps.mulPose(Axis.ZP.rotation(tilt));
        ps.mulPose(Axis.XP.rotation(Mth.HALF_PI));
        float grow = Math.min(1, .4f + age * .2f);
        ps.scale(grow, grow, grow);
        ps.pushPose();
        ps.mulPose(Axis.ZP.rotation(age * 1.15f));
        saw.draw(ps, b, Metal.lit(.3f + .7f * wound), light);
        ps.popPose();
        ring(ps, b, BossMesh.GLOW, v(0, 0, 0), X, Y, .5f, .92f, 1, BossMesh.glow(Metal.SPARK, .75f), 0);
        ring(ps, b, BossMesh.GLOW, v(0, 0, 0), X, Y, .15f, .55f, 1, 0, BossMesh.glow(Metal.POWER, .3f + .5f * wound));
        ps.popPose();
        // The air cut open behind it
        Vector3f back = new Vector3f(way).normalize().mul(-Math.min(2.6f, age * .8f));
        Vector3f eye = view.eye();
        RitualMesh.shaft(light(b, BossMesh.BEAM), ps.last(), eye, v(0, 0, 0), back, .30f, BossMesh.glow(Metal.POWER, .6f), FULL);
        for (int i = 0; i < 7; i++) {
            float t = (age * .21f + hash(i * 5)) % 1;
            mote(ps, b, view, new Vector3f(back).mul(t * 1.2f).add((hash(i * 11) - .5f) * .5f, (hash(i * 17) - .5f) * .5f - t * .2f, (hash(i * 23) - .5f) * .5f), .08f * (1 - t), Metal.SPARK, 1 - t);
        }
    }

    /** A wheel come up under a step, {@code since} ticks ago, at the origin (the soles), turned by {@code turn}. */
    static void step(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float since, float turn, int light) {
        if (step == null) {
            wheels();
        }
        float in = settle(since / 5), out = ramp(since, 16, 26), k = in * (1 - out);
        if (k < .02f) {
            return;
        }
        ps.pushPose();
        ps.translate(0, -.07f - out * out * .7f, 0);
        ps.scale(k, k, k);
        ps.mulPose(Axis.XP.rotation(Mth.HALF_PI + out * .5f));
        ps.mulPose(Axis.ZP.rotation(turn));
        ps.pushPose();
        ps.mulPose(Axis.ZP.rotation(since * .11f));
        step.draw(ps, b, Metal.lit(.5f * (1 - out)), light);
        ps.popPose();
        ps.pushPose();
        ps.translate(.70f, 0, .02f);
        ps.mulPose(Axis.ZP.rotation(-since * .27f + .2f));
        stepSmall.draw(ps, b, light);
        ps.popPose();
        ps.translate(-.42f, .52f, .04f);
        ps.mulPose(Axis.ZP.rotation(-since * .27f));
        stepSmall.draw(ps, b, light);
        ps.popPose();
        float l = (1 - ramp(since, 0, 12)) * .9f + .25f * (1 - out);
        ring(ps, b, BossMesh.GLOW, v(0, -.02f, 0), X, Z, .35f + since * .035f, .62f + since * .05f, 1, BossMesh.glow(Metal.POWER, l), 0);
        ring(ps, b, Metal.SCRIPT, v(0, -.015f, 0), X, Z, .22f * k, .36f * k, 2, BossMesh.glow(Metal.BRIGHT, l * .8f), BossMesh.glow(Metal.POWER, l * .8f));
    }

    // ---------------------------------------------------------------- the pylons

    private static Piece foot, column, collar, crown;

    private static void pylons() {
        foot = Piece.of(p -> {
            p.ps.scale(1, -1, 1);
            p.turned(Metal.CHASED, 28, 3, .52f, 0, .50f, -.10f, .38f, -.17f, .30f, -.20f);
            p.turned(Metal.LAME, 24, 2, .30f, -.18f, .25f, -.30f, .16f, -.42f, .115f, -.46f);
            p.bead(Metal.GOLD, .12f, -.47f, .035f);
            for (int i = 0; i < 3; i++) {
                float a = i * Mth.TWO_PI / 3, c = Mth.cos(a), s = Mth.sin(a);
                p.pipe(Metal.GOLD, 1, null, new float[]{.05f, .055f, .05f, .04f, .012f}, new Vector3f(c * .16f, -.44f, s * .16f), new Vector3f(c * .40f, -.34f, s * .40f),
                        new Vector3f(c * .58f, -.16f, s * .58f), new Vector3f(c * .70f, -.03f, s * .70f), new Vector3f(c * .82f, -.05f, s * .82f));
                p.ball(Metal.GEM, c * .52f, -.25f, s * .52f, .06f);
            }
        });
        column = Piece.of(p -> {
            p.ps.scale(1, -1, 1);
            p.turned(Metal.BRASS, 14, 2, .10f, -.45f, .075f, -.9f, .07f, -1.35f, .085f, -1.6f);
            for (int i = 0; i < 3; i++) {
                float a = i * Mth.TWO_PI / 3 + .5f, c = Mth.cos(a), s = Mth.sin(a);
                p.pipe(Metal.COPPER, 1, null, new float[]{.022f, .022f, .022f, .022f}, new Vector3f(c * .13f, -.46f, s * .13f), new Vector3f(c * .15f, -.8f, s * .15f), new Vector3f(c * .13f, -1.3f, s * .13f),
                        new Vector3f(c * .10f, -1.6f, s * .10f));
            }
            p.bead(Metal.GOLD, .13f, -.82f, .03f);
            p.bead(Metal.GOLD, .12f, -1.28f, .03f);
        });
        collar = Piece.of(p -> {
            p.ps.mulPose(Axis.XP.rotation(Mth.HALF_PI));
            p.wheel(Metal.GOLD_DIAL, .30f, .07f, 14, .04f, .23f, .12f, 5);
        });
        crown = Piece.of(p -> {
            p.ps.scale(1, -1, 1);
            p.turned(Metal.CHASED, 24, 2, .08f, -1.55f, .20f, -1.66f, .22f, -1.74f, .12f, -1.80f, 0, -1.80f);
            for (int i = 0; i < 4; i++) {
                float a = i * Mth.HALF_PI, c = Mth.cos(a), s = Mth.sin(a);
                p.pipe(Metal.GOLD, 1, null, new float[]{.035f, .035f, .03f, .024f, .004f}, new Vector3f(c * .16f, -1.72f, s * .16f), new Vector3f(c * .30f, -1.88f, s * .30f),
                        new Vector3f(c * .31f, -2.12f, s * .31f), new Vector3f(c * .22f, -2.36f, s * .22f), new Vector3f(c * .13f, -2.44f, s * .13f));
            }
        });
    }

    /** A pylon at the origin, planted {@code since} ticks ago, {@code gone} folded away again, its power's {@code glow}. */
    static void pylon(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float since, float gone, float glow, float age, int seed, int light) {
        if (foot == null) {
            pylons();
        }
        float k = settle(since / 7) * (1 - gone), up = settle((since - 3) / 9) * (1 - gone);
        if (k < .02f) {
            return;
        }
        int lit = Metal.lit(.25f + .6f * glow);
        ps.pushPose();
        ps.mulPose(Axis.YP.rotation(seed * 1.3f));
        ps.pushPose();
        ps.scale(k, k, k);
        foot.draw(ps, b, lit, light);
        ps.popPose();
        // The rest rises out of its foot, turning
        ps.translate(0, -(1 - up) * 1.7f, 0);
        if (up > .1f) {
            ps.mulPose(Axis.YP.rotation((1 - up) * 5));
            column.draw(ps, b, lit, light);
            crown.draw(ps, b, lit, light);
            for (int i = 0; i < 2; i++) {
                ps.pushPose();
                ps.translate(0, .95f + i * .22f, 0);
                ps.mulPose(Axis.YP.rotation((i == 0 ? 1 : -1.4f) * age * .09f));
                float s = i == 0 ? 1 : .72f;
                ps.scale(s, 1, s);
                collar.draw(ps, b, light);
                ps.popPose();
            }
            // Its stone, afloat in its claws
            float bob = Mth.sin(age * .08f + seed) * .03f;
            RitualMesh.crystal(SteamLook.of(b, Metal.GEM.texture()), ps.last(), v(0, 1.80f + bob, 0), Y, .62f, .15f, age * .05f, Metal.lit(.45f + .5f * glow), light);
            mote(ps, b, view, v(0, 2.05f + bob, 0), .55f + .35f * glow, Metal.POWER, (.45f + .5f * glow) * up);
            mote(ps, b, view, v(0, 2.05f + bob, 0), .22f, Metal.BRIGHT, .5f * up);
        }
        ps.popPose();
        // Between its strikes, sparks from its stone to one or another of the claws that hold it
        int beat = (int) (age / 3) + seed * 17;
        for (int i = 0; i < 2 && up > .9f && gone <= 0; i++) {
            if (hash(beat * 7 + i) > .45f) {
                float a = Mth.HALF_PI * (int) (hash(beat * 3 + i) * 4) + seed * 1.3f;
                bolt(ps, b, view.eye(), v(0, 2.05f, 0), v(Mth.cos(a) * .31f, 1.9f + .5f * hash(beat + i * 5), Mth.sin(a) * .31f), .02f, .7f, beat + i, age, .6f + .4f * glow);
            }
        }
        for (int i = 0; i < 4; i++) {
            float t = since / 16;
            if (t < 1) {
                float a = i * Mth.HALF_PI + seed;
                steam(ps, b, view, v(Mth.cos(a) * (.4f + t), .15f + t * .4f, Mth.sin(a) * (.4f + t)), .4f + t * .7f, a, .45f * (1 - t), light);
            }
        }
    }

    /** The lightning of the pylon whose stone is at {@code stone}, on the first of {@code hit}, and from that one to the next; {@code since} ticks after. */
    static void strike(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f stone, List<Vector3f> hit, float since, int seed, float age) {
        float k = (1 - ramp(since, 3, 10)) * (since > 2.2f && since < 3.2f ? .45f : 1);
        if (k <= .01f) {
            return;
        }
        Vector3f eye = view.eye(), from = stone;
        for (int i = 0; i < hit.size(); i++) {
            Vector3f to = hit.get(i);
            float w = i == 0 ? 1 : .65f;
            RitualMesh.shaft(light(b, BossMesh.BEAM), ps.last(), eye, from, to, .55f * w * k, BossMesh.glow(Metal.POWER, .35f * k), FULL);
            bolt(ps, b, eye, from, to, .11f * w, .42f, seed + i * 7, age, k);
            bolt(ps, b, eye, from, to, .06f * w, .75f, seed + 40 + i * 7, age + 1, k * .9f);
            bolt(ps, b, eye, from, to, .035f * w, 1.1f, seed + 90 + i * 7, age + 2, k * .7f);
            mote(ps, b, view, to, 1.7f * w * k, Metal.POWER, k);
            mote(ps, b, view, to, .7f * w * k, 0xFFFFFF, k);
            for (int j = 0; j < 7; j++) {
                float a = hash(seed + j * 5 + i) * Mth.TWO_PI, t = since / 10, d = t * (.6f + hash(j * 11 + seed) * .9f);
                mote(ps, b, view, new Vector3f(to).add(Mth.cos(a) * d, (hash(j * 3 + seed) - .3f) * d * 1.4f - t * t * .7f, Mth.sin(a) * d), .13f * (1 - t), j % 3 == 0 ? Metal.SPARK : Metal.BRIGHT, 1 - t);
            }
            from = to;
        }
        mote(ps, b, view, stone, 1.5f * k, Metal.POWER, k);
        mote(ps, b, view, stone, .6f * k, 0xFFFFFF, k);
    }

    // ---------------------------------------------------------------- the four arms

    private static Piece pack, socket, link, cuff, palm, finger, cover;

    private static void harness() {
        pack = Piece.of(p -> {
            // On the back: a wheel in a frame of worked gold, a great stone at its middle, two straps over the shoulders
            p.ps.pushPose();
            p.ps.translate(0, 0, -.03f);
            p.wheel(Metal.BRASS_DIAL, .21f, .045f, 16, .03f, .17f, .10f, 5);
            p.ps.mulPose(Axis.XP.rotation(Mth.HALF_PI));
            p.turned(Metal.CHASED, 28, 3, .20f, .05f, .25f, .03f, .25f, .07f, .20f, .09f);
            p.ps.translate(0, -.03f, 0);
            p.stone(.085f);
            p.ps.popPose();
            p.oval(Metal.PLATE, 20, 1, .35f, 2, 0, -.30f, .17f, -.27f, .20f, -.05f, .16f, .20f, .10f, .33f, 0, .36f);
            for (int s = -1; s <= 1; s += 2) {
                p.pipe(Metal.BRONZE, .4f, new Vector3f(0, 1, 0), new float[]{.045f, .05f, .05f, .045f, .04f}, new Vector3f(s * .12f, .22f, .03f), new Vector3f(s * .17f, .31f, .16f), new Vector3f(s * .18f, .28f, .33f),
                        new Vector3f(s * .16f, .10f, .40f), new Vector3f(s * .06f, -.04f, .41f));
                p.ball(Metal.GOLD, s * .19f, .19f, -.02f, .075f);
                p.ball(Metal.GOLD, s * .19f, -.14f, -.02f, .075f);
            }
            p.ps.translate(0, -.05f, .42f);
            p.ps.mulPose(Axis.XP.rotation(Mth.HALF_PI));
            p.ps.mulPose(Axis.XP.rotation(Mth.PI));
            p.stone(.045f);
        });
        socket = Piece.of(p -> {
            // Where an arm comes out of the pack, up Y
            p.turned(Metal.CHASED, 18, 2, .075f, -.05f, .115f, 0, .10f, .05f, .075f, .09f);
            p.bead(Metal.GOLD, .112f, .005f, .016f);
        });
        link = Piece.of(p -> {
            // One link of an arm, up Y, one long and about .6 thick: a dark bronze neck, a cuff of violet enamel, its gold edge
            p.turned(Metal.BRONZE, 10, 1, .40f, -.12f, .44f, .30f, .40f, .52f);
            p.turned(Metal.LAME, 12, 1, .44f, .26f, .60f, .36f, .63f, .62f, .56f, .92f, .42f, 1.02f);
            p.turned(Metal.GOLD, 12, 1, .57f, .30f, .66f, .36f, .66f, .44f, .60f, .50f);
        });
        cuff = Piece.of(p -> {
            // Every so often, a ring of worked gold set with stones
            p.turned(Metal.CHASED, 16, 3, .42f, -.05f, .72f, .10f, .80f, .35f, .80f, .65f, .72f, .90f, .42f, 1.05f);
            p.turned(Metal.GOLD, 16, 1, .78f, .28f, .87f, .34f, .87f, .42f, .78f, .48f);
            p.turned(Metal.GOLD, 16, 1, .78f, .56f, .87f, .62f, .87f, .70f, .78f, .76f);
            for (int s = 0; s < 3; s++) {
                float a = s * Mth.TWO_PI / 3;
                p.ball(Metal.GEM, Mth.cos(a) * .80f, .5f, Mth.sin(a) * .80f, .17f);
            }
        });
        palm = Piece.of(p -> {
            // The hand, up Y: a cup of enamel and gold about a stone
            p.turned(Metal.CHASED, 18, 2, .04f, -.03f, .07f, .01f, .10f, .06f, .115f, .12f);
            p.turned(Metal.PLATE, 18, 3, .115f, .12f, .135f, .16f, .125f, .20f, .09f, .205f);
            p.bead(Metal.GOLD, .130f, .165f, .014f);
            p.ps.translate(0, .20f, 0);
            p.ps.mulPose(Axis.XP.rotation(Mth.PI));
            p.stone(.055f);
        });
        finger = Piece.of(p -> {
            // Up Y, bent inwards (towards -X) at its knuckle, a long gold claw at its end
            p.pipe(Metal.BRONZE, 1, new Vector3f(0, 0, 1), new float[]{.030f, .034f, .030f, .028f}, new Vector3f(0, 0, 0), new Vector3f(.05f, .07f, 0), new Vector3f(.085f, .15f, 0), new Vector3f(.085f, .21f, 0));
            p.pipe(Metal.LAME, 1.5f, new Vector3f(0, 0, 1), new float[]{.030f, .046f, .044f, .030f}, new Vector3f(.035f, .05f, 0), new Vector3f(.065f, .09f, 0), new Vector3f(.085f, .14f, 0), new Vector3f(.09f, .19f, 0));
            p.ball(Metal.GOLD, .085f, .215f, 0, .038f);
            p.pipe(Metal.GOLD, 1.3f, new Vector3f(0, 0, 1), new float[]{.032f, .034f, .026f, .015f, .001f}, new Vector3f(.085f, .21f, 0), new Vector3f(.075f, .29f, 0), new Vector3f(.045f, .37f, 0), new Vector3f(.005f, .43f, 0),
                    new Vector3f(-.05f, .475f, 0));
        });
        cover = Piece.of(p -> {
            // Its boards lying open, their leather outside (towards -Y), and its back
            for (int s = -1; s <= 1; s += 2) {
                p.box(Metal.TOME, s * .185f, -.012f, 0, .165f, .010f, .235f);
            }
            p.rod(Metal.TOME, 0, -.034f, -.234f, 0, -.034f, .234f, .026f, .026f);
            for (int s = -2; s <= 2; s++) {
                p.rod(Metal.GOLD, 0, -.035f, s * .09f - .006f, 0, -.035f, s * .09f + .006f, .029f, .029f);
            }
        });
    }

    /** Where arm {@code i}'s hand rests, in the space of the back (X to their right, Y up, Z ahead): about them, never quite still. */
    static Vector3f restAt(int i, float age) {
        float sway = Mth.sin(age * .055f + i * 1.7f) * .10f, lift = Mth.sin(age * .041f + i * 2.3f) * .10f, s = i % 2 == 0 ? 1 : -1;
        return i < 2 ? v(s * 1.02f + sway, .98f + lift, .52f + sway * .8f) : v(s * 1.12f + sway, -.30f + lift, .62f - sway * .8f);
    }

    /** Which way it points there. */
    static Vector3f restWay(int i, float age) {
        float s = i % 2 == 0 ? 1 : -1;
        return v(-s * (.25f + .15f * Mth.sin(age * .037f + i)), (i < 2 ? -.25f : .2f) + .18f * Mth.sin(age * .049f + i * 1.9f), 1).normalize();
    }

    /**
     * One arm of the harness, in the space of the back: where its hand is, which way that points, how far its fingers are closed
     * (0 spread, 1 a fist), how brightly its stone burns, how long ago it struck something (ticks) and what colour that flashed.
     */
    record Limb(Vector3f hand, Vector3f way, float closed, float glow, float struck, int flash) {}

    /** The tome open before them: where, turned by what (from pages up, its top ahead), how far open (0 to 1), how many leaves have been turned, how long since the last. */
    record Tome(Vector3f at, org.joml.Quaternionf turn, float open, int turned, float leaf) {}

    /**
     * The harness about the middle of the back, in the space of the body (X to their right, Y up, Z ahead): {@code wound} how
     * tightly, {@code book} (or null) the tome they read, {@code own} whether it is
     * seen through their own eyes (what is on their chest is then left out), {@code far} from far off (fewer links, then).
     */
    static void harness(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float made, float gone, float wound, Limb[] arms, Tome book, float age, boolean own, boolean far, int light) {
        if (pack == null) {
            harness();
        }
        float k = settle(made * 1.6f) * (1 - gone);
        if (k < .02f) {
            return;
        }
        int lit = Metal.lit(.2f + .7f * wound);
        if (!own) {
            ps.pushPose();
            ps.scale(k, k, k);
            pack.draw(ps, b, lit, light);
            ps.popPose();
        }
        mote(ps, b, view, v(0, 0, -.15f), .46f + .3f * wound, Metal.POWER, (.25f + .5f * wound) * k);
        for (int i = 0; i < 4; i++) {
            float out = settle((made - .25f - i * .08f) / .45f) * (1 - gone);
            if (out > .05f) {
                arm(ps, b, view, i, arms[i], out, age, far, i != 3 || book == null, lit, light);
            }
        }
        if (book != null && book.open > .02f) {
            tome(ps, b, book, arms[3], age, lit, light);
        }
        // Steam let off as it hurries
        for (int i = 0; i < 4; i++) {
            float t = (age * (.02f + .03f * wound) + i * .25f) % 1;
            int s = i % 2 == 0 ? 1 : -1;
            steam(ps, b, view, v(s * (.2f + t * .3f), .25f + t * .7f, -.15f - t * .25f), .10f + .28f * t, i + t, (.10f + .30f * wound) * Mth.sin(t * Mth.PI) * k, light);
        }
    }

    /** One arm: link after link along a curve from its socket to its hand, that never lies quite still. */
    private static void arm(PoseStack ps, MultiBufferSource b, WaterMesh.View view, int i, Limb limb, float out, float age, boolean far, boolean hand, int lit, int light) {
        int s = i % 2 == 0 ? 1 : -1;
        Vector3f root = v(s * .19f, i < 2 ? .19f : -.14f, -.05f), leave = v(s * .62f, i < 2 ? .62f : -.10f, -.75f).normalize(), end = new Vector3f(root).lerp(limb.hand, out), way = limb.way;
        float span = root.distance(end), bow = .30f + .38f * Math.min(span, 3.2f);
        Vector3f p1 = new Vector3f(root).add(new Vector3f(leave).mul(bow * out)), p2 = new Vector3f(end).sub(new Vector3f(way).mul((.22f + .34f * Math.min(span, 3.2f)) * out));
        ps.pushPose();
        ps.translate(root.x, root.y, root.z);
        com.waylays.arcanes.client.render.BoneRender.alignUp(ps, leave);
        socket.draw(ps, b, lit, light);
        ps.popPose();
        // The curve, measured, then the links set along it at even distances
        int fine = 28;
        Vector3f[] pts = new Vector3f[fine + 1];
        float[] len = new float[fine + 1];
        Vector3f side = new Vector3f(way).cross(leave);
        side = side.lengthSquared() < 1.0E-4f ? v(0, 1, 0) : side.normalize();
        for (int q = 0; q <= fine; q++) {
            float t = q / (float) fine, u = 1 - t, idle = Mth.sin(t * Mth.PI) * Mth.sin(age * .07f - t * 5 + i * 1.6f) * .05f * Math.min(2, span);
            pts[q] = new Vector3f(root).mul(u * u * u).add(new Vector3f(p1).mul(3 * u * u * t)).add(new Vector3f(p2).mul(3 * u * t * t)).add(new Vector3f(end).mul(t * t * t)).add(new Vector3f(side).mul(idle));
            len[q] = q == 0 ? 0 : len[q - 1] + pts[q].distance(pts[q - 1]);
        }
        float whole = len[fine];
        int n = Mth.clamp(Math.round(whole / (far ? .22f : .125f)), 4, far ? 24 : 52), at = 0;
        Vector3f a = pts[0];
        for (int q = 0; q < n; q++) {
            float want = whole * (q + 1) / n;
            while (at < fine - 1 && len[at + 1] < want) {
                at++;
            }
            float f = Mth.clamp((want - len[at]) / Math.max(1.0E-5f, len[at + 1] - len[at]), 0, 1);
            Vector3f c = new Vector3f(pts[at]).lerp(pts[at + 1], f), dir = new Vector3f(c).sub(a);
            float l = dir.length(), thick = Mth.lerp((q + .5f) / n, .150f, .095f);
            if (l > 1.0E-4f) {
                ps.pushPose();
                ps.translate(a.x, a.y, a.z);
                com.waylays.arcanes.client.render.BoneRender.alignUp(ps, dir.div(l));
                ps.scale(thick, l, thick);
                (q % 7 == 3 ? cuff : link).draw(ps, b, lit, light);
                ps.popPose();
            }
            a = c;
        }
        float grown = 1.25f * out;
        if (hand) {
            ps.pushPose();
            ps.translate(end.x, end.y, end.z);
            com.waylays.arcanes.client.render.BoneRender.alignUp(ps, way);
            ps.scale(grown, grown, grown);
            float open = Mth.lerp(limb.closed, -1.05f, .42f);
            hand(ps, b, .785f, open, open, age + i * 9, Metal.lit(.25f + .75f * limb.glow), lit, light);
            ps.popPose();
        }
        Vector3f stone = new Vector3f(end).add(new Vector3f(way).mul(.27f * grown));
        mote(ps, b, view, stone, .46f + .3f * limb.glow, Metal.POWER, (.25f + .65f * limb.glow) * out);
        if (limb.struck >= 2 && limb.struck < 9) {
            float t = (limb.struck - 2) / 7;
            Vector3f tip = new Vector3f(end).add(new Vector3f(way).mul(.5f)), u = BossMesh.across(way), w = new Vector3f(way).cross(u);
            ring(ps, b, BossMesh.GLOW, tip, u, w, .15f + t * .9f, .3f + t * 1.25f, 1, 0, BossMesh.glow(limb.flash, (1 - t) * .9f));
            mote(ps, b, view, tip, 1.3f * (1 - t) + .46f, limb.flash, 1 - t);
        }
    }

    /** A hand of the harness, up Y: its fingers about it from {@code turn}, bent by {@code a} and {@code b} (less than 0: outwards) in turn. */
    private static void hand(PoseStack ps, MultiBufferSource buffer, float turn, float a, float b, float age, int stone, int lit, int light) {
        palm.draw(ps, buffer, stone, light);
        for (int f = 0; f < 4; f++) {
            ps.pushPose();
            ps.mulPose(Axis.YP.rotation(f * Mth.HALF_PI + turn));
            ps.translate(.075f, .14f, 0);
            ps.mulPose(Axis.ZP.rotation((f % 2 == 0 ? a : b) + .03f * Mth.sin(age * .09f + f * 1.4f)));
            finger.draw(ps, buffer, lit, light);
            ps.popPose();
        }
    }

    /** How high the open leaves lie at {@code t} (0 at the fold, 1 at their edge). */
    private static float leaves(float t) {
        return .004f + .058f * (float) Math.pow(Math.max(0, Mth.sin(Mth.PI * (float) Math.pow(t, .62f))), .8) * (1 - .45f * t) + .026f * t;
    }

    private static final float LEAF = .325f, TALL = .215f, SHEETS = 608 / 640f;
    /** How far behind the tome the hand that holds it is: the length of its fingers. */
    static final float HELD = .70f;

    private static ResourceLocation opening(int n) {
        return com.waylays.arcanes.ArcanesOublies.id("textures/entity/steam/tome_" + Math.floorMod(n, SteamScene.OPENINGS) + ".png");
    }

    /** The tome, open before their eyes: written leaves arched from the fold, one turned every so often, motes of what is read there rising off them. */
    private static void tome(PoseStack ps, MultiBufferSource b, Tome book, Limb held, float age, int lit, int light) {
        // By its own light too: it is there to be read
        int read = net.minecraft.client.renderer.LightTexture.pack(Math.max(12, net.minecraft.client.renderer.LightTexture.block(light)), net.minecraft.client.renderer.LightTexture.sky(light));
        ps.pushPose();
        ps.translate(book.at.x, book.at.y, book.at.z);
        ps.mulPose(book.turn);
        ps.scale(book.open, book.open, book.open);
        cover.draw(ps, b, 0xFFFFFFFF, read);
        // The hand that holds it: a finger over the top, one under the foot, one at each side
        ps.pushPose();
        ps.translate(0, -HELD, 0);
        ps.scale(1.25f, 1.25f, 1.25f);
        hand(ps, b, 0, -.60f, -.33f, age, Metal.lit(.25f + .75f * held.glow), lit, light);
        ps.popPose();
        // One face to each leaf, whichever way the pose turns it: two in the same place would flicker
        var p = ps.last();
        float t = Math.min(1, book.leaf / 14);
        int n = 14;
        for (int s = -1; s <= 1; s += 2) {
            // Till the leaf has gone over, what it left is still on their left
            VertexConsumer c = SteamLook.paper(b, opening(s < 0 && t < 1 ? book.turned - 1 : book.turned));
            for (int q = 0; q < n; q++) {
                float t0 = q / (float) n, t1 = (q + 1f) / n;
                t0 *= t0 * .5f + .5f;
                t1 *= t1 * .5f + .5f;
                float x0 = s * LEAF * t0, x1 = s * LEAF * t1, y0 = leaves(t0), y1 = leaves(t1), u0 = .5f + s * .5f * t0, u1 = .5f + s * .5f * t1;
                // Darker down in the fold; hardly rounder than flat to the light, or it would show how few sides it has
                int a0 = shade(.62f + .38f * Math.min(1, t0 * 6)), a1 = shade(.62f + .38f * Math.min(1, t1 * 6));
                BossMesh.quad(c, p, v(x0, y0, TALL), v(x1, y1, TALL), v(x1, y1, -TALL), v(x0, y0, -TALL), u0, 0, u1, 0, u1, SHEETS, u0, SHEETS, a0, a1, read, v(-(y1 - y0) * .35f, x1 - x0, 0).mul(s).normalize());
                for (int e = -1; e <= 1; e += 2) {
                    BossMesh.quad(c, p, v(x0, y0, e * TALL), v(x1, y1, e * TALL), v(x1, -.003f, e * TALL), v(x0, -.003f, e * TALL), u0, SHEETS, u1, SHEETS, u1, 1, u0, 1, 0xFFE4DCD0, 0xFFE4DCD0, read, v(0, 0, e));
                }
            }
            float y = leaves(1);
            BossMesh.quad(c, p, v(s * LEAF, y, -TALL), v(s * LEAF, y, TALL), v(s * LEAF, -.003f, TALL), v(s * LEAF, -.003f, -TALL), 0, SHEETS, 1, SHEETS, 1, 1, 0, 1, 0xFFF0E8DC, 0xFFF0E8DC, read, v(s, 0, 0));
        }
        if (t < 1) {
            // A leaf going over from their right to their left, bowed by the air
            t = t * t * (3 - 2 * t);
            float lean = Mth.lerp(t, .12f, Mth.PI - .12f), bow = 1.5f * Mth.sin(t * Mth.PI), x = 0, y = .012f, l = LEAF * .985f / 10;
            for (int q = 0; q < 10; q++) {
                float at = lean + bow * (.5f - (q + .5f) / 10), nx = x + Mth.cos(at) * l, ny = Math.max(leaves(Math.min(1, Math.abs(nx) / LEAF)) + .004f, y + Mth.sin(at) * l);
                float f0 = q / 10f * .5f, f1 = (q + 1) / 10f * .5f;
                Vector3f out = v(-Mth.sin(at), Mth.cos(at), 0), d = new Vector3f(out).mul(.0012f);
                // Its two faces, a hair apart: what was read, what comes
                BossMesh.quad(SteamLook.paper(b, opening(book.turned - 1)), p, v(x, y, TALL).add(d), v(nx, ny, TALL).add(d), v(nx, ny, -TALL).add(d), v(x, y, -TALL).add(d), .5f + f0, 0, .5f + f1, 0, .5f + f1, SHEETS, .5f + f0, SHEETS, 0xFFFFFFFF, 0xFFFFFFFF, read, out);
                BossMesh.quad(SteamLook.paper(b, opening(book.turned)), p, v(x, y, -TALL).sub(d), v(nx, ny, -TALL).sub(d), v(nx, ny, TALL).sub(d), v(x, y, TALL).sub(d), .5f - f0, SHEETS, .5f - f1, SHEETS, .5f - f1, 0, .5f - f0, 0, 0xFFF4EEE4, 0xFFF4EEE4, read,
                        new Vector3f(out).negate());
                x = nx;
                y = ny;
            }
        }
        for (int i = 0; i < 5; i++) {
            float up = (age * .012f + i / 5f) % 1, k = Mth.sin(up * Mth.PI) * book.open;
            int turn = (int) (age * .012f + i / 5f);
            Vector3f at = v((hash(i * 13 + turn * 7) - .5f) * .5f + .02f * Mth.sin(age * .1f + i), .06f + up * .26f, (hash(i * 7 + turn * 11 + 3) - .5f) * .34f);
            float r = .0035f;
            BossMesh.quad2(light(b, BossMesh.GLOW), p, v(at.x - r * 2, at.y, at.z - r * 2), v(at.x + r * 2, at.y, at.z - r * 2), v(at.x + r * 2, at.y, at.z + r * 2), v(at.x - r * 2, at.y, at.z + r * 2), 0, 0, 1, 0, 1, 1, 0, 1,
                    BossMesh.glow(Metal.BRIGHT, k), BossMesh.glow(Metal.BRIGHT, k), FULL);
        }
        ps.popPose();
    }

    private static int shade(float k) {
        int g = (int) (255 * k);
        return 0xFF000000 | g << 16 | g << 8 | g;
    }

    // ---------------------------------------------------------------- the great machine

    private static Piece great, wheel, wheel2, heartWheel, heart, ram, ramCollar;

    private static void great() {
        great = Piece.of(p -> {
            p.wheel(Metal.BRASS_DIAL, SteamScene.MACHINE_R - .3f, .5f, 60, .08f, SteamScene.MACHINE_R - 1.25f, 1.6f, 12);
            for (int i = 0; i < 24; i++) {
                float a = i * Mth.TWO_PI / 24;
                p.ball(i % 2 == 0 ? Metal.GOLD : Metal.GEM, Mth.cos(a) * (SteamScene.MACHINE_R - .78f), Mth.sin(a) * (SteamScene.MACHINE_R - .78f), .08f, i % 2 == 0 ? .10f : .16f);
            }
        });
        wheel = Piece.of(p -> {
            p.wheel(Metal.GOLD_DIAL, 2.72f, .30f, 26, .09f, 2.15f, 1.02f, 6);
            p.wheel(Metal.COPPER_DIAL, 1.55f, .18f, 18, .13f, 1.3f, 1.02f, 0);
        });
        wheel2 = Piece.of(p -> {
            p.wheel(Metal.COPPER_DIAL, 2.72f, .30f, 26, .09f, 2.15f, 1.02f, 5);
            p.wheel(Metal.GOLD_DIAL, 1.55f, .18f, 18, .13f, 1.3f, 1.02f, 0);
        });
        heartWheel = Piece.of(p -> {
            p.wheel(Metal.GOLD_DIAL, 2.72f, .30f, 26, .12f, 2.2f, 1.2f, 8);
            p.wheel(Metal.BRONZE_DIAL, 1.9f, .2f, 20, .18f, 1.6f, 1.1f, 0);
        });
        heart = Piece.of(p -> {
            p.ps.scale(1, -1, 1);
            p.turned(Metal.CHASED, 36, 5, 1.25f, 0, 1.2f, -.22f, .95f, -.40f, .78f, -.46f);
            p.turned(Metal.LAME, 32, 3, .80f, -.42f, .70f, -.66f, .50f, -.84f, .42f, -.88f);
            p.bead(Metal.GOLD, .44f, -.88f, .07f);
            for (int i = 0; i < 6; i++) {
                float a = i * Mth.TWO_PI / 6, c = Mth.cos(a), s = Mth.sin(a);
                p.pipe(Metal.GOLD, 1, null, new float[]{.09f, .10f, .09f, .075f, .055f, .01f}, new Vector3f(c * .95f, -.3f, s * .95f), new Vector3f(c * 1.12f, -.95f, s * 1.12f),
                        new Vector3f(c * 1.05f, -1.7f, s * 1.05f), new Vector3f(c * .72f, -2.4f, s * .72f), new Vector3f(c * .42f, -2.85f, s * .42f), new Vector3f(c * .50f, -3.2f, s * .50f));
                p.pipe(Metal.LAME, 1.4f, new Vector3f(-s, 0, c), new float[]{.06f, .15f, .13f, .05f}, new Vector3f(c * 1.08f, -.75f, s * 1.08f), new Vector3f(c * 1.15f, -1.1f, s * 1.15f),
                        new Vector3f(c * 1.10f, -1.5f, s * 1.10f), new Vector3f(c * .98f, -1.85f, s * .98f));
                p.ball(Metal.GEM, c * 1.10f, -.42f, s * 1.10f, .12f);
            }
        });
        ramCollar = Piece.of(p -> {
            p.ps.scale(1, -1, 1);
            p.turned(Metal.CHASED, 30, 5, 1.12f, 0, 1.10f, -.20f, .98f, -.28f, .90f, -.27f, .88f, 0);
            for (int i = 0; i < 6; i++) {
                float a = i * Mth.TWO_PI / 6;
                p.ball(Metal.GOLD, Mth.cos(a) * 1.02f, -.26f, Mth.sin(a) * 1.02f, .09f);
            }
        });
        ram = Piece.of(p -> {
            // Its top at 0
            p.ps.scale(1, -1, 1);
            p.turned(Metal.STEEL, 24, 3, .50f, 2.9f, .50f, .28f);
            p.turned(Metal.PLATE, 30, 6, .50f, .32f, .86f, .24f, .86f, .06f);
            p.turned(Metal.CHASED, 30, 3, .88f, .08f, .84f, 0, .40f, -.05f, 0, -.06f);
            for (int i = 0; i < 6; i++) {
                float a = i * Mth.TWO_PI / 6 + .5f, c = Mth.cos(a) * .62f, s = Mth.sin(a) * .62f;
                p.pipe(Metal.GOLD, 1, null, new float[]{.13f, .11f, .005f}, new Vector3f(c, 0, s), new Vector3f(c, -.10f, s), new Vector3f(c, -.34f, s));
            }
            p.ps.translate(0, -.03f, 0);
            p.stone(.20f);
        });
    }

    /**
     * The great machine about the origin (on the ground): {@code rise} of it come up, {@code since} the ticks since each
     * ram struck, {@code run} how far its heart has run away (0 to 1).
     */
    static void great(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float rise, float[] since, float run, float age, int light) {
        if (great == null) {
            great();
        }
        Vector3f eye = view.eye();
        float r = SteamScene.MACHINE_R, k = settle(rise), turn = age * .028f + run * run * 2.6f, shake = run * .05f;
        int lit = Metal.lit(.3f + .3f * Mth.sin(age * .12f) * .4f + .7f * run);
        // The light it comes up in: circuits drawn over the ground
        circuit(ps, b, v(0, .04f, 0), r * 1.55f * Math.min(1, rise * 2), -age * .004f, BossMesh.glow(run > 0 ? BossMesh.mix(Metal.POWER, Metal.SPARK, run) : Metal.POWER, .45f + .4f * run));
        ring(ps, b, BossMesh.GLOW, v(0, .05f, 0), X, Z, r * .2f, r * 1.12f, 1, BossMesh.glow(Metal.POWER, .30f + .4f * run), 0);
        ps.pushPose();
        ps.translate(shake * Mth.sin(age * 2.9f), 0, shake * Mth.cos(age * 3.7f));
        flat(ps, b, great, 0, .10f - (1 - k) * .5f, 0, turn * .35f, .55f + .45f * k, lit, light);
        for (int i = 0; i < SteamScene.RAMS; i++) {
            float at = settle((rise - .2f - i * .07f) / .4f);
            if (at < .03f) {
                continue;
            }
            double a = i * Math.PI * 2 / SteamScene.RAMS;
            float x = (float) Math.cos(a) * SteamScene.RAM_AT, z = (float) Math.sin(a) * SteamScene.RAM_AT, y = (i % 2 == 0 ? .22f : .40f) - (1 - at) * .7f;
            flat(ps, b, i % 2 == 0 ? wheel : wheel2, x, y, z, -turn + i * .12f, at, lit, light);
            float s = since[i], up = s < 2 ? s / 2 : 1 - ramp(s, 4, 15);
            up = up * up * (3 - 2 * up);
            ps.pushPose();
            ps.translate(x, y, z);
            ps.scale(at, at, at);
            ps.translate(0, .08f, 0);
            ramCollar.draw(ps, b, lit, light);
            ps.translate(0, .30f + up * 2.3f, 0);
            ps.mulPose(Axis.YP.rotation(-turn + up * .6f));
            ram.draw(ps, b, Metal.lit(.3f + .7f * Math.max(up, run)), light);
            ps.popPose();
            if (s < 14) {
                // A ring of dust and light, steam from under its head
                float t = s / 14;
                ring(ps, b, BossMesh.GLOW, v(x, y + .3f, z), X, Z, .8f + t * 1.6f, 1.1f + t * 2.2f, 1, 0, BossMesh.glow(Metal.SPARK, (1 - t) * .8f));
                for (int j = 0; j < 6; j++) {
                    float q = j * Mth.TWO_PI / 6 + i;
                    steam(ps, b, view, v(x + Mth.cos(q) * (.9f + t * 1.4f), y + .35f + t * .9f, z + Mth.sin(q) * (.9f + t * 1.4f)), .55f + t * 1.1f, q + t, .5f * (1 - t), light);
                }
            }
        }
        float hk = settle((rise - .45f) / .5f);
        flat(ps, b, heartWheel, 0, .32f - (1 - k) * .8f, 0, turn + .06f, .3f + .7f * k, lit, light);
        if (hk > .03f) {
            ps.pushPose();
            ps.translate(0, .42f - (1 - hk) * 2.5f, 0);
            heart.draw(ps, b, lit, light);
            // Its heart: a great violet crystal, afloat, lesser ones about it
            float beat = .5f + .5f * Mth.sin(age * (.18f + .5f * run)), bob = .05f * Mth.sin(age * .07f);
            VertexConsumer gem = SteamLook.of(b, Metal.GEM.texture());
            RitualMesh.crystal(gem, ps.last(), v(0, .95f + bob, 0), Y, 2.35f, .46f, age * (.02f + .1f * run), Metal.lit(.4f + .25f * beat + .35f * run), light);
            for (int i = 0; i < 5; i++) {
                float a = i * Mth.TWO_PI / 5 - age * (.03f + .12f * run), d = .66f;
                RitualMesh.crystal(gem, ps.last(), v(Mth.cos(a) * d, 1.35f + .18f * Mth.sin(age * .08f + i * 2), Mth.sin(a) * d), Y, .62f, .10f, a, Metal.lit(.6f + .4f * run), light);
            }
            mote(ps, b, view, v(0, 2.0f, 0), 2.4f + .7f * beat + 3 * run, BossMesh.mix(Metal.POWER, Metal.SPARK, run * .6f), .55f + .2f * beat + .25f * run);
            mote(ps, b, view, v(0, 2.0f, 0), .9f + 1.4f * run, Metal.BRIGHT, .5f + .5f * run);
            float c = Mth.cos(age * .03f), s = Mth.sin(age * .03f);
            for (int i = 0; i < 2; i++) {
                float y = 1.3f + i * 1.3f, rr = 1.55f - i * .3f;
                ring(ps, b, Metal.SCRIPT, v(0, y, 0), v(c, .12f * (i * 2 - 1), s), v(-s, .12f, c), rr, rr + .26f, 5, BossMesh.glow(Metal.BRIGHT, .8f), BossMesh.glow(Metal.POWER, .8f));
            }
            ps.popPose();
        }
        ps.popPose();
        // Steam out of its rim
        for (int i = 0; i < 14; i++) {
            float t = (age * (.018f + .02f * run) + hash(i * 7)) % 1, a = hash(i * 13) * Mth.TWO_PI + turn * .35f, rr = r * (.86f + .1f * hash(i * 3));
            steam(ps, b, view, v(Mth.cos(a) * rr, .2f + t * 2.6f, Mth.sin(a) * rr), .6f + t * 1.6f, a + t, (.34f + .3f * run) * Mth.sin(t * Mth.PI) * Math.min(1, k), light);
        }
        if (rise < 1) {
            for (int i = 0; i < 16; i++) {
                float a = i * Mth.TWO_PI / 16, t = Math.min(1, rise * 1.3f);
                steam(ps, b, view, v(Mth.cos(a) * r * (.4f + .7f * t), .3f + t, Mth.sin(a) * r * (.4f + .7f * t)), 1.6f + t * 1.6f, a, .55f * (1 - t), light);
            }
        }
        // The heart running away: lightning to its rams, a shaft of light up out of it
        if (run > .02f) {
            for (int i = 0; i < SteamScene.RAMS; i++) {
                double a = i * Math.PI * 2 / SteamScene.RAMS;
                if (hash(i * 5 + (int) (age * .5f)) < .35f + .6f * run) {
                    bolt(ps, b, eye, v(0, 2.4f, 0), v(Math.cos(a) * SteamScene.RAM_AT, .8f, Math.sin(a) * SteamScene.RAM_AT), .06f, .9f, i * 17, age, .5f + .5f * run);
                }
            }
            RitualMesh.shaft(light(b, BossMesh.BEAM), ps.last(), eye, v(0, 2, 0), v(0, 2 + 26 * run, 0), .8f + 2.2f * run, BossMesh.glow(Metal.POWER, .8f * run), FULL);
            RitualMesh.shaft(light(b, BossMesh.BEAM), ps.last(), eye, v(0, 2, 0), v(0, 2 + 26 * run, 0), .3f + .7f * run, BossMesh.glow(Metal.BRIGHT, run), FULL);
        }
    }

    /** A wheel (made about Z) lying flat, turned by {@code turn}. */
    private static void flat(PoseStack ps, MultiBufferSource b, Piece piece, float x, float y, float z, float turn, float s, int tint, int light) {
        ps.pushPose();
        ps.translate(x, y, z);
        ps.scale(s, s, s);
        ps.mulPose(Axis.XP.rotation(-Mth.HALF_PI));
        ps.mulPose(Axis.ZP.rotation(turn));
        piece.draw(ps, b, tint, light);
        ps.popPose();
    }

    // ---------------------------------------------------------------- what the arm does

    /** The light drawn into the mouth of the cannon at {@code at}, pointing along {@code way}, as it is armed ({@code k} 0 to 1). */
    static void gather(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f at, Vector3f way, float k, float age) {
        if (k <= .01f) {
            return;
        }
        Vector3f d = new Vector3f(way).normalize(), u = BossMesh.across(d), q = new Vector3f(d).cross(u);
        float beat = .9f + .1f * Mth.sin(age * 2.1f);
        // Rings of runes that close on it, turning
        for (int i = 0; i < 3; i++) {
            float r = Mth.lerp(k, .95f + i * .30f, .26f + i * .15f), a = age * (i % 2 == 0 ? .16f : -.22f);
            Vector3f x = new Vector3f(u).mul(Mth.cos(a)).add(new Vector3f(q).mul(Mth.sin(a))), y = new Vector3f(q).mul(Mth.cos(a)).sub(new Vector3f(u).mul(Mth.sin(a)));
            ring(ps, b, i == 1 ? Metal.SCRIPT : BossMesh.GLOW, new Vector3f(at).add(new Vector3f(d).mul(.10f + i * .16f)), x, y, r * .80f, r * 1.12f, 2, BossMesh.glow(Metal.BRIGHT, .75f * k), BossMesh.glow(Metal.POWER, .55f * k));
        }
        // Sparks that fall into it from all about
        for (int i = 0; i < 22; i++) {
            float t = (age * .075f + hash(i * 13)) % 1, a = hash(i * 7) * Mth.TWO_PI + t * 2.6f, r = (1 - t) * (1 - t) * (.7f + hash(i * 3) * .9f);
            Vector3f p = new Vector3f(at).add(new Vector3f(u).mul(Mth.cos(a) * r)).add(new Vector3f(q).mul(Mth.sin(a) * r)).add(new Vector3f(d).mul((1 - t) * (.1f + hash(i * 5) * .9f)));
            mote(ps, b, view, p, .05f + .09f * t, i % 4 == 0 ? Metal.SPARK : Metal.BRIGHT, k * Math.min(1, t * 4));
        }
        if (k > .35f) {
            int beatNow = (int) (age / 2);
            for (int i = 0; i < 3; i++) {
                float a = hash(beatNow * 5 + i) * Mth.TWO_PI, r = Mth.lerp(k, .8f, .45f);
                bolt(ps, b, view.eye(), at, new Vector3f(at).add(new Vector3f(u).mul(Mth.cos(a) * r)).add(new Vector3f(q).mul(Mth.sin(a) * r)), .022f, .6f, beatNow + i * 9, age, k);
            }
        }
        mote(ps, b, view, at, (.25f + 1.0f * k) * beat, Metal.POWER, .4f + .6f * k);
        mote(ps, b, view, at, (.10f + .52f * k) * beat, Metal.BRIGHT, k);
        mote(ps, b, view, at, .26f * k * k * beat, 0xFFFFFF, k);
    }

    /** The steam its breech lets out on either side once it has fired. */
    static void vent(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f at, Vector3f way, float since, int light) {
        Vector3f side = new Vector3f(way).cross(Y);
        side = side.lengthSquared() < 1.0E-4f ? v(1, 0, 0) : side.normalize();
        for (int i = 0; i < 12; i++) {
            float t = (since - 2 - (i / 2) * 1.6f) / 13;
            if (t > 0 && t < 1) {
                float s = i % 2 == 0 ? 1 : -1, out = (.12f + 1.1f * (1 - (1 - t) * (1 - t))) * s;
                steam(ps, b, view, new Vector3f(at).add(new Vector3f(side).mul(out)).add(0, t * .55f + hash(i) * .12f, 0).sub(new Vector3f(way).mul(t * .2f)), .16f + t * .62f, i * 1.7f + t, .5f * (1 - t), light);
            }
        }
    }

    /** The lantern broken at {@code at}: its panes and its frame thrown on along {@code way}, its fire spilt; {@code since} ticks after. */
    static void shatter(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f at, Vector3f way, float since, int light) {
        if (since < 0) {
            return;
        }
        float k = 1 - ramp(since, 1, 8);
        mote(ps, b, view, at, (.8f + since * .28f) * k, 0xFFA23C, k);
        mote(ps, b, view, at, .8f * k, 0xFFF0C0, k);
        VertexConsumer glass = light(b, BossMesh.GLOW), metal = SteamLook.of(b, Metal.GOLD.texture());
        for (int i = 0; i < 26; i++) {
            float t = since / (12 + hash(i * 17) * 9);
            if (t >= 1) {
                continue;
            }
            Vector3f go = v(hash(i * 3) - .5f, hash(i * 5) * .75f - .15f, hash(i * 7) - .5f).mul(2.1f).add(new Vector3f(way).mul(.9f)), p = new Vector3f(at).add(new Vector3f(go).mul(t * 1.5f)).add(0, -2.1f * t * t, 0);
            float a = hash(i * 11) * 6 + since * (.4f + hash(i) * .5f), r = .05f + hash(i * 13) * .10f;
            Vector3f u = v(Mth.cos(a), Mth.sin(a) * .6f, Mth.sin(a)).mul(r), w = v(-Mth.sin(a) * .5f, Mth.cos(a), .4f).mul(r * .8f);
            if (i % 4 == 0) {
                BossMesh.box(metal, ps.last(), p, new Vector3f(u).mul(1.2f), new Vector3f(w).mul(.22f), new Vector3f(u).cross(w).normalize().mul(.014f), Metal.GOLD.tint(), light);
            } else {
                int c = BossMesh.glow(i % 3 == 0 ? 0xFFE2A8 : 0xFFB45A, .9f * (1 - t));
                Vector3f p0 = new Vector3f(p).add(u), p1 = new Vector3f(p).add(w), p2 = new Vector3f(p).sub(u), p3 = new Vector3f(p).sub(new Vector3f(w).mul(.3f));
                BossMesh.quad2(glass, ps.last(), p0, p1, p2, p3, .5f, .5f, .5f, .5f, .5f, .5f, .5f, .5f, c, c, FULL);
                BossMesh.quad2(glass, ps.last(), p3, p2, p1, p0, .5f, .5f, .5f, .5f, .5f, .5f, .5f, .5f, c, c, FULL);
            }
        }
        for (int i = 0; i < 14; i++) {
            float t = since / (9 + hash(i * 19) * 12);
            if (t < 1) {
                Vector3f p = new Vector3f(at).add(v(hash(i * 23) - .5f, hash(i * 29) - .3f, hash(i * 31) - .5f).mul(.5f + 1.2f * t)).add(0, t * .5f, 0);
                mote(ps, b, view, p, (.16f + .22f * hash(i)) * (1 - t), i % 2 == 0 ? 0xFF8A2A : 0xFFD070, 1 - t);
            }
        }
    }

    /** The laser from {@code a} to {@code e}, {@code since} ticks after it was fired. */
    static void laser(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f a, Vector3f e, float since) {
        float k = 1 - ramp(since, 5, 15);
        if (since < 0 || k <= .01f) {
            return;
        }
        Vector3f eye = view.eye(), way = new Vector3f(e).sub(a);
        float len = Math.max(.1f, way.length()), w = (.5f + .5f * ramp(since, 0, 1.2f)) * k * 1.75f;
        way.div(len);
        RitualMesh.shaft(light(b, BossMesh.BEAM), ps.last(), eye, a, e, .85f * w, BossMesh.glow(Metal.POWER, .75f * k), FULL);
        RitualMesh.shaft(light(b, BossMesh.BEAM), ps.last(), eye, a, e, .36f * w, BossMesh.glow(Metal.BRIGHT, k), FULL);
        RitualMesh.shaft(light(b, BossMesh.BEAM), ps.last(), eye, a, e, .14f * w, BossMesh.glow(0xFFFFFF, k), FULL);
        // Two gold threads wound round it, rings run down it
        Vector3f u = BossMesh.across(way), q = new Vector3f(way).cross(u);
        int n = Mth.clamp((int) (len * 4), 12, 90);
        for (int s = 0; s < 2; s++) {
            Vector3f[] pts = new Vector3f[n + 1];
            int[] c = new int[n + 1];
            for (int i = 0; i <= n; i++) {
                float t = (float) i / n, an = t * len * 2.1f - since * 1.1f + s * Mth.PI, rr = (.16f + .035f * since) * Math.min(1, t * len);
                pts[i] = new Vector3f(a).lerp(e, t).add(new Vector3f(u).mul(Mth.cos(an) * rr)).add(new Vector3f(q).mul(Mth.sin(an) * rr));
                c[i] = BossMesh.glow(Metal.SPARK, k * .9f);
            }
            RitualMesh.thread(light(b, BossMesh.BEAM), ps.last(), eye, pts, .07f, c, FULL);
        }
        for (int i = 0; i < Math.min(9, (int) (len / 1.6f) + 1); i++) {
            float d = .4f + i * i * .28f + i * .5f;
            if (d < len) {
                float rr = (.24f + .05f * since) * (1 - i * .05f);
                ring(ps, b, i % 2 == 0 ? Metal.SCRIPT : BossMesh.GLOW, new Vector3f(a).add(new Vector3f(way).mul(d)), u, q, rr * .72f, rr * 1.15f, 2, BossMesh.glow(Metal.BRIGHT, k * .8f), BossMesh.glow(Metal.POWER, k * .5f));
            }
        }
        // The blast at its mouth, the shock where it lands
        float flash = 1 - ramp(since, 0, 5);
        mote(ps, b, view, a, 1.2f * k + 1.6f * flash, Metal.POWER, Math.max(k * .8f, flash));
        mote(ps, b, view, a, .6f * k + .8f * flash, 0xFFFFFF, Math.max(k, flash));
        for (int i = 0; i < 3; i++) {
            float t = ramp(since, i * .8f, 7 + i * 2), r = .3f + (1.5f - i * .3f) * t;
            ring(ps, b, BossMesh.GLOW, new Vector3f(a).add(new Vector3f(way).mul(.2f + i * .55f)), u, q, r * .82f, r * 1.1f, 1, BossMesh.glow(i == 1 ? Metal.SPARK : Metal.BRIGHT, (1 - t) * .9f), 0);
            float far = .4f + (2.6f - i * .5f) * t;
            ring(ps, b, BossMesh.GLOW, new Vector3f(e).sub(new Vector3f(way).mul(.06f + i * .2f)), u, q, far * .8f, far * 1.1f, 1, BossMesh.glow(i == 1 ? Metal.SPARK : Metal.POWER, (1 - t) * .8f), 0);
        }
        mote(ps, b, view, e, 2.4f * k, Metal.POWER, k);
        mote(ps, b, view, e, 1.1f * k, 0xFFFFFF, k);
        for (int i = 0; i < 18; i++) {
            float an = hash(i * 3) * Mth.TWO_PI, t = Math.min(1, since / 15), d = t * (.5f + hash(i * 7) * 1.2f);
            Vector3f at = new Vector3f(e).add(new Vector3f(u).mul(Mth.cos(an) * d)).add(new Vector3f(q).mul(Mth.sin(an) * d)).sub(new Vector3f(way).mul(d * .6f)).add(0, -t * t * .6f, 0);
            mote(ps, b, view, at, .12f * (1 - t), Metal.SPARK, 1 - t);
        }
    }

    /** What a spring's blow does to the air: rings running out along {@code way} from {@code at}. */
    static void shove(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f at, Vector3f way, float since, int light) {
        float t = since / 10;
        if (t >= 1) {
            return;
        }
        Vector3f d = new Vector3f(way).normalize(), u = BossMesh.across(d), q = new Vector3f(d).cross(u);
        for (int i = 0; i < 4; i++) {
            float z = 1 + i * 1.1f, s = ramp(since, i * .7f, 5 + i * 1.1f), k = Mth.sin(Mth.clamp(s, 0, 1) * Mth.PI);
            float r = (.45f + i * .38f) * (.6f + .8f * s);
            ring(ps, b, BossMesh.GLOW, new Vector3f(at).add(new Vector3f(d).mul(z + s)), u, q, r * .75f, r * 1.2f, 1, BossMesh.glow(i % 2 == 0 ? Metal.SPARK : Metal.POWER, k * .8f), 0);
        }
        for (int i = 0; i < 8; i++) {
            float a = i * Mth.TWO_PI / 8;
            Vector3f p = new Vector3f(at).add(new Vector3f(d).mul(1.2f + t * 3)).add(new Vector3f(u).mul(Mth.cos(a) * (.4f + t))).add(new Vector3f(q).mul(Mth.sin(a) * (.4f + t)));
            steam(ps, b, view, p, .3f + t * .6f, a, .35f * (1 - t), light);
        }
    }

    /** The claw run out from {@code a} to {@code e} on tubes that slide out of one another, {@code closed} on what is there. */
    static void claw(PoseStack ps, MultiBufferSource b, Vector3f a, Vector3f e, float closed, float scale, float glow, int light) {
        float len = a.distance(e);
        if (len < .05f) {
            return;
        }
        ps.pushPose();
        ps.translate(a.x, a.y, a.z);
        com.waylays.arcanes.client.render.BoneRender.alignUp(ps, new Vector3f(e).sub(a).div(len));
        SteamArm.runOut(ps, b, len, closed, scale, glow, light);
        ps.popPose();
    }
}
