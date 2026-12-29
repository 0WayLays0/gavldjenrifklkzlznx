package com.waylays.arcanes.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/**
 * Trap Magic drawn as the game would build it: under each trap a magic circle in the game's pixels, and in it a figure that says
 * what it does (a wreath of thorns, a hexagon its strength runs out of, a star of blades, an eye struck out, a jaw, squares
 * within squares, three swollen lobes, a coiled leech, an eight-sided plate, a spider), and on it the thing itself in square
 * blocks, low while it waits, up all at once when it springs. Plain numbers only: the renderer says where and when.
 */
public final class TrapArt {
    /** In {@code TrapScene.Kind} order. */
    private static final String[] MARKS = {"snare", "hex", "bleed", "soot", "rust", "echo", "plague", "leech", "mine", "web_heart", "wire", "dart"};
    private static final ResourceLocation[] MARK = new ResourceLocation[MARKS.length];
    private static final ResourceLocation METAL = id("metal"), RUST = id("rust"), FLESH = id("flesh"), VENOM = id("venom"), SOOT = id("soot"),
            VINE = ArcanesOublies.id("textures/entity/wood/vine.png"), WHITE = ArcanesOublies.id("textures/entity/umbra/white.png");
    private static final int FULL = 0xF000F0, W = 0xFFFFFFFF;
    private static final float TAU = Mth.TWO_PI, PX = Blocky.PX;

    static {
        for (int i = 0; i < MARKS.length; i++) {
            MARK[i] = id("mark_" + MARKS[i]);
        }
    }

    private TrapArt() {}

    private static ResourceLocation id(String name) {
        return ArcanesOublies.id("textures/entity/trap/" + name + ".png");
    }

    static ResourceLocation mark(int kind) {
        return MARK[Mth.clamp(kind, 0, MARK.length - 1)];
    }

    private static VertexConsumer solid(MultiBufferSource b, ResourceLocation t) {
        return b.getBuffer(RenderType.entityCutoutNoCull(t));
    }

    private static float sin(float a) {
        return Mth.sin(a);
    }

    private static float cos(float a) {
        return Mth.cos(a);
    }

    private static Vector3f ring(float a, float r, float y) {
        return new Vector3f(sin(a) * r, y, -cos(a) * r);
    }

    private static int rgb(int c, float light) {
        return Blocky.shade(0xFF000000 | c, light);
    }

    /** How far up what is in the ground has come, {@code since} ticks after the trap sprang (0 before): up in three ticks, a hair too far, held, then down. */
    public static float up(float since) {
        if (since < 0) {
            return 0;
        }
        float t = Math.min(1, since / 3);
        float rise = t * (2 - t) + .12f * sin(Math.min(1, since / 8) * Mth.PI);
        return rise * (1 - BossMesh.ramp(since, 18, 27));
    }

    /**
     * The mark on the ground: {@code size} across, {@code seen} (0 to 1) of it; brighter by {@code flare}, and then a wave of
     * the same circle runs out of it.
     */
    public static void ground(PoseStack ps, MultiBufferSource b, int kind, float size, float seen, float flare, int tint) {
        // The circle runs round the figure, whose size is the thing's: eight pixels wider on every side
        size *= kind == 8 || kind >= 10 ? 40 / 24f : 64 / 48f;
        int a = Math.round(255 * Mth.clamp(seen + flare, 0, 1));
        if (a <= 2) {
            return;
        }
        Blocky.ground(BossMesh.ground(b, mark(kind)), ps.last(), 0, .025f, 0, size / 2, 0, FULL, a << 24 | tint & 0xFFFFFF);
        if (flare > .02f) {
            float wave = size / 2 * (1 + 1.5f * (1 - flare));
            Blocky.ground(BossMesh.light(b, mark(kind)), ps.last(), 0, .035f, 0, size / 2, 0, FULL, BossMesh.glow(tint, flare));
            Blocky.ground(BossMesh.light(b, mark(kind)), ps.last(), 0, .03f, 0, wave, 0, FULL, BossMesh.glow(tint, .55f * flare));
        }
    }

