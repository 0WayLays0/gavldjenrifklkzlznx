package com.waylays.arcanes.client.render.nightmare;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.ElementFx;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.nightmare.NightmareLook.Stuff;
import com.waylays.arcanes.client.render.umbra.Dark;
import com.waylays.arcanes.client.render.umbra.VoidBody;
import com.waylays.arcanes.client.render.water.WaterMesh;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.List;

import static com.waylays.arcanes.client.render.nightmare.NightmareLook.look;
import static com.waylays.arcanes.client.render.nightmare.NightmareMesh.FULL;
import static com.waylays.arcanes.client.render.nightmare.NightmareMesh.INKS;
import static com.waylays.arcanes.client.render.nightmare.NightmareMesh.hash;
import static com.waylays.arcanes.client.render.nightmare.NightmareMesh.ramp;
import static com.waylays.arcanes.client.render.nightmare.NightmareMesh.v;

/**
 * Each of Nightmare's spells as it is seen, from plain numbers: places are from the scene's own, along the world's axes, {@code age} in ticks. What the
 * numbers are is the affair of {@link NightmareSceneRenderer}.
 */
final class NightmareArt {
    static final ResourceLocation SIGILS = ArcanesOublies.id("textures/entity/nightmare/sigils.png"), CIRCLE = ArcanesOublies.id("textures/entity/nightmare/circle.png");
    static final int ASH = 0xE9ECEF, SPIRIT = 0xBFD0CE, SORROW = 0x8FA6C8;

    private NightmareArt() {}

    private static Vector3f flat(float a) {
        return v(Mth.cos(a), 0, Mth.sin(a));
    }

    // ---------------------------------------------------------------- Crimson Fang Dance

    /** How each slash leans, from lying flat (radians). */
    private static final float[] LEANS = {.35f, -.75f, .75f, -.2f, 1.05f, -1.05f};

    /**
     * The ribbons of slashes {@code done} times struck, the last {@code since} ticks ago, the way {@code angles} (the last one, the one before... radians from X to
     * Z), round {@code heart}; and the scythe.
     */
    static void fangs(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f heart, float[] angles, int done, int first, float since, float every, float fuse, float sweep, float facing, float age, int seed) {
        for (int back = 0; back < 3; back++) {
            int k = done - 1 - back;
            float t = since + back * every;
            if (k < 0 || k >= LEANS.length || t < 0 || t > 17) {
                continue;
            }
            float side = k % 2 == 0 ? 1 : -1, lean = LEANS[k], mid = angles[back], open = ramp(t, 0, 3.2f);
            Vector3f out = flat(mid), across = flat(mid + Mth.HALF_PI).mul(Mth.cos(lean)).add(0, Mth.sin(lean), 0);
            float from = -side * 1.75f, to = Mth.lerp(open, from, side * 1.75f), left = 1 - ramp(t, 6, 17);
            for (int twin = 0; twin < 2; twin++) {
                NightmareMesh.ribbon(ps, b, new Vector3f(heart).add(0, twin * .34f - .05f, 0), out, across, from, to, 3.5f + twin * .85f, 1.25f - .35f * twin, age, left, seed + k * 3 + twin);
            }
            // The air it split
            NightmareMesh.ribbon(ps, b, heart, out, across, Mth.lerp(.35f, from, to), to, 5.0f, .16f, age, left, seed + k * 3 + 2);
            if (t < 4) {
                // The two fangs themselves, at its head
                VertexConsumer c = NightmareLook.of(b, Stuff.BLOOD);
                for (int twin = 0; twin < 2; twin++) {
                    float a = to + side * .05f, r = 3.5f + twin * .85f;
                    Vector3f dir = new Vector3f(out).mul(Mth.cos(a)).add(new Vector3f(across).mul(Mth.sin(a))), go = new Vector3f(out).mul(-Mth.sin(a) * side).add(new Vector3f(across).mul(Mth.cos(a) * side));
                    Vector3f[] s = new Vector3f[6];
                    float[] w = new float[6], h = new float[6];
                    for (int i = 0; i < 6; i++) {
                        float f = i / 5f;
                        s[i] = new Vector3f(dir).mul(r - .95f + f * 1.9f).add(new Vector3f(go).mul(-.52f * f * f)).add(heart).add(0, twin * .34f - .05f, 0);
                        w[i] = .22f * Mth.sqrt(1 - f);
                        h[i] = .055f * (1 - f) + .004f;
                    }
                    NightmareMesh.blade(c, ps.last(), s, w, h, go, 1, seed + twin);
                }
            }
        }
        if (age > fuse - 1) {
            // Both run together into a scythe, held back, then swept all the way round
            float k = ramp(age, fuse - 1, fuse + 6) * (1 - ramp(age, sweep + 9, sweep + 14)), turn = ramp(age, sweep - 1.5f, sweep + 7);
            float a = facing + 2.4f + .5f * ramp(age, fuse, sweep - 2) - turn * (Mth.TWO_PI + .9f), low = -.12f;
            Vector3f out = flat(a), go = flat(a - Mth.HALF_PI);
            NightmareMesh.scythe(ps, b, new Vector3f(heart).add(0, low, 0).add(new Vector3f(out).mul(.55f)), out, go, 7.4f, k, seed);
            float swept = Math.min(turn * (Mth.TWO_PI + .9f), 4.6f);
            if (swept > .05f) {
                float left = 1 - ramp(age, sweep + 6, sweep + 15);
                Vector3f x = v(1, 0, 0), z = v(0, 0, 1);
                NightmareMesh.ribbon(ps, b, new Vector3f(heart).add(0, low, 0), x, z, a + swept, a - .35f, 6.5f, 2.9f, age, left, seed + 31);
                NightmareMesh.ribbon(ps, b, new Vector3f(heart).add(0, low + .1f, 0), x, z, a + swept * .8f, a, 4.3f, .9f, age, left * .8f, seed + 32);
                NightmareMesh.ribbon(ps, b, new Vector3f(heart).add(0, low + .25f, 0), x, z, a + swept * .9f, a - .2f, 8.3f, .22f, age, left, seed + 33);
            }
        }
        // Drops that hang where they were flung
        VertexConsumer c = NightmareLook.of(b, Stuff.BLOOD);
        int look = look(0, 1, .3f, 1);
        for (int i = 0; i < 40; i++) {
            float born = first + i * 1.3f, t = age - born;
            if (t < 0 || t > 16) {
                continue;
            }
            float a = hash(seed + i * 3) * Mth.TWO_PI, r = 1.6f + 3.4f * hash(seed + i * 5) + t * .05f;
            NightmareMesh.ball(c, ps.last(), flat(a).mul(r).add(heart).add(0, (hash(seed + i * 7) - .4f) * 1.6f - t * t * .004f, 0), (.03f + .06f * hash(seed + i * 9)) * (1 - ramp(t, 9, 16)), look);
        }
    }

