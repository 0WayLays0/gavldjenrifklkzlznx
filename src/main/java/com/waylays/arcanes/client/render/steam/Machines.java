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
            RitualMesh.billboard(light(b, BossMesh.MOTE), ps, view, at, size, 0, -1, BossMesh.glow(rgb, k), FULL);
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
        circuit(ps, b, v(0, .025f, 0), 1.5f * k, age * .012f + seed, BossMesh.glow(Metal.POWER, .6f * k));
        for (int i = 0; i < 4; i++) {
            float t = since / 16;
            if (t < 1) {
                float a = i * Mth.HALF_PI + seed;
                steam(ps, b, view, v(Mth.cos(a) * (.4f + t), .15f + t * .4f, Mth.sin(a) * (.4f + t)), .4f + t * .7f, a, .45f * (1 - t), light);
            }
        }
    }

    /** The power running from {@code p0} to {@code p1} (two pylons' feet): a band of runes on the ground, lightning between their stones. */
    static void line(PoseStack ps, MultiBufferSource b, Vector3f eye, Vector3f p0, Vector3f p1, float drawn, float k, float age, int seed) {
        if (k <= .02f || drawn <= .01f) {
            return;
        }
        Vector3f way = new Vector3f(p1).sub(p0);
        float len = way.length() * drawn;
        way.normalize();
        Vector3f side = new Vector3f(way).cross(Y).normalize().mul(.27f), a = new Vector3f(p0).add(0, .05f, 0), e = new Vector3f(a).add(new Vector3f(way).mul(len));
        float u = age * -.02f;
        int c = BossMesh.glow(Metal.POWER, k * .85f);
        BossMesh.quad2(light(b, Metal.SCRIPT), ps.last(), new Vector3f(a).sub(side), new Vector3f(e).sub(side), new Vector3f(e).add(side), new Vector3f(a).add(side),
                u, 0, u + len * .28f, 0, u + len * .28f, 1, u, 1, c, c, FULL);
        for (int i = -1; i <= 1; i += 2) {
            Vector3f o = new Vector3f(side).mul(i * 1.25f);
            RitualMesh.shaft(light(b, BossMesh.BEAM), ps.last(), eye, new Vector3f(a).add(o), new Vector3f(e).add(o), .07f, BossMesh.glow(Metal.SPARK, k * .7f), FULL);
        }
        Vector3f h0 = new Vector3f(p0).add(0, 2.05f, 0), h1 = new Vector3f(p0).add(new Vector3f(p1).sub(p0).mul(drawn)).add(0, 2.05f, 0);
        bolt(ps, b, eye, h0, h1, .045f, .35f, seed, age, k);
        bolt(ps, b, eye, h0, h1, .03f, .6f, seed + 77, age + 1, k * .7f);
        Vector3f m0 = new Vector3f(p0).add(0, 1.0f, 0), m1 = new Vector3f(h1).sub(0, 1.05f, 0);
        bolt(ps, b, eye, m0, m1, .025f, .5f, seed + 131, age, k * .5f);
    }

    // ---------------------------------------------------------------- the four arms

    private static Piece pack, upperArm, foreArm, joint, fistHead, catcher, finger, tome, page;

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
        upperArm = Piece.of(p -> {
            // One long, up Y
            p.ps.scale(1, 1, 1);
            p.rod(Metal.BRONZE, 0, 0, 0, 0, 1, 0, .034f, .028f);
            p.turned(Metal.LIMB, 16, 1, .04f, .16f, .062f, .24f, .060f, .5f, .04f, .70f);
            p.bead(Metal.GOLD, .042f, .16f, .012f);
            p.bead(Metal.GOLD, .042f, .71f, .012f);
            p.rod(Metal.COPPER, .05f, .05f, 0, .04f, .92f, 0, .009f, .009f);
            p.rod(Metal.COPPER, -.05f, .05f, 0, -.04f, .92f, 0, .009f, .009f);
        });
        foreArm = Piece.of(p -> {
            p.rod(Metal.BRONZE, 0, 0, 0, 0, 1, 0, .026f, .022f);
            p.turned(Metal.LAME, 14, 1, .034f, .10f, .052f, .18f, .044f, .45f, .03f, .62f);
            p.turned(Metal.CHASED, 14, 1, .026f, .78f, .046f, .84f, .05f, .93f, .03f, 1);
            p.rod(Metal.GOLD, 0, .08f, .045f, 0, .72f, .032f, .010f, .010f);
        });
        joint = Piece.of(p -> {
            p.ball(Metal.GOLD, 0, 0, 0, .055f);
            p.ps.mulPose(Axis.YP.rotation(Mth.HALF_PI));
            p.wheel(Metal.COPPER_DIAL, .06f, .018f, 10, .045f, .04f, .02f, 0);
        });
        fistHead = Piece.of(p -> {
            p.turned(Metal.CHASED, 18, 1, .03f, -.02f, .07f, .02f, .085f, .07f);
            p.turned(Metal.PLATE, 18, 3, .085f, .07f, .10f, .10f, .10f, .19f, .08f, .22f);
            p.turned(Metal.GOLD, 18, 1, .085f, .215f, .06f, .24f, 0, .25f);
            for (int i = 0; i < 4; i++) {
                float a = i * Mth.HALF_PI + .785f;
                p.pipe(Metal.GOLD, 1, null, new float[]{.022f, .018f, .002f}, new Vector3f(Mth.cos(a) * .06f, .21f, Mth.sin(a) * .06f), new Vector3f(Mth.cos(a) * .062f, .25f, Mth.sin(a) * .062f),
                        new Vector3f(Mth.cos(a) * .058f, .30f, Mth.sin(a) * .058f));
            }
        });
        catcher = Piece.of(p -> {
            p.turned(Metal.CHASED, 16, 1, .03f, -.02f, .06f, .01f, .055f, .05f, 0, .06f);
            p.ps.translate(0, .05f, 0);
            p.ps.mulPose(Axis.XP.rotation(Mth.PI));
            p.stone(.03f);
        });
        finger = Piece.of(p -> {
            p.pipe(Metal.GOLD, 1.3f, new Vector3f(0, 0, 1), new float[]{.014f, .02f, .018f, .014f, .001f}, new Vector3f(0, 0, 0), new Vector3f(.045f, .07f, 0), new Vector3f(.055f, .14f, 0), new Vector3f(.03f, .20f, 0),
                    new Vector3f(-.02f, .235f, 0));
            p.pipe(Metal.LAME, 1.5f, new Vector3f(0, 0, 1), new float[]{.016f, .026f, .018f}, new Vector3f(.035f, .05f, 0), new Vector3f(.058f, .10f, 0), new Vector3f(.052f, .15f, 0));
        });
        tome = Piece.of(p -> {
            // Open, its back towards -Y, the pages up
            for (int s = -1; s <= 1; s += 2) {
                p.ps.pushPose();
                p.ps.mulPose(Axis.ZP.rotation(s * .22f));
                p.box(Metal.TOME, s * .135f, 0, 0, .13f, .012f, .18f);
                p.ps.popPose();
            }
            p.rod(Metal.GOLD, 0, -.01f, -.185f, 0, -.01f, .185f, .018f, .018f);
        });
        page = Piece.of(p -> {
            for (int s = -1; s <= 1; s += 2) {
                p.ps.pushPose();
                p.ps.mulPose(Axis.ZP.rotation(s * .16f));
                p.box(new Metal(Metal.GOLD.texture(), 0xFFF3E6C8), s * .122f, .028f, 0, .115f, .016f, .165f);
                p.ps.popPose();
            }
        });
    }

    /** Where arm {@code i}'s hand rests, in the space of the back (X to their right, Y up, Z ahead). */
    private static Vector3f restAt(int i, float age) {
        float sway = Mth.sin(age * .06f + i * 1.7f) * .05f, lift = Mth.sin(age * .045f + i * 2.3f) * .05f;
        return switch (i) {
            case 0 -> v(.86f + sway, .62f + lift, .42f);
            case 1 -> v(-.86f + sway, .62f + lift, .42f);
            case 2 -> v(.92f + sway, -.10f + lift, .48f);
            default -> v(-.62f + sway * .4f, -.06f + lift * .4f, .72f);
        };
    }

    /**
     * The harness about the middle of the back, in the space of the body (X to their right, Y up, Z ahead): {@code since}
     * the ticks since each arm last did something, {@code reached} where (in that space), {@code wound} how tightly.
     */
    static void harness(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float made, float gone, float wound, float[] since, Vector3f[] reached, float age, int light) {
        if (pack == null) {
            harness();
        }
        float k = settle(made * 1.6f) * (1 - gone);
        if (k < .02f) {
            return;
        }
        int lit = Metal.lit(.2f + .7f * wound);
        ps.pushPose();
        ps.scale(k, k, k);
        pack.draw(ps, b, lit, light);
        ps.popPose();
        mote(ps, b, view, v(0, 0, -.15f), .20f + .15f * wound, Metal.POWER, (.3f + .6f * wound) * k);
        for (int i = 0; i < 4; i++) {
            float out = settle((made - .25f - i * .08f) / .45f) * (1 - gone);
            if (out < .05f) {
                continue;
            }
            int s = i % 2 == 0 ? 1 : -1;
            Vector3f root = v(s * .19f, i < 2 ? .19f : -.14f, -.02f), rest = restAt(i, age), hand = new Vector3f(root).lerp(rest, out);
            float act = i == 3 ? 0 : since[i] < 3 ? since[i] / 3 : 1 - ramp(since[i], 4, 11);
            act = act * act * (3 - 2 * act);
            Vector3f way = new Vector3f(rest).sub(root).normalize();
            if (act > .01f) {
                hand.lerp(reached[i], act);
                way = new Vector3f(reached[i]).sub(root).normalize();
            }
            float far = root.distance(hand), bone = Math.max(.56f, far * .53f);
            // The elbow out, and up for the two above, down for the others
            Vector3f mid = new Vector3f(root).add(hand).mul(.5f), out2 = v(s * .8f, i < 2 ? .75f : -.75f, -.5f).normalize();
            Vector3f dir = new Vector3f(hand).sub(root).normalize();
            out2.sub(new Vector3f(dir).mul(out2.dot(dir))).normalize();
            Vector3f elbow = mid.add(out2.mul(Mth.sqrt(Math.max(0, bone * bone - far * far * .25f))));
            limb(ps, b, upperArm, root, elbow, lit, light);
            limb(ps, b, foreArm, elbow, hand, lit, light);
            at(ps, joint, b, root, 1.1f, lit, light);
            at(ps, joint, b, elbow, 1.25f, lit, light);
            Vector3f along = i == 3 ? v(0, 0, 1) : act > .3f ? way : new Vector3f(hand).sub(elbow).normalize().lerp(v(-s * .2f, i < 2 ? -.2f : .4f, 1), .6f).normalize();
            ps.pushPose();
            ps.translate(hand.x, hand.y, hand.z);
            if (i == 3) {
                ps.mulPose(Axis.YP.rotation(-.45f));
                ps.mulPose(Axis.XP.rotation(-.55f));
                ps.translate(0, .06f, .10f);
                tome.draw(ps, b, lit, light);
                page.draw(ps, b, light);
                // A leaf turned every so often, and what is read out of it, rising
                float t = Math.min(1, since[3] / 10);
                if (t < 1) {
                    ps.pushPose();
                    ps.translate(0, .045f, 0);
                    ps.mulPose(Axis.ZP.rotation(.2f + t * 2.7f));
                    BossMesh.box(SteamLook.of(b, Metal.GOLD.texture()), ps.last(), v(.11f, 0, 0), v(.11f, 0, 0), v(0, .002f, 0), v(0, 0, .16f), 0xFFF6EBD2, light);
                    ps.popPose();
                }
                ring(ps, b, Metal.SCRIPT, v(0, .16f + .02f * Mth.sin(age * .1f), 0), v(Mth.cos(age * .04f), 0, Mth.sin(age * .04f)), v(-Mth.sin(age * .04f), 0, Mth.cos(age * .04f)), .13f, .21f, 2,
                        BossMesh.glow(Metal.BRIGHT, .8f * out), BossMesh.glow(Metal.POWER, .8f * out));
            } else {
                com.waylays.arcanes.client.render.BoneRender.alignUp(ps, along);
                ps.scale(1.35f, 1.35f, 1.35f);
                if (i < 2) {
                    fistHead.draw(ps, b, Metal.lit(.2f + .7f * wound + .6f * act), light);
                } else {
                    catcher.draw(ps, b, lit, light);
                    for (int f = 0; f < 4; f++) {
                        ps.pushPose();
                        ps.mulPose(Axis.YP.rotation(f * Mth.HALF_PI + .5f));
                        ps.translate(.04f, .02f, 0);
                        ps.mulPose(Axis.ZP.rotation(-.55f + .75f * act));
                        finger.draw(ps, b, lit, light);
                        ps.popPose();
                    }
                }
            }
            ps.popPose();
            if (i < 3 && since[i] < 8 && since[i] >= 2) {
                float t = (since[i] - 2) / 6;
                Vector3f at = reached[i];
                Vector3f u = BossMesh.across(way), w = new Vector3f(way).cross(u);
                ring(ps, b, BossMesh.GLOW, at, u, w, .15f + t * .7f, .3f + t * .95f, 1, 0, BossMesh.glow(i == 2 ? Metal.POWER : Metal.SPARK, (1 - t) * .9f));
                mote(ps, b, view, at, .8f * (1 - t), i == 2 ? Metal.POWER : Metal.SPARK, 1 - t);
            }
        }
        // Steam let off as it hurries
        for (int i = 0; i < 4; i++) {
            float t = (age * (.02f + .03f * wound) + i * .25f) % 1;
            int s = i % 2 == 0 ? 1 : -1;
            steam(ps, b, view, v(s * (.2f + t * .3f), .25f + t * .7f, -.15f - t * .25f), .10f + .28f * t, i + t, (.10f + .30f * wound) * Mth.sin(t * Mth.PI) * k, light);
        }
    }

    /** A bone of an arm (made one long, up Y), from {@code a} to {@code c}. */
    private static void limb(PoseStack ps, MultiBufferSource b, Piece piece, Vector3f a, Vector3f c, int tint, int light) {
        ps.pushPose();
        ps.translate(a.x, a.y, a.z);
        com.waylays.arcanes.client.render.BoneRender.alignUp(ps, new Vector3f(c).sub(a).normalize());
        ps.scale(1.25f, Math.max(.01f, a.distance(c)), 1.25f);
        piece.draw(ps, b, tint, light);
        ps.popPose();
    }

    private static void at(PoseStack ps, Piece piece, MultiBufferSource b, Vector3f at, float s, int tint, int light) {
        ps.pushPose();
        ps.translate(at.x, at.y, at.z);
        ps.scale(s, s, s);
        piece.draw(ps, b, tint, light);
        ps.popPose();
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

    /** The laser from {@code a} to {@code e}, {@code since} ticks after it was fired. */
    static void laser(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f a, Vector3f e, float since) {
        float k = 1 - ramp(since, 3, 11);
        if (k <= .01f) {
            return;
        }
        Vector3f eye = view.eye(), way = new Vector3f(e).sub(a);
        float len = Math.max(.1f, way.length()), w = (.5f + .5f * ramp(since, 0, 1.5f)) * k;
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
        mote(ps, b, view, a, .9f * k, Metal.BRIGHT, k);
        mote(ps, b, view, e, 1.6f * k, Metal.POWER, k);
        mote(ps, b, view, e, .7f * k, 0xFFFFFF, k);
        for (int i = 0; i < 10; i++) {
            float an = hash(i * 3) * Mth.TWO_PI, t = since / 11, d = t * (.5f + hash(i * 7) * 1.2f);
            Vector3f at = new Vector3f(e).add(new Vector3f(u).mul(Mth.cos(an) * d)).add(new Vector3f(q).mul(Mth.sin(an) * d)).sub(new Vector3f(way).mul(d * .6f)).add(0, -t * t * .6f, 0);
            mote(ps, b, view, at, .12f * (1 - t), Metal.SPARK, 1 - t);
        }
    }

    /** The cut the blade leaves in the air: an arc about {@code at}, across {@code look}, one way then the other ({@code hand}). */
    static void slash(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f at, Vector3f look, int hand, float since) {
        float head = ramp(since, 0, 3), tail = ramp(since, 1.5f, 8), k = 1 - ramp(since, 4, 9);
        if (k <= .01f || head - tail < .01f) {
            return;
        }
        Vector3f fwd = new Vector3f(look).normalize(), right = new Vector3f(fwd).cross(Y);
        right = right.lengthSquared() < 1.0E-4f ? v(1, 0, 0) : right.normalize();
        Vector3f up = new Vector3f(right).cross(fwd);
        float s = hand % 2 == 0 ? 1 : -1, lean = hand % 3 == 0 ? .55f : hand % 3 == 1 ? -.35f : .1f;
        Vector3f across = new Vector3f(right).mul(Mth.cos(lean) * s).add(new Vector3f(up).mul(Mth.sin(lean)));
        int n = 26;
        float from = 1.35f - 2.7f * tail, to = 1.35f - 2.7f * head;
        VertexConsumer c = light(b, BossMesh.GLOW);
        float[][] bands = {{1.7f, 3.9f, 0}, {3.3f, 4.3f, 1}, {3.85f, 4.12f, 2}};
        for (float[] band : bands) {
            Vector3f pa = null, pb = null;
            int pc = 0;
            for (int i = 0; i <= n; i++) {
                float t = (float) i / n, a = Mth.lerp(t, from, to), thin = Mth.sin(Math.min(1, t * 1.15f) * Mth.PI * .5f), taper = Mth.sqrt(Math.max(0, 1 - a * a / 2.1f));
                Vector3f d = new Vector3f(fwd).mul(Mth.cos(a)).add(new Vector3f(across).mul(Mth.sin(a)));
                float r1 = band[1], r0 = Mth.lerp(thin * taper, band[1], band[0]);
                Vector3f ia = new Vector3f(at).add(new Vector3f(d).mul(r0)), ib = new Vector3f(at).add(new Vector3f(d).mul(r1));
                int col = band[2] == 0 ? BossMesh.glow(Metal.POWER, k * thin * .55f) : band[2] == 1 ? BossMesh.glow(Metal.BRIGHT, k * thin * .8f) : BossMesh.glow(Metal.SPARK, k * thin);
                if (pa != null) {
                    BossMesh.quad2(c, ps.last(), pa, ia, ib, pb, .5f, .5f, .5f, .5f, .5f, band[2] == 2 ? .5f : .9f, .5f, band[2] == 2 ? .5f : .9f, pc, col, FULL);
                }
                pa = ia;
                pb = ib;
                pc = col;
            }
        }
        for (int i = 0; i < 9; i++) {
            float a = 1.2f - 2.4f * hash(i * 7), t = ramp(since, 1 + i * .25f, 9);
            Vector3f d = new Vector3f(fwd).mul(Mth.cos(a)).add(new Vector3f(across).mul(Mth.sin(a)));
            mote(ps, b, view, new Vector3f(at).add(d.mul(3.9f + t)), .13f * (1 - t), Metal.SPARK, head > .3f ? 1 - t : 0);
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

    static void circuits(PoseStack ps, MultiBufferSource b, WaterMesh.View view, List<Vector3f> p, float[] since, float gone, float pulse, List<Vector3f> hit, float age, int light) {
        boolean closed = p.size() >= SteamScene.PYLONS;
        float k = 1 - gone;
        Vector3f eye = view.eye();
        for (int i = 0; i < p.size(); i++) {
            Vector3f at = p.get(i);
            ps.pushPose();
            ps.translate(at.x, at.y, at.z);
            pylon(ps, b, new WaterMesh.View(view.camera(), new Vector3f(eye).sub(at)), since[i], gone, closed ? .5f + .5f * pulse : .25f, age, i, light);
            ps.popPose();
            if (i > 0) {
                line(ps, b, eye, p.get(i - 1), at, ramp(since[i], 5, 14), k * (.75f + .25f * pulse), age, i * 41);
            }
        }
        if (!closed) {
            return;
        }
        float in = ramp(since[2], 9, 20);
        line(ps, b, eye, p.get(2), p.get(0), ramp(since[2], 9, 18), k * (.75f + .25f * pulse), age, 7);
        Vector3f mid = new Vector3f(p.get(0)).add(p.get(1)).add(p.get(2)).div(3);
        float r = Math.max(1.5f, Math.min(mid.distance(p.get(0)), Math.min(mid.distance(p.get(1)), mid.distance(p.get(2)))));
        circuit(ps, b, new Vector3f(mid).add(0, .045f, 0), r * 1.15f * in, age * .008f, BossMesh.glow(Metal.POWER, (.45f + .5f * pulse) * k * in));
        for (int i = 0; i < 3; i++) {
            Vector3f h = new Vector3f(p.get(i)).add(0, 2.05f, 0);
            // A thread of light from each stone to the middle, where the power gathers
            RitualMesh.shaft(light(b, BossMesh.BEAM), ps.last(), eye, h, new Vector3f(mid).add(0, 1.4f, 0), .09f, BossMesh.glow(Metal.POWER, .5f * k * in), FULL);
            for (Vector3f t : hit) {
                bolt(ps, b, eye, h, t, .05f, .5f, i * 13 + (int) (t.x * 7), age, pulse * k);
            }
        }
        for (Vector3f t : hit) {
            mote(ps, b, view, t, 1.2f * pulse, Metal.POWER, pulse * k);
        }
        Vector3f core = new Vector3f(mid).add(0, 1.4f, 0);
        mote(ps, b, view, core, (.6f + .9f * pulse) * in, Metal.POWER, k * in);
        mote(ps, b, view, core, (.25f + .3f * pulse) * in, Metal.BRIGHT, k * in);
        float c = Mth.cos(age * .05f), s = Mth.sin(age * .05f);
        ring(ps, b, Metal.SCRIPT, core, v(c, .2f, s), v(-s, .1f, c), .55f * in, .78f * in, 3, BossMesh.glow(Metal.BRIGHT, .8f * k), BossMesh.glow(Metal.POWER, .8f * k));
    }
}