    /** Little square motes thrown up when the trap springs, falling back. */
    public static void burst(PoseStack ps, MultiBufferSource b, float since, float reach, int colour, int seed) {
        if (since < 0 || since > 22) {
            return;
        }
        VertexConsumer c = solid(b, WHITE);
        float t = since / 20;
        for (int i = 0; i < 26; i++) {
            float a = Blocky.hash(seed + i * 5) * TAU, out = reach * (.25f + .9f * Blocky.hash(seed + i * 5 + 1)) * (1 - (1 - Math.min(1, t)) * (1 - Math.min(1, t)));
            float v = .9f + 1.6f * Blocky.hash(seed + i * 5 + 2), y = v * 2.2f * t - 3.2f * t * t;
            float s = PX * (Blocky.hash(seed + i * 5 + 3) < .4f ? 1.1f : .7f) * (1 - .5f * t);
            if (y > 0) {
                Blocky.box(c, ps.last(), sin(a) * out, y, cos(a) * out, s, s, s, FULL, rgb(colour, .7f + .6f * Blocky.hash(seed + i)), i);
            }
        }
    }

    /**
     * What lies in wait on the mark: {@code size} the mark's width, {@code since} it sprang (negative before), {@code show} how much of it is
     * there (it comes and goes).
     */
    public static void thing(PoseStack ps, MultiBufferSource b, int kind, float size, float age, float since, float show, int colour, int light, int seed) {
        float up = up(since) * show;
        switch (kind) {
            case 0 -> brambles(ps, b, size, age, up, show, light, seed);
            case 1 -> shards(ps, b, size, age, up, show, light);
            case 2 -> blades(ps, b, size, up, show, light, seed);
            case 3 -> soot(ps, b, size, age, since, up, show, light, seed);
            case 4 -> jaw(ps, b, size, since, show, light);
            case 5 -> echoes(ps, b, size, age, since, show, light);
            case 6 -> lobes(ps, b, size, age, since, up, show, light, seed);
            case 7 -> leech(ps, b, size, age, since, show, light, seed);
            case 8 -> mine(ps, b, size, age, since, show, colour, light);
            case 10 -> wire(ps, b, size, age, since, show, light);
            case 11 -> dart(ps, b, since, show, light, seed);
            default -> {
            }
        }
    }

    /** Eight stems lying in the wreath; sprung, they whip up and close over the middle, thorns out. */
    private static void brambles(PoseStack ps, MultiBufferSource b, float size, float age, float up, float show, int light, int seed) {
        VertexConsumer c = solid(b, VINE);
        for (int k = 0; k < 8; k++) {
            float a = k * TAU / 8 + .2f, turn = k % 2 == 0 ? 1 : -1;
            Vector3f[] p = new Vector3f[8];
            for (int i = 0; i < p.length; i++) {
                float u = i / (p.length - 1f);
                float r = size * Mth.lerp(up, .36f, .36f - .30f * u), at = a + turn * u * Mth.lerp(up, .75f, 1.1f);
                float y = -.03f + up * 1.35f * u * (1.35f - .35f * u) + (1 - up) * .07f * sin(u * Mth.PI);
                p[i] = ring(at, r + .03f * sin(age * .15f + k + i) * up, y * show);
            }
            Blocky.limb(c, ps.last(), p, .11f, .05f, light, k % 2 == 0 ? W : 0xFFD8E8C8, seed + k * 7);
            for (int i = 1; i < p.length - 1; i++) {
                float s = (.07f + .10f * up) * show;
                Vector3f out = ring(a + i * 2.1f, s, s * .7f).add(p[i]);
                Blocky.thorn(c, ps.last(), p[i], out, .045f, light, 0xFFB08A60, seed + k * 11 + i);
            }
        }
    }

    /** Six violet shards at the hexagon's corners, points down; sprung, they rise and lean in, and sink again. */
    private static void shards(PoseStack ps, MultiBufferSource b, float size, float age, float up, float show, int light) {
        VertexConsumer c = solid(b, WHITE);
        for (int k = 0; k < 6; k++) {
            float a = k * TAU / 6;
            float y = (.10f + .03f * sin(age * .07f + k) + up * (.75f + .15f * (k % 2))) * show, r = size * (.47f - .20f * up);
            Vector3f mid = ring(a, r, y + .12f), low = ring(a, r * .94f, y - .04f - .18f * up);
            for (int j = 0; j < 3; j++) {
                float w = PX * (1.5f - .5f * j) * show;
                Vector3f at = new Vector3f(mid).lerp(low, j / 2f);
                Blocky.box(c, ps.last(), at.x, at.y, at.z, w, .05f + .05f * up, w, FULL, new int[]{0xFFD0A8FF, 0xFF9A62F0, 0xFF6A3AB8}[j], k * 3 + j);
            }
        }
    }