    /**
     * The field of battle: weapons of blood each slash left standing ({@code field}: x, y, z, what it is, how long it has stood), then, once the scythe has
     * swept ({@code swept} ticks ago), a hedge of blades out of the ground all round, and a wave of dust. {@code ending}: 0 to 1, all of it run back to blood.
     */
    static void battlefield(PoseStack ps, MultiBufferSource b, WaterMesh.View view, List<float[]> field, Vector3f heart, float ground, float reach, float swept, float ending, float age, int seed) {
        float left = 1 - ending;
        for (int i = 0; i < field.size(); i++) {
            float[] f = field.get(i);
            // Driven in from above, it shivers; mown, it bends away from the sweep
            float drop = 1 - ramp(f[4], 0, 3), shiver = f[4] > 3 ? .10f * Mth.sin(f[4] * 2.1f) * (float) Math.exp(-(f[4] - 3) * .28f) : 0;
            float way = (float) Mth.atan2(f[2] - heart.z, f[0] - heart.x), lean = .16f + .20f * hash(seed + i * 7) + shiver + 1.0f * ramp(swept, 0, 5);
            Vector3f up = flat(way).mul(Mth.sin(lean)).add(0, Mth.cos(lean), 0);
            NightmareMesh.weapon(ps, b, v(f[0], f[1] - .12f + drop * 2.2f, f[2]), up, flat(way + Mth.HALF_PI + hash(seed + i) - .5f), (int) f[3], (1.05f + .25f * hash(seed + i * 5)) * left * (1 - .6f * drop), age, seed + i * 11);
        }
        if (swept < 0) {
            return;
        }
        int many = 34;
        for (int i = 0; i < many; i++) {
            float a = i * Mth.TWO_PI / many + .10f * hash(seed + i), r = reach * (i % 2 == 0 ? .92f : .70f) + .5f * hash(seed + i * 3), t = swept - r * .45f + 2, k = ramp(t, 0, 3) * left;
            if (k <= .02f) {
                continue;
            }
            float tall = (1.5f + 1.3f * hash(seed + i * 9)) * k;
            Vector3f out = flat(a), root = new Vector3f(out).mul(r).add(heart.x, ground - .1f, heart.z);
            Vector3f[] spine = new Vector3f[5];
            float[] w = new float[5], h = new float[5];
            for (int s = 0; s < 5; s++) {
                float f = s / 4f;
                spine[s] = new Vector3f(root).add(new Vector3f(out).mul(tall * (.35f * f + .30f * f * f))).add(0, tall * f, 0);
                w[s] = (.17f * Mth.sqrt(1 - f) + .004f) * k;
                h[s] = (.065f * (1 - f) + .004f) * k;
            }
            NightmareMesh.blade(NightmareLook.of(b, Stuff.BLOOD), ps.last(), spine, w, h, flat(a + Mth.HALF_PI), 1, seed + 60 + i);
        }
        float t = swept / 11;
        if (t < 1) {
            float r = reach * 1.15f * (1 - (1 - t) * (1 - t));
            BossMesh.annulus(BossMesh.light(b, VoidBody.WHITE), ps.last(), v(heart.x, ground + .06f, heart.z), v(1, 0, 0), v(0, 0, 1), Math.max(0, r - 2.4f), r, 56, 1, 0, 0, 0, BossMesh.glow(0xD01828, .75f * (1 - t)), FULL, false);
            VertexConsumer dust = Dark.smoke(b);
            for (int i = 0; i < 34; i++) {
                float a = i * Mth.TWO_PI / 34 + hash(seed + i) * .15f;
                NightmareMesh.puff(dust, ps.last(), view, flat(a).mul(r).add(heart.x, ground + .35f + .5f * t, heart.z), 1.3f + 1.5f * t, Dark.puff(seed + 80 + i, .50f * (1 - t), .16f));
            }
        }
    }

    // ---------------------------------------------------------------- Devouring Nothingness

    /**
     * {@code size}: how far it draws; {@code full} (0 to 1); {@code open}: ticks since it opened (less than 0: still flying); {@code falls}: ticks since it began to fall in (less than 0: not
     * yet), over {@code over} ticks; {@code ground}: the floor under it.
     */
    static void naught(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float size, float full, float open, float falls, float over, float ground, float age, int seed) {
        float in = falls < 0 ? 0 : ramp(falls, 0, over), burst = falls < over ? -1 : falls - over;
        VertexConsumer c = NightmareLook.of(b, Stuff.NAUGHT);
        float blue = hash(seed), rise = open < 0 ? 0 : 1.35f * ramp(open, 0, 12);
        if (burst < 0) {
            float r = open < 0 ? .17f + .06f * ramp(age, 0, 8) : Mth.lerp(ramp(open, 0, 14), .23f, .95f + .75f * full) * (1 - .97f * in * in) * (1 + .025f * Mth.sin(age * .7f) * (1 + 3 * full));
            Vector3f at = v(0, rise, 0);
            if (open >= 0) {
                NightmareMesh.floor(c, ps.last(), 0, ground + .05f, 0, size * 1.35f * (1 - in), 1 / (size * 1.35f * Math.max(.02f, 1 - in)), look(full, .5f, blue, ramp(open, 0, 10)));
            }
            // What turns round it, going in, on three tilted ways
            for (int k = 0; k < 3; k++) {
                float tilt = .35f + k * 1.05f, spin = k * 2.1f + age * .015f;
                Vector3f u = v(Mth.cos(spin), Mth.sin(tilt) * .5f, Mth.sin(spin)).normalize(), w = new Vector3f(u).cross(v(Mth.sin(tilt), Mth.cos(tilt), .3f * k).normalize()).normalize();
                turning(c, ps, at, u, w, r * 1.04f, r * (2.5f + .4f * k + in * 1.2f), look(full, 1, hash(seed + k), (open < 0 ? .55f : .9f) * (k == 0 ? 1 : .6f)));
            }
            NightmareMesh.ball(Dark.plain(b), ps.last(), at, r * .985f, Dark.BLACK);
            NightmareMesh.ball(c, ps.last(), at, r, look(full, 0, blue, 1));
            // Dark grains falling into it
            VertexConsumer grain = BossMesh.see(b, VoidBody.WHITE);
            int grains = open < 0 ? 14 : 70;
            for (int i = 0; i < grains; i++) {
                float life = 22 + 16 * hash(seed + i), t = ((age * (1 + in) + hash(seed + i * 3) * life) % life) / life;
                float a = hash(seed + i * 5) * Mth.TWO_PI + t * t * 3.2f, far = Mth.lerp(t * t, open < 0 ? 1.0f : size * (.55f + .5f * hash(seed + i * 7)), r * .9f);
                Vector3f p = flat(a).mul(far).add(at).add(0, (hash(seed + i * 9) - .45f) * far * .9f, 0), q = flat(a - .10f).mul(far * 1.09f).add(at).add(0, (hash(seed + i * 9) - .45f) * far * .98f, 0);
                int col = BossMesh.argb(i % 4 == 0 ? 0xD9D8E0 : 0x08080A, ramp(t, 0, .2f) * .9f);
                NightmareMesh.band(grain, ps.last(), view.eye(), p, q, .012f + .022f * (1 - t), .004f, col, col & 0xFFFFFF);
            }
            return;
        }
        // It bursts: a shell of the dark, and a ring of it along the ground
        float t = burst / 14f, reach = (size * 1.3f + 1) * ramp(burst, 0, 9), left = 1 - ramp(burst, 4, 14);
        if (left > .01f) {
            NightmareMesh.ball(c, ps.last(), v(0, rise, 0), Math.max(.3f, reach * .8f), look(1, 0, blue, left * left * .8f));
            turning(c, ps, v(0, ground + .12f, 0), v(1, 0, 0), v(0, 0, 1), reach * .35f, reach * 1.5f, look(1, 1, blue, left));
            VertexConsumer smoke = Dark.smoke(b);
            for (int i = 0; i < 22; i++) {
                float a = i * Mth.TWO_PI / 22 + hash(seed + i);
                NightmareMesh.puff(smoke, ps.last(), view, flat(a).mul(reach).add(0, ground + .5f + .5f * hash(seed + i * 3), 0), 1.6f + t, Dark.puff(seed + i, .75f * left, 0));
            }
        }
    }