    /** Five blades folded into the star, their backs just out of the ground; sprung, they stand up all together. */
    private static void blades(PoseStack ps, MultiBufferSource b, float size, float up, float show, int light, int seed) {
        VertexConsumer c = solid(b, METAL);
        for (int k = 0; k < 5; k++) {
            float a = k * TAU / 5;
            Vector3f foot = ring(a, size * .16f, -.02f), out = ring(a, size * .47f, .03f * show);
            Vector3f tip = new Vector3f(out).lerp(ring(a, size * .30f, 1.25f), up);
            Vector3f y = new Vector3f(tip).sub(foot);
            float len = y.length();
            y.div(len);
            Vector3f x = ring(a + TAU / 4, 1, 0), z = new Vector3f(x).cross(y).normalize();
            for (int j = 0; j < 5; j++) {
                float u = (j + .5f) / 5, w = PX * new float[]{1.2f, 2f, 1.7f, 1.2f, .6f}[j] * show;
                Vector3f at = new Vector3f(foot).lerp(tip, u);
                Blocky.box(c, ps.last(), at.x, at.y, at.z, x, y, z, w, len / 10 + .003f, PX * .5f, (seed + j & 15) * PX, j * .2f, true, true, light, j == 4 ? 0xFFF4F8FF : W);
                // The edge, wet
                Blocky.box(c, ps.last(), at.x + x.x * w, at.y + x.y * w, at.z + x.z * w, x, y, z, PX * .4f, len / 10, PX * .35f, 0, 0, true, true, light, up > .1f ? 0xFFC83038 : 0xFFE8EEF8);
            }
        }
    }

    /** A squat bomb of soot on the eye's pupil, its fuse alight; sprung, it is gone, and square smoke rolls out. */
    private static void soot(PoseStack ps, MultiBufferSource b, float size, float age, float since, float up, float show, int light, int seed) {
        if (since < 0) {
            VertexConsumer c = solid(b, SOOT);
            Blocky.box(c, ps.last(), 0, .10f * show, 0, .13f, .10f * show, .13f, light, W, seed);
            Blocky.box(c, ps.last(), 0, .22f * show, 0, .06f, .03f, .06f, light, 0xFFC0B8D0, seed + 3);
            VertexConsumer w = solid(b, WHITE);
            Blocky.box(w, ps.last(), .03f, .29f * show, 0, PX * .4f, .05f, PX * .4f, light, 0xFF8A6A40, 1);
            float spark = .6f + .4f * sin(age * .7f);
            Blocky.box(w, ps.last(), .03f, .35f * show, 0, PX * .6f * spark, PX * .6f * spark, PX * .6f * spark, FULL, 0xFFFFC040, 2);
            return;
        }
        VertexConsumer c = solid(b, SOOT);
        float t = Math.min(1, since / 38);
        for (int i = 0; i < 34; i++) {
            float a = Blocky.hash(seed + i * 4) * TAU, far = 3.3f * (float) Math.sqrt(Blocky.hash(seed + i * 4 + 1));
            float go = 1 - (float) Math.pow(1 - Math.min(1, since / 14), 3);
            float s = (.20f + .34f * Blocky.hash(seed + i * 4 + 2)) * Math.min(1, since / 4) * (1 - BossMesh.ramp(t, .55f, 1)) * show;
            if (s > .02f) {
                Blocky.puff(c, ps.last(), sin(a) * far * go, .25f + (.3f + 1.5f * Blocky.hash(seed + i * 4 + 3)) * go * (.6f + .6f * t), cos(a) * far * go, s, s * .85f, s, light, i % 4 == 0 ? 0xFFC8C0D8 : W,
                        seed + i);
            }
        }
    }

    /** A jaw trap of rusted iron, open flat; sprung, its two halves snap together, tooth between tooth. */
    private static void jaw(PoseStack ps, MultiBufferSource b, float size, float since, float show, int light) {
        VertexConsumer c = solid(b, RUST);
        PoseStack.Pose p = ps.last();
        float shut = since < 0 ? 0 : Math.min(1, since / 2.2f) * (1 - .12f * (1 - Math.min(1, since / 7)) * Math.abs(sin(since * 1.5f)));
        float sink = -.35f * BossMesh.ramp(since, 20, 29) - .12f * (1 - show), r = size * .43f, lift = Mth.lerp(shut, .10f, 1.45f);
        // The plate it is set off by, the bar across, the springs at either end
        Blocky.box(c, p, 0, .05f + sink - .03f * Math.min(1, Math.max(0, since)), 0, .16f, .025f, .16f, light, 0xFFFFE8D0, 3);
        Blocky.box(c, p, 0, .025f + sink, 0, r + .08f, .025f, .045f, light, 0xFFC8B0A0, 5);
        for (int s = -1; s <= 1; s += 2) {
            Blocky.box(c, p, s * (r + .06f), .08f + sink, 0, .07f, .08f, .11f, light, 0xFFE0D0C0, 7 + s);
        }
        int n = 9;
        for (int s = -1; s <= 1; s += 2) {
            Vector3f before = null;
            for (int i = 0; i <= n; i++) {
                float a = Mth.PI * i / n, out = sin(a) * size * .36f;
                Vector3f at = new Vector3f(-cos(a) * r, .06f + sink + sin(lift) * out, s * (cos(lift) * out + .015f));
                if (before != null) {
                    Blocky.beam(c, p, before, at, .085f, .02f, light, i % 2 == 0 ? W : 0xFFE8D8CC, i * 3);
                }
                if (i > 0 && i < n) {
                    // Each half's teeth fall between the other's
                    float shift = s * r / n * .5f;
                    Vector3f root = new Vector3f(at).add(shift, 0, 0), dir = new Vector3f(0, cos(lift) * .4f + sin(lift) * .25f, -s * (sin(lift) + cos(lift) * .8f));
                    Blocky.thorn(c, p, root, new Vector3f(dir).mul(.20f).add(root), .06f, light, 0xFFFFD8B8, i);
                }
                before = at;
            }
        }
    }

    /** A chime of four crystals; each time it springs, a square frame leaps off the mark, then another a beat later, wider. */
    private static void echoes(PoseStack ps, MultiBufferSource b, float size, float age, float since, float show, int light) {
        VertexConsumer c = solid(b, WHITE);
        for (int k = 0; k < 4; k++) {
            float ringing = since >= 0 && since < 20 ? .05f * sin(since * 2.4f) * (1 - since / 20) : 0;
            Vector3f at = ring(k * TAU / 4, size * .47f + ringing, 0);
            for (int j = 0; j < 3; j++) {
                float w = PX * (1.3f - .35f * j) * show;
                Blocky.box(c, ps.last(), at.x, (.05f + .10f * j) * show, at.z, w, .05f, w, FULL, new int[]{0xFF5A48B0, 0xFF8A78E6, 0xFFDCD2FF}[j], k + j);
            }
        }
        for (int e = 0; e < 3; e++) {
            float t = (since - e * 4) / 14;
            if (since < 0 || t <= 0 || t >= 1) {
                continue;
            }
            float r = size * (.32f + .28f * e) * (.6f + .5f * t), y = .1f + (1.1f - .25f * e) * (1 - (1 - t) * (1 - t)), w = PX * 1.1f * (1 - t);
            ps.pushPose();
            ps.mulPose(com.mojang.math.Axis.YP.rotation(e * TAU / 8));
            for (int s = -1; s <= 1; s += 2) {
                Blocky.box(c, ps.last(), 0, y, s * r, r + w, w, w, FULL, e == 0 ? 0xFFF0EAFF : 0xFFB8A8FF, 1);
                Blocky.box(c, ps.last(), s * r, y, 0, w, w, r - w, FULL, e == 0 ? 0xFFF0EAFF : 0xFFB8A8FF, 2);
            }
            ps.popPose();
        }
    }