    /** A band round {@code at} in the plane of {@code u} and {@code w}, for what turns about the nothing. */
    private static void turning(VertexConsumer c, PoseStack ps, Vector3f at, Vector3f u, Vector3f w, float r0, float r1, int look) {
        int segs = 44, rings = 4;
        for (int k = 0; k < rings; k++) {
            float f0 = (float) k / rings, f1 = (float) (k + 1) / rings, a0 = Mth.lerp(f0, r0, r1), a1 = Mth.lerp(f1, r0, r1);
            for (int s = 0; s < segs; s++) {
                float x = s * Mth.TWO_PI / segs, y = (s + 1) * Mth.TWO_PI / segs, tx = (float) s / segs, ty = (float) (s + 1) / segs;
                float[][] q = {{x, a0, tx, f0}, {x, a1, tx, f1}, {y, a1, ty, f1}, {y, a0, ty, f0}};
                for (float[] e : q) {
                    Vector3f p = new Vector3f(u).mul(Mth.cos(e[0]) * e[1]).add(new Vector3f(w).mul(Mth.sin(e[0]) * e[1])).add(at);
                    com.waylays.arcanes.client.render.RenderHelper.vertex(c, ps.last(), p.x, p.y, p.z, e[2], e[3], look, FULL, 0, 1, 0);
                }
            }
        }
    }

    // ---------------------------------------------------------------- Abyss of a Thousand Shadows

    /** The hole, {@code size} wide (see shaders/core/nightmare_pit.fsh: all of its depth is worked out there). */
    static void abyss(PoseStack ps, MultiBufferSource b, float size, float shown, float ground, int seed) {
        NightmareMesh.floor(NightmareLook.of(b, Stuff.PIT), ps.last(), 0, ground + .045f, 0, size * 1.35f, 1, look(0, size / 16, hash(seed), shown));
    }

    /** What one who falls sees, {@code t} ticks into it: the shaft's wall going up about them, its mouth further and further. {@code eye} is theirs. */
    static void shaft(PoseStack ps, MultiBufferSource b, Vector3f eye, float t, float k, int seed) {
        VertexConsumer c = NightmareLook.of(b, Stuff.SHAFT);
        int look = look(1, 0, hash(seed), k), segs = 28;
        float gone = 1.3f + t * t * .030f / (1 + t * .024f), r = 2.4f;
        Vector3f n = v(0, 1, 0);
        // The dark under them first: nothing here hides anything
        for (int i = 0; i < segs; i++) {
            float a0 = i * Mth.TWO_PI / segs, a1 = (i + 1) * Mth.TWO_PI / segs;
            for (Vector3f q : new Vector3f[]{v(0, -18, 0), v(0, -18, 0), flat(a1).mul(r).add(0, -18, 0), flat(a0).mul(r).add(0, -18, 0)}) {
                NightmareMesh.corner(c, ps.last(), q.add(eye), 0, 70, look, n);
            }
        }
        float[] at = {-18, -9, -4, -1.5f, 0, 1.5f, 4, 9, 18};
        for (int i = 0; i < segs; i++) {
            float a0 = i * Mth.TWO_PI / segs, a1 = (i + 1) * Mth.TWO_PI / segs, w0 = Math.min(a0, Mth.TWO_PI - a0) * r, w1 = Math.min(a1, Mth.TWO_PI - a1) * r;
            for (int h = 0; h < at.length - 1 && at[h] < gone; h++) {
                float y0 = at[h], y1 = Math.min(at[h + 1], gone);
                NightmareMesh.corner(c, ps.last(), flat(a0).mul(r).add(0, y0, 0).add(eye), w0, gone - y0, look, n);
                NightmareMesh.corner(c, ps.last(), flat(a1).mul(r).add(0, y0, 0).add(eye), w1, gone - y0, look, n);
                NightmareMesh.corner(c, ps.last(), flat(a1).mul(r).add(0, y1, 0).add(eye), w1, gone - y1, look, n);
                NightmareMesh.corner(c, ps.last(), flat(a0).mul(r).add(0, y1, 0).add(eye), w0, gone - y1, look, n);
            }
        }
    }

    // ---------------------------------------------------------------- Requiem of the Departed