    /** Three swollen pods, breathing; sprung, they burst and their spores drift up. */
    private static void lobes(PoseStack ps, MultiBufferSource b, float size, float age, float since, float up, float show, int light, int seed) {
        VertexConsumer c = solid(b, VENOM);
        float burst = since < 0 ? 0 : Math.min(1, since / 3);
        for (int k = 0; k < 3; k++) {
            float a = k * TAU / 3, breath = 1 + .08f * sin(age * .12f + k * 2);
            Vector3f at = ring(a, size * .25f, 0);
            float w = .15f * breath * (1 + .5f * burst), h = .12f * breath * (1 - .75f * burst) * show;
            Blocky.box(c, ps.last(), at.x, h, at.z, w, h, w, light, 0xFFE8F0D0, seed + k);
            Blocky.box(c, ps.last(), at.x, h * 2 + .03f, at.z, w * .6f, .04f, w * .6f, light, burst > 0 ? 0xFF506020 : W, seed + k + 9);
            Blocky.beam(c, ps.last(), new Vector3f(0, .02f, 0), new Vector3f(at).setComponent(1, .03f), .07f, light, 0xFFA8B880, seed + k + 20);
        }
        if (since >= 0) {
            VertexConsumer w = solid(b, WHITE);
            for (int i = 0; i < 30; i++) {
                float t = Mth.frac(Blocky.hash(seed + i) + since * .018f), a = Blocky.hash(seed + i + 40) * TAU + t * 2;
                float r = .15f + .8f * Blocky.hash(seed + i + 80) * (.4f + t), s = PX * .6f * (1 - t) * Math.min(1, since / 4) * (1 - BossMesh.ramp(since, 40, 60)) * show;
                if (s > .004f) {
                    Blocky.box(w, ps.last(), sin(a) * r, .1f + 1.5f * t, cos(a) * r, s, s, s, FULL, i % 3 == 0 ? 0xFFE8FF90 : 0xFF9AD040, i);
                }
            }
        }
    }

    /** The leech itself, coiled, its ribs passing along it; sprung, it uncoils up, its mouth open, and is gone after its prey. */
    private static void leech(PoseStack ps, MultiBufferSource b, float size, float age, float since, float show, int light, int seed) {
        float go = since < 0 ? 0 : Math.min(1, since / 5), gone = 1 - BossMesh.ramp(since, 8, 14);
        if (gone * show <= .02f) {
            return;
        }
        int n = 22;
        Vector3f[] p = new Vector3f[n];
        for (int i = 0; i < n; i++) {
            float u = i / (n - 1f), a = 1 + u * TAU * Mth.lerp(go, 1.55f, .5f) + age * .01f, r = size * Mth.lerp(go, .10f + .30f * (1 - u), .22f * (1 - u));
            p[i] = ring(a, r, (.06f + go * 1.3f * u * u + .012f * sin(age * .3f - i * .9f)) * show);
        }
        VertexConsumer c = solid(b, FLESH);
        for (int i = 0; i < n - 1; i++) {
            float u = i / (n - 2f), w = (.05f + .08f * sin(u * Mth.PI * .9f + .25f)) * (1 + .18f * sin(age * .3f - i * .9f)) * gone * 1.6f;
            Blocky.beam(c, ps.last(), p[i], p[i + 1], w, .02f, light, i % 3 == 0 ? 0xFFFFC8C8 : W, seed + i);
        }
        Vector3f head = p[n - 1], dir = new Vector3f(head).sub(p[n - 2]).normalize();
        for (int k = 0; k < 6; k++) {
            Vector3f[] f = Blocky.frame(dir);
            float a = k * TAU / 6, open = .07f + .06f * go;
            Vector3f root = new Vector3f(f[0]).mul(cos(a) * open).add(new Vector3f(f[1]).mul(sin(a) * open)).add(head);
            Blocky.thorn(solid(b, WHITE), ps.last(), root, new Vector3f(dir).mul(.10f * gone).add(root), .035f, light, 0xFFF4E4D0, k);
        }
    }