    /** {@code tolls}: how many bells have rung, the last {@code since} ticks ago; {@code knell}: ticks since the last of all (less than 0: not yet). */
    static void requiem(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float size, float shown, int tolls, float since, float knell, float ground, float age, int seed) {
        float left = knell < 0 ? 1 : 1 - ramp(knell, 4, 22), power = Math.min(1, .35f + tolls * .11f);
        VertexConsumer sign = BossMesh.see(b, SIGILS), ringSee = BossMesh.see(b, CIRCLE), ringLight = BossMesh.light(b, CIRCLE);
        float k = shown * left;
        BossMesh.pool(ringSee, ps.last(), 0, ground + .035f, 0, size * 2, age * .0035f, BossMesh.argb(0xC9D2D3, .80f * k), FULL);
        BossMesh.pool(ringLight, ps.last(), 0, ground + .045f, 0, size * 2, age * .0035f, BossMesh.glow(SPIRIT, (.16f + .30f * power * (1 - ramp(since, 0, 18))) * k), FULL);
        BossMesh.pool(ringSee, ps.last(), 0, ground + .036f, 0, size * .92f, -age * .006f, BossMesh.argb(0xC9D2D3, .55f * k), FULL);
        for (int i = 0; i < 9; i++) {
            float a = i * Mth.TWO_PI / 9 - age * .0035f, r = size * .72f;
            sigil(sign, ps, flat(a).mul(r).add(0, ground + .05f, 0), 1.15f, -a + Mth.HALF_PI, i & 7, BossMesh.argb(0xDDE5E4, .75f * k));
        }
        // The bells, hung from nothing, each at its own height, that swing when they ring
        int bells = 7;
        for (int i = 0; i < bells; i++) {
            float a = i * Mth.TWO_PI / bells + .4f + age * .0022f, r = i == 0 ? 0 : size * (.50f + .30f * hash(seed + i)), h = i == 0 ? 4.9f : 2.9f + 1.5f * hash(seed + i * 3), s = i == 0 ? 1.75f : .80f + .35f * hash(seed + i * 5);
            float ring = tolls == 0 ? 0 : Mth.sin((since - i * 1.4f) * .42f) * .62f * (float) Math.exp(-Math.max(0, since - i * 1.4f) * .055f) * (since > i * 1.4f ? 1 : 0);
            float idle = .06f * Mth.sin(age * .05f + i * 2);
            ps.pushPose();
            ps.translate(Mth.cos(a) * r, ground + h + .10f * Mth.sin(age * .045f + i), Mth.sin(a) * r);
            ps.mulPose(Axis.YP.rotation(-a));
            ps.mulPose(Axis.ZP.rotation(ring + idle));
            NightmareMesh.bell(ps, b, s, -(ring + idle) * 1.7f, SPIRIT, k * ramp(age, 4 + i * 3, 22 + i * 3));
            ps.popPose();
            if (tolls > 0 && since > i * 1.4f && since < 26 + i * 1.4f) {
                // Its sound, seen
                float t = (since - i * 1.4f) / 26;
                BossMesh.annulus(BossMesh.light(b, VoidBody.WHITE), ps.last(), v(Mth.cos(a) * r, ground + h - s, Mth.sin(a) * r), v(1, 0, 0), v(0, 0, 1), t * 2.6f * s, t * 2.6f * s + .05f, 32, 1, 0, 0,
                        BossMesh.glow(SPIRIT, .55f * (1 - t) * (1 - t) * k), 0, FULL, true);
            }
        }
        // Low mist, and ash that goes up
        VertexConsumer mist = Dark.smoke(b);
        for (int i = 0; i < 30; i++) {
            float a = hash(seed + i) * Mth.TWO_PI + age * .003f * (i % 2 == 0 ? 1 : -1), r = size * Mth.sqrt(hash(seed + i * 3));
            NightmareMesh.puff(mist, ps.last(), view, flat(a).mul(r).add(0, ground + .30f + .12f * Mth.sin(age * .04f + i), 0), 2.6f + hash(seed + i * 5), Dark.puff(seed + i, .30f * k, .95f));
        }
        NightmareMesh.ash(ps, b, v(0, ground, 0), size, 4.6f, .075f, 90, age, 1, ASH, .95f * k, seed);
        if (knell >= 0) {
            float r = (size + 1.5f) * ramp(knell, 0, 9), out = 1 - ramp(knell, 5, 20);
            VertexConsumer c = NightmareLook.of(b, Stuff.SPECTRE);
            NightmareMesh.ball(c, ps.last(), v(0, ground + .2f, 0), Math.max(.5f, r), BossMesh.argb(ASH, out * .85f));
            for (int i = 0; i < 26; i++) {
                float a = i * Mth.TWO_PI / 26;
                NightmareMesh.puff(mist, ps.last(), view, flat(a).mul(r).add(0, ground + .5f, 0), 2.1f, Dark.puff(seed + 40 + i, .55f * out, 1));
            }
        }
    }

    /** One of the eight signs, lying on the ground. */
    private static void sigil(VertexConsumer c, PoseStack ps, Vector3f at, float size, float turn, int which, int argb) {
        float u = (which & 3) / 4f, w = (which >> 2) / 2f, h = size * .5f;
        Vector3f x = flat(turn).mul(h), z = flat(turn + Mth.HALF_PI).mul(h);
        BossMesh.quad(c, ps.last(), new Vector3f(at).sub(x).sub(z), new Vector3f(at).sub(x).add(z), new Vector3f(at).add(x).add(z), new Vector3f(at).add(x).sub(z), u, w, u, w + .5f, u + .25f, w + .5f, u + .25f, w, argb, argb, FULL, BossMesh.UP);
    }

    // ---------------------------------------------------------------- Embrace of Despair

    /** {@code held}: those it has (x, y, z, how wide, how tall). */
    static void despair(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float size, float spreads, float shown, List<float[]> held, Vector3f caster, float ground, float age, int seed) {
        VertexConsumer mist = Dark.smoke(b);
        // The wave: a low wall of mist that goes out and thins
        float go = 1 - ramp(age, spreads - 4, spreads + 22);
        if (go > .01f) {
            int n = 76;
            for (int i = 0; i < n; i++) {
                float a = i * Mth.TWO_PI / n + hash(seed + i) * .1f, r = size * (.92f + .12f * hash(seed + i * 3));
                NightmareMesh.puff(mist, ps.last(), view, flat(a).mul(r).add(0, ground + .55f + .5f * hash(seed + i * 5), 0), 2.3f + 1.2f * hash(seed + i * 7), Dark.puff(seed + i, .50f * go, .68f));
            }
            for (int k = 0; k < 3; k++) {
                float r = size - k * .75f;
                if (r > .2f) {
                    BossMesh.annulus(BossMesh.light(b, VoidBody.WHITE), ps.last(), v(0, ground + .07f, 0), v(1, 0, 0), v(0, 0, 1), Math.max(0, r - .5f), r, 48, 1, 0, 0, 0, BossMesh.glow(SORROW, (.5f - .13f * k) * go), FULL, false);
                }
            }
        }
        // Round the one it came from
        if (caster != null) {
            for (int i = 0; i < 9; i++) {
                float a = i * Mth.TWO_PI / 9 + age * .02f;
                NightmareMesh.puff(mist, ps.last(), view, flat(a).mul(1.0f).add(caster).add(0, .35f + .25f * Mth.sin(age * .05f + i), 0), 1.35f, Dark.puff(seed + 90 + i, .46f * shown, .55f));
            }
        }
        // Small lights that go out as they fall
        for (int i = 0; i < 80; i++) {
            float life = 44 + 34 * hash(seed + i), t = ((age + hash(seed + i * 3) * life) % life) / life, a = hash(seed + i * 5) * Mth.TWO_PI, r = Math.min(size, 11) * Mth.sqrt(hash(seed + i * 7));
            float dim = Mth.sin(t * Mth.PI) * (1 - t) * 1.6f * shown;
            Vector3f p = flat(a).mul(r).add(0, ground + 3.1f * (1 - t) * (.5f + .5f * hash(seed + i * 9)) + .1f, 0);
            ElementFx.bloom(ps, b, view, p, .10f + .06f * hash(seed + i * 11), i % 5 == 0 ? 0xDCE6FF : SORROW, dim);
        }
        // What weighs on each: threads that hang from a grey over their head
        VertexConsumer thread = BossMesh.see(b, BossMesh.BEAM);
        for (int e = 0; e < held.size(); e++) {
            float[] h = held.get(e);
            Vector3f top = v(h[0], h[1] + h[4] + .62f + .05f * Mth.sin(age * .07f + e), h[2]);
            for (int i = 0; i < 6; i++) {
                float a = i * Mth.TWO_PI / 6 + age * .015f;
                NightmareMesh.puff(mist, ps.last(), view, flat(a).mul(.30f).add(top).add(0, .10f * hash(e + i), 0), .85f, Dark.puff(seed + e * 9 + i, .62f * shown, .42f));
            }
            for (int i = 0; i < 9; i++) {
                float a = i * 2.4f + e, r = .10f + h[3] * .55f * hash(i + e * 7), len = (.45f + .75f * hash(i * 3 + e)) * h[4] * .75f, sway = .06f * Mth.sin(age * .06f + i);
                Vector3f p = flat(a).mul(r).add(top), q = new Vector3f(p).add(sway, -len, sway);
                NightmareMesh.band(thread, ps.last(), view.eye(), p, q, .020f, .006f, BossMesh.argb(0x7486AA, .85f * shown), BossMesh.argb(0xC6D4F0, .15f));
                float t = (age * .025f + hash(i + e)) % 1;
                ElementFx.bloom(ps, b, view, new Vector3f(p).lerp(q, t), .05f, 0xC8D6F6, (1 - t) * .8f * shown);
            }
        }
    }

    // ---------------------------------------------------------------- Sketch of the Impossible

    /** A drawn sword along Z, its point at +Z: its lines {@code drawn} (0 to 1), then its body {@code real} (0 to 1). */
    static void sword(PoseStack ps, MultiBufferSource b, Vector3f eye, float drawn, float real, float k, int ink, float age, int seed) {
        Vector3f[] edge = {v(.09f, 0, -.28f), v(.115f, 0, .15f), v(.10f, 0, .75f), v(0, 0, 1.18f), v(-.10f, 0, .75f), v(-.115f, 0, .15f), v(-.09f, 0, -.28f)};
        Vector3f[] guard = {v(-.34f, 0, -.22f), v(-.18f, .02f, -.31f), v(0, 0, -.28f), v(.18f, .02f, -.31f), v(.34f, 0, -.22f)};
        Vector3f[] grip = {v(0, 0, -.30f), v(.012f, 0, -.48f), v(0, 0, -.66f)}, mid = {v(0, .03f, -.2f), v(0, .035f, .35f), v(0, .01f, 1.0f)};
        Vector3f[] knob = new Vector3f[9];
        for (int i = 0; i < 9; i++) {
            knob[i] = v(Mth.cos(i * Mth.TWO_PI / 8) * .06f, 0, -.72f + Mth.sin(i * Mth.TWO_PI / 8) * .06f);
        }
        NightmareMesh.stroke(ps, b, eye, edge, Mth.clamp(drawn * 1.7f, 0, 1), .019f, INKS[ink % 6], k, age, seed);
        NightmareMesh.stroke(ps, b, eye, guard, Mth.clamp(drawn * 3 - 1.4f, 0, 1), .022f, INKS[(ink + 1) % 6], k, age, seed + 1);
        NightmareMesh.stroke(ps, b, eye, grip, Mth.clamp(drawn * 3 - 1.8f, 0, 1), .024f, INKS[(ink + 2) % 6], k, age, seed + 2);
        NightmareMesh.stroke(ps, b, eye, knob, Mth.clamp(drawn * 3 - 2, 0, 1), .014f, INKS[(ink + 3) % 6], k, age, seed + 3);
        NightmareMesh.stroke(ps, b, eye, mid, Mth.clamp(drawn * 3 - 2, 0, 1), .010f, 0xFFFFFF, k * .8f, age, seed + 4);
        if (real > .01f) {
            // Its flat takes colour, then body
            VertexConsumer c = BossMesh.see(b, VoidBody.WHITE);
            int a = BossMesh.argb(BossMesh.mix(INKS[ink % 6], 0xFFFFFF, .55f), .80f * real * k), d = BossMesh.argb(INKS[(ink + 1) % 6], .72f * real * k);
            for (int s = -1; s <= 1; s += 2) {
                float h = .032f * s * real;
                BossMesh.quad2(c, ps.last(), v(-.09f, 0, -.28f), v(0, h, -.28f), v(0, h, .75f), v(-.10f, 0, .75f), 0, 0, 1, 0, 1, 1, 0, 1, a, d, FULL);
                BossMesh.quad2(c, ps.last(), v(0, h, -.28f), v(.09f, 0, -.28f), v(.10f, 0, .75f), v(0, h, .75f), 0, 0, 1, 0, 1, 1, 0, 1, a, d, FULL);
                BossMesh.quad2(c, ps.last(), v(-.10f, 0, .75f), v(0, h, .75f), v(0, 0, 1.18f), v(0, 0, 1.18f), 0, 0, 1, 0, 1, 1, 0, 1, d, a, FULL);
                BossMesh.quad2(c, ps.last(), v(0, h, .75f), v(.10f, 0, .75f), v(0, 0, 1.18f), v(0, 0, 1.18f), 0, 0, 1, 0, 1, 1, 0, 1, d, a, FULL);
            }
        }
    }

    /** A drawn shield in the plane of X and Y, facing +Z; {@code worn} (0 to 1) of it gone, {@code hit} ticks since it was last struck. */
    static void shield(PoseStack ps, MultiBufferSource b, Vector3f eye, float drawn, float real, float worn, float hit, float k, float age, int seed) {
        float shake = hit < 8 ? .04f * (1 - hit / 8) * Mth.sin(hit * 3) : 0;
        Vector3f[] rim = new Vector3f[25], inner = new Vector3f[21];
        for (int i = 0; i < rim.length; i++) {
            float a = i * Mth.TWO_PI / 24 + Mth.HALF_PI, y = Mth.sin(a);
            // Round above, drawn to a point below
            rim[i] = v(Mth.cos(a) * .72f * (y < 0 ? 1 + .25f * y : 1), y * (y < 0 ? 1.02f : .74f), .10f * (1 - Mth.cos(a) * Mth.cos(a)) + shake);
        }
        for (int i = 0; i < inner.length; i++) {
            float a = i * .62f, r = .52f * (1 - i / 21f);
            inner[i] = v(Mth.cos(a) * r, Mth.sin(a) * r + .02f, .13f + shake);
        }
        NightmareMesh.stroke(ps, b, eye, rim, Mth.clamp(drawn * 1.5f, 0, 1), .030f, INKS[0], k, age, seed);
        NightmareMesh.stroke(ps, b, eye, inner, Mth.clamp(drawn * 2.2f - .9f, 0, 1), .017f, INKS[1], k, age, seed + 1);
        for (int i = 0; i < 6; i++) {
            float a = i * Mth.TWO_PI / 6 + .3f;
            Vector3f[] ray = {v(Mth.cos(a) * .55f, Mth.sin(a) * .55f, .12f + shake), v(Mth.cos(a) * .63f, Mth.sin(a) * .64f, .11f + shake), v(Mth.cos(a) * .71f, Mth.sin(a) * (a > Mth.PI ? .86f : .73f), .10f + shake)};
            NightmareMesh.stroke(ps, b, eye, ray, Mth.clamp(drawn * 3 - 1.6f - i * .06f, 0, 1), .016f, INKS[2 + i % 4], k, age, seed + 2 + i);
        }
        if (real > .01f) {
            VertexConsumer c = BossMesh.see(b, VoidBody.WHITE);
            for (int i = 0; i < 24; i++) {
                int a = BossMesh.argb(0xFFFFFF, .20f * real * k * (1 - worn)), d = BossMesh.argb(INKS[(i / 4) % 6], .46f * real * k * (1 - .8f * worn));
                BossMesh.quad2(c, ps.last(), v(0, 0, .15f + shake), v(0, 0, .15f + shake), rim[i + 1], rim[i], 0, 0, 1, 0, 1, 1, 0, 1, a, d, FULL);
            }
        }
        // Where it has been struck it is scribbled away
        int cracks = (int) (worn * 7.99f);
        for (int i = 0; i < cracks; i++) {
            float a = hash(seed + i * 13) * Mth.TWO_PI, r = .5f * hash(seed + i * 17);
            Vector3f[] z = new Vector3f[7];
            for (int j = 0; j < 7; j++) {
                z[j] = v(Mth.cos(a) * r + (j % 2 == 0 ? -.12f : .12f), Mth.sin(a) * r - .12f + j * .04f, .17f + shake);
            }
            NightmareMesh.stroke(ps, b, eye, z, 1, .010f, 0x2A2438, k, age, seed + 40 + i);
        }
    }