    /** A plate with a stone in it, the colour of its curse, blinking; sprung, a square column of that colour. */
    private static void mine(PoseStack ps, MultiBufferSource b, float size, float age, float since, float show, int colour, int light) {
        VertexConsumer m = solid(b, METAL);
        float down = since < 0 ? 0 : 1;
        Blocky.box(m, ps.last(), 0, .03f * show, 0, .22f, .03f * show, .22f, light, 0xFFB0B4C0, 3);
        Blocky.box(m, ps.last(), 0, .03f * show, 0, .29f, .02f * show, .14f, light, 0xFF9094A0, 5);
        Blocky.box(m, ps.last(), 0, .03f * show, 0, .14f, .02f * show, .29f, light, 0xFF9094A0, 7);
        VertexConsumer w = solid(b, WHITE);
        float blink = .65f + .35f * (Mth.frac(age / 30) < .2f ? 1 : 0);
        Blocky.box(w, ps.last(), 0, (.075f - .03f * down) * show, 0, .09f, .035f, .09f, FULL, rgb(colour, blink), 1);
        if (since >= 0 && since < 16) {
            float t = since / 16;
            for (int j = 0; j < 5; j++) {
                float r = .13f + .10f * j * t, y = 1.7f * t * (.3f + .2f * j), s = PX * 1.4f * (1 - t);
                for (int k = 0; k < 4; k++) {
                    Vector3f at = ring(k * TAU / 4 + j * .6f, r, y);
                    Blocky.box(w, ps.last(), at.x, at.y, at.z, s, s * 1.8f, s, FULL, rgb(colour, 1.1f - .1f * j), j + k);
                }
            }
        }
    }

    /** Two pegs and a wire between them ({@code size} apart, along x), a bell on each; sprung, the wire flies apart. */
    private static void wire(PoseStack ps, MultiBufferSource b, float size, float age, float since, float show, int light) {
        VertexConsumer v = solid(b, VINE), w = solid(b, WHITE);
        float h = size / 2, y = .24f * show, shake = since >= 0 ? .05f * sin(since * 2.2f) * Math.max(0, 1 - since / 16) : 0;
        for (int s = -1; s <= 1; s += 2) {
            Blocky.box(v, ps.last(), s * h, .15f * show, shake, .035f, .15f * show, .035f, light, 0xFFC8A070, s + 3);
            Blocky.box(w, ps.last(), s * (h - .10f), y - .07f + Math.abs(shake) * .5f, shake * 1.5f, .035f, .035f, .035f, light, 0xFFE8C860, s);
        }
        float cut = since < 0 ? 0 : Math.min(1, since / 5);
        int n = 14;
        for (int i = 0; i < n; i++) {
            float u = (i + .5f) / n * 2 - 1, from = 1 - Math.abs(u);
            float x = u * h, off = cut * from * (.25f + .5f * Blocky.hash(i)) * (i % 2 == 0 ? 1 : -1);
            float up = cut > 0 ? cut * from * 1.2f - 1.6f * cut * cut * from * (since > 5 ? Math.min(1, (since - 5) / 10) : 0) : 0;
            float yy = y - .035f * from * show + up;
            if (yy > 0) {
                Blocky.box(w, ps.last(), x, yy, off, h / n + .002f, PX * .22f, PX * .22f, FULL, i % 2 == 0 ? 0xFFF0E8D0 : 0xFFC8BCA0, i);
            }
        }
    }

    /** A hole in a small plate; sprung, a dart stands out of it, then a few more pixels of it. */
    private static void dart(PoseStack ps, MultiBufferSource b, float since, float show, int light, int seed) {
        VertexConsumer m = solid(b, METAL), w = solid(b, WHITE);
        Blocky.box(m, ps.last(), 0, .02f * show, 0, .10f, .02f * show, .10f, light, 0xFF9AB8A8, seed);
        Blocky.box(w, ps.last(), 0, .043f * show, 0, .035f, .004f, .035f, light, 0xFF08100C, 1);
        if (since < 0) {
            return;
        }
        for (int i = 0; i < 3; i++) {
            float t = (since - i * 1.2f) / 9;
            if (t <= 0 || t >= 1) {
                continue;
            }
            float a = i * TAU / 3 + seed, y = .2f + 1.9f * t, r = .06f + .22f * t;
            Vector3f at = ring(a, r, y), tail = ring(a, r * .8f, y - .30f);
            Blocky.beam(m, ps.last(), tail, at, .035f, light, W, i);
            Blocky.beam(w, ps.last(), new Vector3f(tail).lerp(at, .75f), new Vector3f(at).add(0, .06f, 0), .05f, FULL, 0xFF70E0A8, i);
            Blocky.box(w, ps.last(), tail.x, tail.y, tail.z, .045f, .04f, .045f, light, 0xFFC0FFE0, i);
        }
    }