    // ---------------------------------------------------------------- Oneiric World

    /**
     * What one it has hold of sees: {@code scenery} (0 maze, 1 passage, 2 isles), as much as they believe it. {@code along}: the way the passage goes (radians); the eye is at
     * {@code view}'s.
     */
    static void dreamt(PoseStack ps, MultiBufferSource b, WaterMesh.View view, int scenery, float r, float along, float believed, float ground, float age, int seed) {
        VertexConsumer c = NightmareLook.of(b, Stuff.DREAM);
        float hue = hash(seed) + age * .0006f, k = believed;
        Vector3f eye = view.eye();
        // The sky of it, all round
        NightmareMesh.ball(c, ps.last(), v(eye.x, ground, eye.z), 46, look(hue, .66f, 1, Math.min(1, k * 1.05f)));
        ps.pushPose();
        ps.translate(0, ground + .03f, 0);
        if (scenery == 0) {
            maze(c, ps, r, hue, k, seed);
            NightmareMesh.floor(c, ps.last(), 0, 0, 0, r + 3, 1, look(hue + .3f, .33f, .8f, k));
        } else if (scenery == 1) {
            ps.mulPose(Axis.YP.rotation(-along));
            // Along X now: passages side by side, each without an end, whichever one stands in
            float cs = Mth.cos(-along), sn = Mth.sin(-along), px = eye.x * cs - eye.z * sn, pz = eye.x * sn + eye.z * cs;
            float wide = 5, z0 = Math.round(pz / wide) * wide;
            int at = Math.round(px / 4);
            for (int row = -1; row <= 1; row++) {
                for (int s = -1; s <= 1; s += 2) {
                    if (row != 0 && s != row) {
                        continue;
                    }
                    float z = z0 + row * wide + s * wide * .5f;
                    for (int i = -9; i <= 9; i++) {
                        float x = (at + i) * 4;
                        // Each bay: a wall, and a pillar that leans further the further it is
                        if (Math.floorMod(at + i + row, 5) != 2) {
                            NightmareMesh.block(c, ps.last(), v(x + .35f, 0, z - .12f), v(x + 3.65f, 4.2f, z + .12f), look(hue + .02f * i, 0, .9f, k));
                        }
                        Vector3f foot = v(x, 0, z), head = v(x + .10f * i, 4.4f, z - s * .10f * Math.abs(i));
                        NightmareMesh.beam(c, ps.last(), foot, head, v(1, 0, 0), .34f, look(hue + .5f, 1, .9f, k));
                    }
                }
            }
            for (int i = -9; i <= 9; i++) {
                float x = (at + i) * 4;
                NightmareMesh.beam(c, ps.last(), v(x, 4.4f, z0 - wide * .5f), v(x + .10f * i, 4.4f + .3f * Mth.sin(age * .03f + i), z0 + wide * .5f), v(0, 1, 0), .3f, look(hue + .5f, 1, .8f, k));
            }
            NightmareMesh.floor(c, ps.last(), at * 4, 0, z0, 36, 1, look(hue + .3f, .33f, .85f, k));
        } else {
            NightmareMesh.floor(c, ps.last(), 0, 0, 0, r * 1.6f, .55f, look(hue + .55f, .33f, 1, k));
            for (int i = 0; i < 13; i++) {
                float a = i * 2.4f, far = 7 + 15 * hash(seed + i), y = 1.6f + 8 * hash(seed + i * 3) + .5f * Mth.sin(age * .03f + i);
                isle(c, ps, flat(a).mul(far).add(0, y, 0), 1.3f + 2.2f * hash(seed + i * 5), hue + i * .13f, k, seed + i);
            }
            // Stairs from nowhere to nowhere
            for (int s = 0; s < 3; s++) {
                float a = s * 2.1f + hash(seed + s);
                for (int i = 0; i < 26; i++) {
                    float w = a + i * .10f;
                    Vector3f p = flat(w).mul(5.6f + s).add(0, .8f + i * .26f + s, 0), u = flat(w), t = flat(w + Mth.HALF_PI);
                    NightmareMesh.beam(c, ps.last(), new Vector3f(p).sub(new Vector3f(u).mul(.8f)), new Vector3f(p).add(new Vector3f(u).mul(.8f)), v(0, 1, 0), .26f, look(hue + .2f + i * .02f, 1, 1, k));
                }
            }
        }
        ps.popPose();
    }

    /** Walls over a ground of cells three wide, a way through between any two. */
    private static void maze(VertexConsumer c, PoseStack ps, float r, float hue, float k, int seed) {
        int n = 8;
        float cell = 3, half = n * cell / 2;
        for (int i = 0; i <= n; i++) {
            for (int j = 0; j <= n; j++) {
                float x = i * cell - half, z = j * cell - half;
                // Each post has one wall, east or south (a maze with no closed room)
                boolean east = hash(seed + i * 37 + j * 101) < .5f;
                float ex = east ? x + cell : x, ez = east ? z : z + cell;
                float mx = (x + ex) / 2, mz = (z + ez) / 2, far = Mth.sqrt(mx * mx + mz * mz);
                if (far > r || ex > half || ez > half) {
                    continue;
                }
                float tall = 3.4f + 1.6f * hash(seed + i * 11 + j * 7);
                NightmareMesh.block(c, ps.last(), v(x - .15f, 0, z - .15f), v(ex + .15f, tall, ez + .15f), look(hue + .04f * (i + j), 0, east ? 1 : .55f, k));
            }
        }
    }

    private static void isle(VertexConsumer c, PoseStack ps, Vector3f at, float r, float hue, float k, int seed) {
        int n = 9, look = look(hue, 1, 1, k), under = look(hue + .18f, 1, .55f, k);
        Vector3f tip = new Vector3f(at).add(.3f * r * (hash(seed) - .5f), -r * (1.1f + .6f * hash(seed + 1)), .2f * r);
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n, e = (i + 1) * Mth.TWO_PI / n, ra = r * (.8f + .35f * hash(seed + i * 3)), re = r * (.8f + .35f * hash(seed + (i + 1) % n * 3));
            Vector3f p = flat(a).mul(ra).add(at), q = flat(e).mul(re).add(at);
            BossMesh.quad(c, ps.last(), at, q, p, p, 0, 0, 1, 0, 1, 1, 0, 1, look, look, FULL, BossMesh.UP);
            Vector3f m = new Vector3f(q).sub(p).cross(new Vector3f(tip).sub(p)).normalize();
            BossMesh.quad(c, ps.last(), p, q, tip, tip, i, 0, i + 1, 0, i + .5f, r, i + .5f, r, under, under, FULL, m);
        }
    }

    /** What anyone else sees of it: its bounds, scraps of scenery adrift, figures that cannot be, turning about those it has. */
    static void dream(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float r, List<float[]> held, float shown, float ground, float age, int seed) {
        VertexConsumer c = NightmareLook.of(b, Stuff.DREAM);
        float hue = hash(seed) + age * .0006f;
        // Along its bounds the ground comes loose in tiles
        int n = 44;
        for (int i = 0; i < n; i++) {
            float a = i * Mth.TWO_PI / n + .05f * hash(seed + i), up = Math.max(0, Mth.sin(age * .035f + i * .9f)) * (.35f + 1.1f * hash(seed + i * 3)), s = .28f + .22f * hash(seed + i * 5);
            ps.pushPose();
            ps.translate(Mth.cos(a) * r, ground + .06f + up, Mth.sin(a) * r);
            ps.mulPose(Axis.YP.rotation(-a + up * .8f));
            ps.mulPose(Axis.ZP.rotation(up * .7f));
            NightmareMesh.block(c, ps.last(), v(-s, -.05f, -s), v(s, .05f, s), look(hue + i * .03f, .33f, 1, shown));
            ps.popPose();
        }
        // Scraps of it: a stair, a door, a pillar, an arch
        for (int i = 0; i < 9; i++) {
            float a = i * Mth.TWO_PI / 9 + age * .004f, far = r * (.55f + .4f * hash(seed + i * 7)), y = ground + 2.4f + 2.6f * hash(seed + i * 9) + .35f * Mth.sin(age * .04f + i);
            ps.pushPose();
            ps.translate(Mth.cos(a) * far, y, Mth.sin(a) * far);
            ps.mulPose(Axis.YP.rotation(age * .012f + i));
            ps.mulPose(Axis.ZP.rotation(.5f * Mth.sin(age * .017f + i * 2)));
            int wall = look(hue + i * .11f, 0, 1, shown), stone = look(hue + i * .11f + .4f, 1, 1, shown);
            switch (i % 3) {
                case 0 -> {
                    for (int s = 0; s < 5; s++) {
                        NightmareMesh.block(c, ps.last(), v(-.5f, s * .22f - .55f, s * .28f - .7f), v(.5f, s * .22f - .40f, s * .28f - .38f), stone);
                    }
                }
                case 1 -> {
                    NightmareMesh.block(c, ps.last(), v(-.62f, -.9f, -.09f), v(-.42f, .8f, .09f), stone);
                    NightmareMesh.block(c, ps.last(), v(.42f, -.9f, -.09f), v(.62f, .8f, .09f), stone);
                    NightmareMesh.block(c, ps.last(), v(-.72f, .8f, -.12f), v(.72f, 1.0f, .12f), stone);
                    NightmareMesh.block(c, ps.last(), v(-.42f, -.9f, -.03f), v(.42f, .8f, .03f), look(hue + .5f, .66f, 1, shown));
                }
                default -> NightmareMesh.block(c, ps.last(), v(-.75f, -.7f, -.12f), v(.75f, .7f, .12f), wall);
            }
            ps.popPose();
        }
        for (int e = 0; e < held.size(); e++) {
            float[] h = held.get(e);
            for (int i = 0; i < 4; i++) {
                float a = i * Mth.HALF_PI + age * .035f + e, y = h[1] + h[4] * (.35f + .3f * i) + .12f * Mth.sin(age * .08f + i), come = ramp((age * .013f + i * .25f) % 1, 0, .25f) * (1 - ramp((age * .013f + i * .25f) % 1, .72f, 1));
                if (come < .03f) {
                    continue;
                }
                ps.pushPose();
                ps.translate(h[0] + Mth.cos(a) * (h[3] * .5f + 1.25f), y, h[2] + Mth.sin(a) * (h[3] * .5f + 1.25f));
                ps.mulPose(Axis.YP.rotation(age * .05f + i));
                ps.mulPose(Axis.XP.rotation(age * .03f + i * 2));
                NightmareMesh.impossible(ps, b, .52f * come, hue + i * .25f, 1, shown);
                ps.popPose();
            }
        }
    }

    // ---------------------------------------------------------------- All-Seeing Gaze

    /**
     * {@code many} eyes about {@code heart}. {@code ahead}: where its own master looks, if they see it from within (the eyes there are drawn faint, not to blind them), else null.
     * {@code things}: what there is to look at.
     */
    static void gaze(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f heart, int many, List<Vector3f> things, Vector3f ahead, float shut, float age, int seed) {
        VertexConsumer c = NightmareLook.of(b, Stuff.EYE);
        for (int i = 0; i < many; i++) {
            float t = i < 14 ? age - i * .8f : age - (i - 14) * 5, open = ramp(t, 0, 9) * (1 - shut);
            if (open < .02f) {
                continue;
            }
            float f = (i * .618034f) % 1, a = i * 2.39996f + age * .0035f * (i % 2 == 0 ? 1 : -1), up = -.35f + 1.3f * f, r = 1.5f + 2.9f * hash(seed + i * 3) + .010f * i;
            Vector3f dir = v(Mth.cos(a) * Mth.sqrt(Math.max(.1f, 1 - up * up * .6f)), up, Mth.sin(a) * Mth.sqrt(Math.max(.1f, 1 - up * up * .6f)));
            Vector3f p = new Vector3f(dir).mul(r).add(heart).add(0, .12f * Mth.sin(age * .05f + i), 0);
            float size = (.20f + .62f * hash(seed + i * 5) * hash(seed + i * 7)) * 1.25f;
            // Each its own way: at something, for a while, then at something else
            int turn = (int) (age / (26 + 30 * hash(seed + i * 9))) + i;
            Vector3f to = !things.isEmpty() && hash(turn * 13 + i) < .45f ? things.get(Math.floorMod(turn, things.size()))
                    : new Vector3f(p).add((hash(turn * 3 + i) - .5f) * 8, (hash(turn * 5 + i) - .5f) * 4, (hash(turn * 7 + i) - .5f) * 8);
            // It blinks
            float blink = (age + hash(seed + i * 15) * 90) % (70 + 60 * hash(seed + i * 17));
            open *= blink < 5 ? Math.abs(blink - 2.5f) / 2.5f : 1;
            if (ahead != null) {
                float mid = new Vector3f(p).sub(view.eye()).normalize().dot(ahead);
                open *= 1 - .97f * ramp(mid, .52f, .80f);
            }
            NightmareMesh.eye(c, ps.last(), view, p, size, open, to, NightmareMesh.kind(seed + i), NightmareMesh.hue(seed + i), seed + i);
        }
    }

    /** What the eyes have found, for their master only: an eye over it, seen through anything. {@code hue}: which of an eye's colours. */
    static void found(PoseStack ps, MultiBufferSource b, WaterMesh.View view, Vector3f at, float hue, float k, float age, int seed) {
        float far = at.distance(view.eye()), size = Mth.clamp(.35f + far * .035f, .4f, 1.6f);
        VertexConsumer c = NightmareLook.of(b, Stuff.EYE_THROUGH);
        NightmareMesh.eye(c, ps.last(), view, new Vector3f(at).add(0, .06f * Mth.sin(age * .1f + seed), 0), size, k * .95f, view.eye(), 1, hue, seed);
    }

    // ---------------------------------------------------------------- Thousand Gazes

    /** Eyes all about one {@code tall}, all on them; {@code learnt} (0 to 1). */
    static void sentence(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float tall, float learnt, float shut, float ground, float age, int seed) {
        VertexConsumer c = NightmareLook.of(b, Stuff.EYE);
        Vector3f heart = v(0, tall * .62f, 0);
        int many = 120;
        for (int i = 0; i < many; i++) {
            float open = ramp(age, 2 + i * .32f, 11 + i * .32f) * (1 - shut);
            if (open < .02f) {
                continue;
            }
            float f = (i + .5f) / many, up = .02f + .97f * f, a = i * 2.39996f, r = 3.2f + 5.4f * hash(seed + i * 3) + tall * .4f, lie = Mth.sqrt(1 - up * up);
            Vector3f p = v(Mth.cos(a) * lie, up, Mth.sin(a) * lie).mul(r).add(0, ground + .35f, 0);
            float size = .30f + 1.0f * hash(seed + i * 5) * hash(seed + i * 7), blink = (age + hash(seed + i * 15) * 160) % 170;
            open *= blink < 4 ? Math.abs(blink - 2) / 2 : 1;
            NightmareMesh.eye(c, ps.last(), view, p, size, open, heart, NightmareMesh.kind(seed + i), NightmareMesh.hue(seed + i), seed + i);
        }
        // Three great ones in the sky
        for (int i = 0; i < 3; i++) {
            float a = i * Mth.TWO_PI / 3 + hash(seed) * 6;
            NightmareMesh.eye(c, ps.last(), view, flat(a).mul(7.5f).add(0, ground + 8.6f + 1.2f * i, 0), 5.6f - i * .8f, ramp(age, 16 + i * 6, 42 + i * 6) * (1 - shut), heart, i, i == 0 ? 0 : i == 1 ? .35f : 1, seed + 200 + i);
        }
        // And some in the ground itself
        for (int i = 0; i < 16; i++) {
            float a = i * 2.39996f + 1, r = 1.5f + 4.2f * Mth.sqrt(hash(seed + i * 21)), turn = a + hash(seed + i) * 2;
            float open = ramp(age, 8 + i * 2, 20 + i * 2) * (1 - shut);
            NightmareMesh.eye(c, ps.last(), flat(a).mul(r).add(0, ground + .05f, 0), flat(turn), flat(turn + Mth.HALF_PI), .8f + .8f * hash(seed + i * 23), open, heart, NightmareMesh.kind(seed + 70 + i), NightmareMesh.hue(seed + 70 + i), seed + 70 + i);
        }
    }

    /** What the gazes tell their master: where their foe is about to be ({@code next}), how sure they are, whether the foe is open to a blow. */
    static void verdict(PoseStack ps, MultiBufferSource b, WaterMesh.View view, float wide, float tall, Vector3f next, float learnt, boolean open, float k, float age, int seed) {
        VertexConsumer glow = BossMesh.light(b, VoidBody.WHITE);
        int rgb = open ? 0xFFD25A : 0xB07AFF;
        float r = wide * .8f + .45f;
        // How much of them is known: a ring that fills
        int segs = 48, done = Math.round(segs * learnt);
        for (int s = 0; s < segs; s++) {
            float a = s * Mth.TWO_PI / segs + age * .01f, e = a + Mth.TWO_PI / segs * .7f, in = s < done ? r - .10f : r - .03f;
            int col = BossMesh.glow(rgb, (s < done ? .9f : .25f) * k);
            BossMesh.quad2(glow, ps.last(), flat(a).mul(in).add(0, .06f, 0), flat(a).mul(r).add(0, .06f, 0), flat(e).mul(r).add(0, .06f, 0), flat(e).mul(in).add(0, .06f, 0), 0, 0, 1, 0, 1, 1, 0, 1, col, col, FULL);
        }
        float far = Mth.sqrt(next.x * next.x + next.z * next.z);
        if (far > .5f && learnt > .12f) {
            // The steps they are about to take, and them at the end of it
            int steps = Mth.clamp((int) (far / .45f), 2, 14);
            for (int i = 1; i <= steps; i++) {
                float f = ((float) i - (age * .08f) % 1) / steps;
                ElementFx.bloom(ps, b, view, new Vector3f(next).mul(f).add(0, .12f, 0), .13f, rgb, .8f * k * learnt);
            }
            Vector3f lo = v(next.x - wide * .5f, next.y + .02f, next.z - wide * .5f), hi = v(next.x + wide * .5f, next.y + tall, next.z + wide * .5f);
            float len = Math.min(.45f, tall * .22f);
            for (int i = 0; i < 8; i++) {
                Vector3f p = v((i & 1) == 0 ? lo.x : hi.x, (i & 2) == 0 ? lo.y : hi.y, (i & 4) == 0 ? lo.z : hi.z);
                for (int axis = 0; axis < 3; axis++) {
                    float d = (i >> axis & 1) == 0 ? len : -len;
                    Vector3f q = new Vector3f(p).add(axis == 0 ? d * .7f : 0, axis == 1 ? d : 0, axis == 2 ? d * .7f : 0);
                    int col = BossMesh.glow(rgb, .95f * k * (.3f + .7f * learnt));
                    NightmareMesh.band(glow, ps.last(), view.eye(), p, q, .013f, .013f, col, col);
                }
            }
        }
        if (open) {
            float beat = (age % 10) / 10;
            BossMesh.annulus(glow, ps.last(), v(0, .07f, 0), v(1, 0, 0), v(0, 0, 1), r + beat * .5f, r + beat * .5f + .06f, 40, 1, 0, 0, BossMesh.glow(0xFFE9A8, (1 - beat) * k), 0, FULL, true);
        }
    }
}