    /**
     * What ties the plague and the leech to their prey ({@code to}, from the mark): square beads running along a line that sags, from the prey to
     * the mark ({@code back}) or the other way.
     */
    public static void thread(PoseStack ps, MultiBufferSource b, Vector3f to, float age, float show, int colour, boolean back) {
        VertexConsumer w = solid(b, WHITE);
        int n = Math.max(8, Math.round(to.length() * 5));
        for (int i = 0; i < n; i++) {
            float t = Mth.frac((i + (back ? -1 : 1) * age * .18f) / n);
            if (t < 0) {
                t += 1;
            }
            Vector3f at = new Vector3f(0, .1f, 0).lerp(to, t).add(0, -.25f * sin(t * Mth.PI) + .03f * sin(age * .3f + i), 0);
            float s = PX * (i % 3 == 0 ? 1.1f : .65f) * show * Math.min(1, 6 * Math.min(t, 1 - t));
            Blocky.box(w, ps.last(), at.x, at.y, at.z, s, s, s, FULL, rgb(colour, i % 3 == 0 ? 1.25f : .8f), i);
        }
    }

    /** The great web, {@code r} in radius: square strands from post to post, sagging between, dew on them; the spider's mark at its heart. */
    public static void web(PoseStack ps, MultiBufferSource b, float r, float age, float flare, float show, int colour, int light, int seed) {
        if (show <= .02f) {
            return;
        }
        VertexConsumer c = solid(b, WHITE);
        int spokes = 10;
        float reach = r * show;
        int silk = BossMesh.mix(0xFFD8CCE8, 0xFF000000 | colour, .35f + .5f * flare), thin = BossMesh.mix(0xFFB4A4CC, 0xFF000000 | colour, .35f + .5f * flare);
        for (int k = 0; k < spokes; k++) {
            float a = k * TAU / spokes, far = reach * (.92f + .16f * Blocky.hash(seed + k));
            Vector3f post = ring(a, far, .32f), heart = ring(a, .25f, .05f);
            Blocky.beam(c, ps.last(), heart, post, .045f, light, silk, k);
            Blocky.box(solid(b, VINE), ps.last(), post.x, .18f * show, post.z, .05f, .18f * show, .05f, light, 0xFF9A7ABA, seed + k);
            c = solid(b, WHITE);
            for (int ring = 1; ring <= 5; ring++) {
                float u = ring / 5.4f, a2 = (k + 1) * TAU / spokes, far2 = reach * (.92f + .16f * Blocky.hash(seed + (k + 1) % spokes));
                Vector3f p = new Vector3f(heart).lerp(post, u), q = ring(a2, .25f, .05f).lerp(ring(a2, far2, .32f), u), m = new Vector3f(p).add(q).mul(.46f);
                m.y = Math.max(.03f, (p.y + q.y) * .5f - .05f);
                Blocky.beam(c, ps.last(), p, m, .03f, light, thin, ring + k);
                Blocky.beam(c, ps.last(), m, q, .03f, light, thin, ring + k + 3);
                if ((ring + k) % 2 == 0) {
                    float s = PX * (.55f + .35f * flare);
                    Blocky.box(c, ps.last(), m.x, m.y - .02f, m.z, s, s, s, FULL, BossMesh.mix(0xFFB8FF70, 0xFFFFFFFF, .5f + .5f * sin(age * .1f + k + ring)), ring);
                }
            }
        }
        ground(ps, b, 9, 2.6f, show, flare * .8f, 0xFFFFFF);
    }

    /** A soft square of light over the mark, in its colour. */
    public static void shine(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float size, int colour, float k) {
        if (k > .01f) {
            RitualMesh.billboard(BossMesh.light(b, BossMesh.GLOW), ps, view, new Vector3f(0, .35f, 0), size, 0, -1, BossMesh.glow(colour, k), FULL);
        }
    }
}
