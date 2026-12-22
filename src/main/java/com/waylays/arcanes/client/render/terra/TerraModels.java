package com.waylays.arcanes.client.render.terra;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh.View;
import com.waylays.arcanes.entity.terra.TerraScene;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static com.waylays.arcanes.client.render.terra.TerraKit.*;

/** The scenes of Earth and Stone but its two largest (see {@link CathedralModel}, {@link TitanModel}), drawn round the scene's own place. */
final class TerraModels {
    private static final ResourceLocation[] RUBBLE = {TerraLook.COBBLESTONE, TerraLook.COBBLED_DEEPSLATE, TerraLook.STONE, TerraLook.TUFF};
    private static final ResourceLocation[] SCHIST = {TerraLook.DEEPSLATE, TerraLook.TUFF, TerraLook.DEEPSLATE, TerraLook.COBBLED_DEEPSLATE};
    private static final ResourceLocation[] GRANITE = {TerraLook.GRANITE, TerraLook.POLISHED_GRANITE, TerraLook.GRANITE};
    private static final ResourceLocation[] BASALT = {TerraLook.BASALT, TerraLook.SMOOTH_BASALT};

    /** Loose stones, about a block across. */
    static final Rock[] LUMPS = new Rock[8];
    private static final Rock[] SLABS = new Rock[6];

    static {
        for (int i = 0; i < LUMPS.length; i++) {
            LUMPS[i] = Rock.lump(40 + i, .5f, .36f + .1f * (i % 3), .42f, 7);
        }
        for (int i = 0; i < SLABS.length; i++) {
            SLABS[i] = Rock.slab(70 + i, .30f, .34f + .04f * i, .1f);
        }
    }

    private TerraModels() {}

    // ---------------------------------------------------------------- Seismic Strike, and a Colossus's tremors

    /** A block of the ground the wave throws up: where it is, when, how high, the way it tips. */
    private record Torn(float x, float z, float at, float high, Vector3f axis, float luck) {}

    @SuppressWarnings("unchecked")
    static void strike(TerraScene s, Land land, float age, PoseStack ps, MultiBufferSource b, View view, int light) {
        List<Vec3> way = s.path();
        Vec3 f = s.aim(), here = s.position();
        Vector3f dir = new Vector3f((float) f.x, 0, (float) f.z).normalize(), side = new Vector3f(-dir.z, 0, dir.x);
        if (land.kept == null) {
            List<Torn> all = new ArrayList<>();
            Set<Long> seen = new HashSet<>();
            for (int i = 0; i < way.size(); i++) {
                float wide = TerraScene.waveWide(i), left = s.waveLeft(i);
                for (float j = -wide - .5f; j <= wide + .5f; j += .5f) {
                    if (Math.abs(j) < .75f) {
                        // The fissure itself
                        continue;
                    }
                    float x = (float) (way.get(i).x - here.x) + side.x * j, z = (float) (way.get(i).z - here.z) + side.z * j;
                    if (seen.add((long) Mth.floor(land.midX(x) * 2) << 32 ^ Mth.floor(land.midZ(z) * 2) & 0xFFFFFFFFL)) {
                        float off = Math.min(1, (Math.abs(j) - .75f) / wide), luck = rnd(i * 61 + Math.round(j * 2), 3);
                        // Its edge on the fissure goes up, the other down
                        Vector3f axis = new Vector3f(dir).mul(j < 0 ? -1 : 1).add(new Vector3f(side).mul(.45f * swing(i * 61 + Math.round(j * 2), 4))).normalize();
                        all.add(new Torn(x, z, (i + off) / TerraScene.WAVE_SPEED, left * (1.15f - .8f * off) * (.65f + .5f * luck), axis, luck));
                    }
                }
            }
            land.kept = all;
        }
        float life = s.getLife(), end = ramp(age, life - 12, life), front = age * TerraScene.WAVE_SPEED, len = way.size();
        for (Torn t : (List<Torn>) land.kept) {
            float since = age - t.at;
            if (since <= 0) {
                continue;
            }
            // Up as the wave goes under it, down again on its edge, then slowly back into the ground
            float up = since < 10 ? Mth.sin(since / 10 * Mth.PI) : 0, rest = Math.min(1, since / 8) * (1 - end);
            float lift = t.high * up + (.06f + .42f * t.high) * rest, tip = .55f * up * t.high + (.12f + .5f * t.high) * rest;
            if (lift > .012f) {
                torn(ps, b, land, t.x, t.z, lift, new Quaternionf().rotationAxis(tip, t.axis.x, t.axis.y, t.axis.z), .985f, light);
            }
            cracked(ps, b, land, t.x, t.z, t.high > .5f, .85f * Math.min(1, since / 3) * (1 - end), light);
        }
        Heat heat = x -> Mth.clamp(1.15f - Math.max(0, age - x / TerraScene.WAVE_SPEED - 6) / 40, 0, 1);
        fissure(ps, b, land, new Vector3f(dir).mul(.3f), dir, len, front, .42f, heat, 1 - end, s.getId(), age, light);
        for (int i = 1; i < way.size(); i += 2) {
            float a = (i % 4 == 1 ? 1 : -1) * (.55f + .5f * rnd(i, 5)), l = 1.1f + .07f * i + rnd(i, 6);
            Vector3f d = new Vector3f(dir).rotateY(a), from = new Vector3f((float) (way.get(i).x - here.x), 0, (float) (way.get(i).z - here.z));
            int at = i;
            fissure(ps, b, land, from, d, l, (front - i) * .8f, .17f * s.waveLeft(i) + .05f, x -> heat.at(at + x) * .9f, 1 - end, i * 7, age, light);
        }
        for (int i = 0; i < way.size(); i++) {
            float since = age - i / TerraScene.WAVE_SPEED, left = s.waveLeft(i);
            Vector3f at = new Vector3f((float) (way.get(i).x - here.x), (float) (way.get(i).y - here.y), (float) (way.get(i).z - here.z));
            if (since > 0 && since < 26) {
                thrown(ps, b, LUMPS, RUBBLE, at, 4, .10f, .62f * left + .08f, .34f * left + .08f, since, at.y, i + s.getId() * 17, light);
            }
            if (since > 0 && since < 14 && i % 2 == 0) {
                for (int k = 0; k < 4; k++) {
                    int n = i * 5 + k;
                    float o = (k % 2 == 0 ? 1 : -1) * (.8f + rnd(n, 1)) * (.7f + since * .07f);
                    Vector3f q = new Vector3f(at).add(side.x * o, .3f + since * (.03f + .06f * rnd(n, 2)), side.z * o).add(new Vector3f(dir).mul(swing(n, 3)));
                    dust(ps, b, view, q, .8f + .5f * rnd(n, 4), (since - rnd(n, 5) * 2) / 12, .8f, DUST, light);
                }
            }
            if (since > -1 && since < 5) {
                glow(ps, b, view, new Vector3f(at).add(0, .5f, 0), 3.2f, HOT, .55f * (1 - Math.abs(since - 1) / 5) * left);
            }
        }
        if (age < 9) {
            blow(ps, b, view, 3.6f, age / 9);
        }
    }

    /** The mark of a blow on the ground: a ring running out, a flash. */
    private static void blow(PoseStack ps, MultiBufferSource b, View view, float r, float t) {
        BossMesh.pool(BossMesh.light(b, BossMesh.RING), ps.last(), 0, .08f, 0, r * 2 * ramp(t, -.3f, 1), 0, BossMesh.glow(0xFFC080, .8f * (1 - t)), FULL);
        glow(ps, b, view, new Vector3f(0, .4f, 0), 3.5f, 0xFFB060, .9f * (1 - t) * (1 - t));
    }

    static void tremor(TerraScene s, Land land, float age, PoseStack ps, MultiBufferSource b, View view, int light) {
        float r = s.getSize(), end = ramp(age, s.getLife() - 9, s.getLife());
        int n = Mth.ceil(r);
        for (int i = -n; i <= n; i++) {
            for (int j = -n; j <= n; j++) {
                float d = Mth.sqrt(i * i + j * j), since = age - d * 1.1f, luck = rnd(i * 37 + j, 2);
                if (d > r || since <= 0) {
                    continue;
                }
                float up = since < 8 ? Mth.sin(since / 8 * Mth.PI) : 0, left = 1 - .7f * d / r;
                if (up > .02f && d > .4f && luck < .7f) {
                    // Its near edge up, away from the foot that came down
                    torn(ps, b, land, i, j, .75f * left * up * (.5f + luck), new Quaternionf().rotationAxis(.5f * up * left, j / d, 0, -i / d), .985f, light);
                }
                cracked(ps, b, land, i, j, d < r * .5f, .85f * left * (1 - end), light);
            }
        }
        for (int k = 0; k < 6; k++) {
            float a = k * Mth.TWO_PI / 6 + swing(s.getId() + k, 1) * .4f;
            fissure(ps, b, land, new Vector3f(), new Vector3f(Mth.cos(a), 0, Mth.sin(a)), r * (.6f + .35f * rnd(k, 2)), age * 1.1f, .16f,
                    x -> Mth.clamp(1.1f - age / 18, 0, 1), 1 - end, k * 5 + s.getId(), age, light);
        }
        thrown(ps, b, LUMPS, RUBBLE, new Vector3f(), 12, .17f, .42f, .26f, age, 0, s.getId(), light);
        for (int k = 0; k < 18; k++) {
            float a = k * 2.4f, o = r * (.3f + .65f * ramp(age, 0, 12) * (.6f + .5f * rnd(k, 7)));
            dust(ps, b, view, new Vector3f(Mth.cos(a) * o, .3f + age * .06f * rnd(k, 8), Mth.sin(a) * o), .8f + .6f * rnd(k, 9), (age - 2 * rnd(k, 6)) / 14, .8f, DUST, light);
        }
        if (age < 7) {
            blow(ps, b, view, r, age / 7);
        }
    }

    // ---------------------------------------------------------------- Granite Bastion, Colossus Stride: what flies to the body, and falls from it

    static void bastion(TerraScene s, float age, float since, Vector3f feet, PoseStack ps, MultiBufferSource b, View view, int light) {
        gathered(ps, b, feet, Math.min(age, since), 14, 12, .3f, GRANITE, s.getId() + s.state() * 50, light);
        fallen(ps, b, feet, age - s.getLife() + TerraScene.FALL_APART, 9 * s.state(), GRANITE, s.getId(), light);
    }

    /** Stones torn from the ground round {@code feet} fly up onto the body. */
    private static void gathered(PoseStack ps, MultiBufferSource b, Vector3f feet, float t, int n, float time, float size, ResourceLocation[] tex, int seed, int light) {
        if (t >= time + 4) {
            return;
        }
        for (int i = 0; i < n; i++) {
            float k = Mth.clamp((t - i * .3f) / (time - 4), 0, 1);
            if (k <= 0 || k >= 1) {
                continue;
            }
            float a = i * 2.4f + k * 2.2f, r = Mth.lerp(k * k, 1.5f + rnd(seed + i, 1) * 1.4f, .3f), y = Mth.lerp(k, -.2f, .25f + 1.35f * rnd(seed + i, 2)) + .7f * Mth.sin(k * Mth.PI);
            stone(ps, b, LUMPS[i % LUMPS.length], tex[i % tex.length], new Vector3f(feet).add(Mth.cos(a) * r, y, Mth.sin(a) * r), tumble(seed + i, t * .6f), size * (.7f + .7f * rnd(seed + i, 3)), WHITE, light);
        }
    }

    /** The plates come off, {@code t} ticks ago, and lie there a moment. */
    private static void fallen(PoseStack ps, MultiBufferSource b, Vector3f feet, float t, int n, ResourceLocation[] tex, int seed, int light) {
        if (t <= 0) {
            return;
        }
        for (int i = 0; i < n; i++) {
            float a = i * 2.4f + rnd(seed + i, 1), h = .25f + 1.4f * rnd(seed + i, 2), v = .03f + .07f * rnd(seed + i, 3), y = h + .05f * t - .035f * t * t;
            float ground = Math.min(t, Mth.sqrt(h / .035f) + 1), r = .35f + v * ground;
            stone(ps, b, SLABS[i % SLABS.length], tex[i % tex.length], new Vector3f(feet).add(Mth.cos(a) * r, Math.max(.05f, y), Mth.sin(a) * r),
                    y > .05f ? tumble(seed + i, t * .5f) : new Quaternionf().rotationYXZ(a, Mth.HALF_PI, 0), 1 - ramp(t, 10, 14), WHITE, light);
        }
    }

    static void stride(TerraScene s, Land land, float age, float since, Vector3f feet, PoseStack ps, MultiBufferSource b, View view, int light) {
        gathered(ps, b, feet, age, 14, 12, .28f, BASALT, s.getId(), light);
        fallen(ps, b, feet, age - s.getLife() + TerraScene.FALL_APART, 16, BASALT, s.getId(), light);
        int rooted = s.state();
        float grown = Mth.clamp(since / 6, 0, 1);
        for (int level = 1; level <= rooted; level++) {
            float k = level < rooted ? 1 : spring(grown), r = .42f + .3f * level;
            for (int i = 0; i < 4 + level; i++) {
                int n = level * 20 + i;
                float a = (i + .5f * (level % 2) + .3f * swing(n, 1)) * Mth.TWO_PI / (4 + level), tall = (.24f + .12f * level) * (.7f + .6f * rnd(n, 2));
                Vector3f out = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
                Quaternionf turn = basis(new Vector3f(out).mul(.55f + .2f * rnd(n, 3)).add(0, 1, 0), out);
                ps.pushPose();
                ps.translate(feet.x + out.x * r, feet.y - tall * .25f - (1 - k) * tall, feet.z + out.z * r);
                ps.mulPose(turn);
                ps.scale(tall * .85f, tall * 1.25f, tall * .7f);
                LUMPS[n % LUMPS.length].draw(solid(b, n % 3 == 0 ? TerraLook.COBBLED_DEEPSLATE : TerraLook.BASALT), ps.last(), 1, WHITE, light);
                ps.popPose();
            }
            for (int i = 0; i < 3; i++) {
                float a = i * Mth.TWO_PI / 3 + level * .9f;
                fissure(ps, b, land, new Vector3f(feet), new Vector3f(Mth.cos(a), 0, Mth.sin(a)), .7f + .45f * level, level < rooted ? 9 : since * .3f, .1f + .02f * level,
                        x -> .72f + .2f * Mth.sin(age * .12f - x * 3), 1, level * 9 + i, age, light);
            }
        }
        if (rooted > 0) {
            for (int i = -1; i <= 1; i++) {
                for (int j = -1; j <= 1; j++) {
                    if (rooted > 1 || i == 0 && j == 0) {
                        cracked(ps, b, land, feet.x + i, feet.z + j, i == 0 && j == 0 || rooted > 2, .75f, light);
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------- Schist Lance

    /** A slab of the lance: its stone, where it lies and how it is turned, the lance pointing along Z. */
    private record Slab(Rock rock, ResourceLocation texture, Vector3f at, Quaternionf turn) {}

    private static final List<Slab> LANCE = lance();

    private static List<Slab> lance() {
        List<Slab> out = new ArrayList<>();
        Vector3f way = new Vector3f(0, 0, 1);
        // From its butt to its point: slabs laid round the shaft like scales, thicker towards the head
        float[][] rings = {{-2.0f, .07f, .20f, .9f, 2}, {-1.35f, .10f, .24f, 1.0f, 3}, {-.6f, .13f, .30f, 1.1f, 3}, {.15f, .17f, .36f, 1.1f, 4}, {.85f, .20f, .42f, 1.0f, 4}};
        int n = 0;
        for (float[] r : rings) {
            for (int i = 0; i < (int) r[4]; i++, n++) {
                float a = (i + .37f * n) * Mth.TWO_PI / r[4];
                Vector3f o = new Vector3f(Mth.cos(a), Mth.sin(a), 0);
                out.add(new Slab(Rock.slab(110 + n, r[2], r[3], .15f), SCHIST[n % SCHIST.length], new Vector3f(o).mul(r[1]).add(0, 0, r[0] + .12f * swing(n, 4)),
                        basis(new Vector3f(way).add(new Vector3f(o).mul(.07f)), o)));
            }
        }
        // The head: one great blade, two smaller at its sides, and the barbs
        out.add(new Slab(Rock.blade(140, 2.1f, .62f, .36f), TerraLook.DEEPSLATE, new Vector3f(0, 0, 1.75f), new Quaternionf()));
        out.add(new Slab(Rock.blade(141, 1.5f, .5f, .3f), TerraLook.TUFF, new Vector3f(0, 0, 1.55f), new Quaternionf().rotationZ(Mth.HALF_PI)));
        for (int i = 0; i < 4; i++) {
            float a = (i + .5f) * Mth.HALF_PI;
            Vector3f o = new Vector3f(Mth.cos(a), Mth.sin(a), 0);
            out.add(new Slab(Rock.blade(142 + i, .8f, .22f, .13f), TerraLook.COBBLED_DEEPSLATE, new Vector3f(o).mul(.33f).add(0, 0, .95f), along(new Vector3f(o).mul(-.45f).add(0, 0, 1))));
        }
        return List.copyOf(out);
    }

    static void lance(TerraScene s, float age, float since, float pt, PoseStack ps, MultiBufferSource b, View view, int light) {
        int state = s.state();
        Vector3f at = new Vector3f(), way = s.aim().toVector3f();
        LivingEntity caster = s.caster();
        if (state == 0) {
            if (caster == null) {
                return;
            }
            at = TerraScene.shoulder(caster, pt).subtract(s.getPosition(pt)).toVector3f();
            way = caster.getViewVector(pt).toVector3f();
        }
        Quaternionf turn = along(way);
        float big = 1.3f;
        if (state == 1) {
            turn.rotateZ(since * .35f);
        }
        for (int i = 0; i < LANCE.size(); i++) {
            Slab p = LANCE.get(i);
            Vector3f to = turn.transform(new Vector3f(p.at).mul(big)).add(at);
            Quaternionf own = new Quaternionf(turn).mul(p.turn);
            float size = big;
            if (state == 0) {
                // Out of the ground, one after the other, and into its place
                float k = Mth.clamp((age - i * .38f) / 6.5f, 0, 1);
                if (k <= 0) {
                    continue;
                }
                float e = k * k * (3 - 2 * k), a = i * 2.4f, r = .8f + 1.1f * rnd(i, 7);
                Vector3f from = new Vector3f(at.x + Mth.cos(a) * r, at.y - 2.7f, at.z + Mth.sin(a) * r);
                to = from.lerp(to, e).add(0, .5f * Mth.sin(e * Mth.PI), 0);
                own.mul(new Quaternionf().rotationXYZ((1 - e) * 3 * swing(i, 8), (1 - e) * 3 * swing(i, 9), 0));
                size = big * (.5f + .5f * e);
            } else if (state >= 2) {
                Vector3f out = turn.transform(new Vector3f(p.at.x, p.at.y, 0)).normalize(.05f + .09f * rnd(i, 7)).add(new Vector3f(way).mul(-.03f * rnd(i, 8)));
                to.add(out.x * since, out.y * since + .10f * since - .028f * since * since, out.z * since);
                own.mul(tumble(i, since * .5f).slerp(new Quaternionf(), Math.max(0, 1 - since / 4)));
                size = big * (1 - ramp(since, 9, 18));
            }
            stone(ps, b, p.rock, p.texture, to, own, size, WHITE, light);
        }
        if (state == 0) {
            float set = 1 - Math.abs(age - TerraScene.LANCE_FORM + 2) / 3;
            glow(ps, b, view, new Vector3f(way).mul(2.4f).add(at), 1.6f, 0xBFD4F0, set * .7f);
        } else if (state == 1) {
            // The air it splits
            VertexConsumer light1 = BossMesh.light(b, BossMesh.BEAM);
            for (int i = 0; i < 5; i++) {
                float a = i * Mth.TWO_PI / 5 + since * .35f;
                Vector3f o = turn.transform(new Vector3f(Mth.cos(a) * .42f, Mth.sin(a) * .42f, 0));
                Vector3f[] pts = {new Vector3f(way).mul(1.6f).add(o.x * .3f, o.y * .3f, o.z * .3f), new Vector3f(o), new Vector3f(way).mul(-2.6f).add(o.x * 1.3f, o.y * 1.3f, o.z * 1.3f), new Vector3f(way).mul(-5.5f).add(o)};
                RitualMesh.thread(light1, ps.last(), view.eye(), pts, .10f, new int[]{BossMesh.glow(0xDCE8FF, .5f), BossMesh.glow(0xB8CCE8, .4f), BossMesh.glow(0x8CA4C8, .2f), 0xFF000000}, FULL);
            }
            for (int i = 0; i < 7; i++) {
                float t = (since * .8f + i * 1.7f) % 9;
                stone(ps, b, LUMPS[i], SCHIST[i % SCHIST.length], new Vector3f(way).mul(-1.5f - t * .55f).add(swing(i, 3) * .12f * t, swing(i, 4) * .1f * t - .015f * t * t, swing(i, 5) * .12f * t),
                        tumble(i, t), .17f * (1 - t / 9), WHITE, light);
            }
        }
    }

    private static final Rock SPLINTER = Rock.blade(160, 1.15f, .34f, .2f), SPLINTER2 = Rock.blade(161, .85f, .3f, .16f);

    static void shard(TerraScene s, float age, float since, PoseStack ps, MultiBufferSource b, View view, int light) {
        Vector3f way = s.aim().toVector3f();
        boolean flying = s.state() == 0;
        Quaternionf turn = along(way).rotateZ(flying ? age * .6f : s.getId());
        // Stuck where it landed, then gone
        float size = flying ? 1 : 1 - ramp(since, 15, 24);
        stone(ps, b, SPLINTER, SCHIST[s.getId() % 2], new Vector3f(), turn, size, WHITE, light);
        stone(ps, b, SPLINTER2, TerraLook.COBBLED_DEEPSLATE, turn.transform(new Vector3f(.1f, .07f, -.2f)), new Quaternionf(turn).rotateZ(1.1f), size, WHITE, light);
        if (flying) {
            RitualMesh.shaft(BossMesh.light(b, BossMesh.BEAM), ps.last(), view.eye(), new Vector3f(way).mul(.5f), new Vector3f(way).mul(-3), .22f, BossMesh.glow(0xA8BCDC, .4f), FULL);
        } else {
            thrown(ps, b, LUMPS, SCHIST, new Vector3f(way).mul(.4f), 4, .08f, .16f, .14f, since, -1.5f, s.getId(), light);
        }
    }

    // ---------------------------------------------------------------- Telluric Prison

    private static final Rock[] PILLARS = new Rock[9];

    static {
        for (int i = 0; i < 9; i++) {
            // Three of each: the foot, the shaft, the claw at its end
            int k = i % 3;
            PILLARS[i] = k == 0 ? Rock.pillar(180 + i, 6, .34f, .27f, 1.3f) : k == 1 ? Rock.pillar(180 + i, 5, .27f, .2f, 1.3f) : Rock.pillar(180 + i, 5, .2f, .06f, 1.3f);
        }
    }

    static void prison(TerraScene s, Land land, float age, PoseStack ps, MultiBufferSource b, View view, int light) {
        float r = s.getSize(), over = age - (s.getLife() - TerraScene.PRISON_CRUMBLE);
        boolean pen = r > 2;
        int n = pen ? 20 : 7;
        for (int i = 0; i < n; i++) {
            int seed = s.getId() + i;
            float a = (i + .22f * swing(seed, 1)) * Mth.TWO_PI / n, tall = pen ? (i % 2 == 0 ? 1.25f : .9f) * (.9f + .2f * rnd(seed, 2)) : 1, fat = pen ? 1.35f : 1;
            float up = spring((age - i % 4 * .7f) / (TerraScene.PRISON_RISE - 1.5f));
            Vector3f out = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
            float ground = land.y(out.x * r, out.z * r);
            if (Float.isNaN(ground)) {
                ground = 0;
            }
            // Bowed outward, then in over whoever is there; a pen's stay open at the top, like claws
            float[][] bow = pen ? new float[][]{{r, -.3f}, {r + .28f, 1.15f * tall}, {r + .05f, 2.4f * tall}, {r - .75f, 3.4f * tall}}
                    : new float[][]{{r + .05f, -.3f}, {r + .2f, 1.0f}, {r - .18f, 2.15f}, {.12f, 3.05f}};
            for (int k = 0; k < 3; k++) {
                Vector3f p0 = new Vector3f(out).mul(bow[k][0]).add(0, bow[k][1], 0), p1 = new Vector3f(out).mul(bow[k + 1][0]).add(0, bow[k + 1][1], 0);
                Vector3f d = new Vector3f(p1).sub(p0);
                float len = d.length() * 1.16f;
                Vector3f at = new Vector3f(p0).add(0, ground - (1 - up) * 3.9f * tall, 0);
                Quaternionf turn = basis(d, out);
                float size = 1;
                if (over > 0) {
                    float t = Math.max(0, over - rnd(seed, k + 5) * 3), low = ground + .15f - at.y;
                    at.add(out.x * .05f * t * (k + 1) * swing(seed, k + 8), Math.max(low, -.05f * t * t), out.z * .05f * t * (k + 1) * swing(seed, k + 8));
                    turn.mul(new Quaternionf().rotationXYZ(swing(seed, k) * .16f * t, 0, swing(seed, k + 3) * .16f * t));
                    size = 1 - ramp(over, 7, 12);
                }
                PILLARS[(i * 3 + k) % 9].draw(solid(b, k == 1 ? TerraLook.DEEPSLATE : TerraLook.COBBLED_DEEPSLATE), ps, at, turn, fat * size, len / 1.3f * size, fat * size, shade(.92f + .08f * rnd(seed, 9)), light);
            }
            // The ground heaped where it came through
            float heap = Math.min(1, up) * (1 - ramp(over, 6, 12));
            for (int k = 0; k < 2; k++) {
                Vector3f o = new Vector3f(out).rotateY((k * 2 - 1) * .55f / r).mul(r + .32f * swing(seed, 12 + k));
                stone(ps, b, LUMPS[(i + k * 3) % 8], RUBBLE[(i + k) % 4], new Vector3f(o.x, ground + .06f, o.z), tumble(seed + k * 40, 0), (pen ? .62f : .48f) * heap, WHITE, light);
            }
            cracked(ps, b, land, out.x * r, out.z * r, true, .8f * heap, light);
        }
        if (!pen) {
            // The stone that closes it
            stone(ps, b, LUMPS[2], TerraLook.COBBLED_DEEPSLATE, new Vector3f(0, 3.12f - (1 - spring((age - 2) / (TerraScene.PRISON_RISE - 1.5f))) * 4 - Math.max(0, over) * .3f, 0), new Quaternionf(), .68f * (1 - ramp(over, 7, 12)), WHITE, light);
        }
        // The seal of it: a ring of fire under the ground, seen through its cracks
        float open = ramp(age, 0, 5) * (1 - ramp(over, 0, 9));
        for (int i = 0; i < (pen ? 14 : 6); i++) {
            float a = i * Mth.TWO_PI / (pen ? 14 : 6), step = Mth.TWO_PI / (pen ? 14 : 6) * r;
            Vector3f at = new Vector3f(Mth.cos(a) * r, 0, Mth.sin(a) * r);
            fissure(ps, b, land, at, new Vector3f(-Mth.sin(a + .12f), 0, Mth.cos(a + .12f)), step * 1.05f, 9, pen ? .17f : .11f, x -> .8f + .18f * Mth.sin(age * .14f + x + a * 2), open, i * 3, age, light);
        }
        if (age < 16) {
            for (int i = 0; i < (pen ? 34 : 14); i++) {
                float a = i * Mth.TWO_PI / (pen ? 17 : 7) + .3f + rnd(i, 3), o = r + .5f * swing(i, 4) + age * .03f;
                dust(ps, b, view, new Vector3f(Mth.cos(a) * o, .3f + age * .08f * rnd(i, 5), Mth.sin(a) * o), .8f + .5f * rnd(i, 6), (age - 1 - 3 * rnd(i, 7)) / 12, .8f, 0xB8B4B0, light);
            }
        }
        thrown(ps, b, LUMPS, RUBBLE, new Vector3f(0, .1f, 0), pen ? 18 : 9, r * .1f, .4f, .2f, age - 3, 0, s.getId(), light);
    }

    // ---------------------------------------------------------------- Obsidian Dance

    private static final Rock[] SHARDS = new Rock[TerraScene.SHARDS];

    static {
        for (int i = 0; i < SHARDS.length; i++) {
            SHARDS[i] = Rock.blade(210 + i, 1.45f, .42f, .17f);
        }
    }

    /** Where shard {@code i} is at {@code age}, from the scene's place: hovering, on its way to whom it was sent to, or on its way back. */
    private static Vector3f shardAt(TerraScene s, int i, float age, Vector3f feet, @javax.annotation.Nullable Vector3f foe) {
        Vector3f home = TerraScene.hover(i, age).toVector3f().add(feet);
        float t = age - s.shardSince(i);
        if (foe == null || t < 0 || t > TerraScene.OUT + TerraScene.BACK) {
            return home;
        }
        Vector3f way = new Vector3f(foe).sub(home), aside = new Vector3f(way).cross(0, 1, 0);
        if (aside.lengthSquared() < 1.0E-4f) {
            aside.set(1, 0, 0);
        }
        // Each comes from its own side: out wide, over, or under
        float a = i * 2.4f;
        aside.normalize().mul(Mth.cos(a) * 2.6f).add(0, 1.3f + 1.3f * Mth.sin(a), 0);
        if (t < TerraScene.OUT) {
            float k = t / TerraScene.OUT, u = k * k * (1.6f - .6f * k);
            return home.lerp(foe, u).add(aside.mul(Mth.sin(u * Mth.PI) * (1 - u * .3f)));
        }
        float k = (t - TerraScene.OUT) / TerraScene.BACK, u = 1 - k * k * (3 - 2 * k);
        // On through them, round, and home
        Vector3f past = new Vector3f(foe).add(new Vector3f(way).normalize(2.2f * Mth.sin(Math.min(1, k * 2) * Mth.HALF_PI)));
        return home.lerp(past, u).add(aside.mul(-.8f * Mth.sin(u * Mth.PI)));
    }

    static void dance(TerraScene s, float age, float since, float pt, Vector3f feet, PoseStack ps, MultiBufferSource b, View view, int light) {
        float born = ramp(age, 0, 9), end = ramp(age, s.getLife() - 10, s.getLife());
        boolean blade = s.state() == 1 && since < TerraScene.BLADE_FORM + TerraScene.BLADE_SWING + TerraScene.BLADE_BACK;
        float formed = blade ? ramp(since, 0, TerraScene.BLADE_FORM - 1) * (1 - ramp(since, TerraScene.BLADE_FORM + TerraScene.BLADE_SWING + 1, TerraScene.BLADE_FORM + TerraScene.BLADE_SWING + TerraScene.BLADE_BACK)) : 0;
        VertexConsumer trail = BossMesh.light(b, BossMesh.BEAM);
        // The blade's heading: back over the right shoulder, then round before them
        float swung = blade ? Mth.clamp((since - TerraScene.BLADE_FORM) / TerraScene.BLADE_SWING, 0, 1) : 0;
        Vector3f face = new Vector3f((float) s.aim().x, 0, (float) s.aim().z).normalize();
        float turnTo = Mth.lerp(swung * swung * (3 - 2 * swung), -1.95f, 1.95f);
        Vector3f arm = new Vector3f(face).rotateY(turnTo), hilt = new Vector3f(feet).add(0, 1.15f, 0);
        for (int i = 0; i < TerraScene.SHARDS; i++) {
            Entity foe = s.shardTarget(i) >= 0 ? s.level().getEntity(s.shardTarget(i)) : null;
            Vector3f to = foe == null ? null : foe.getPosition(pt).subtract(s.getPosition(pt)).toVector3f().add(0, foe.getBbHeight() * .55f, 0);
            Vector3f[] past = new Vector3f[9];
            for (int k = 0; k < past.length; k++) {
                past[k] = shardAt(s, i, age - k * .55f, feet, to);
            }
            Vector3f at = past[0], way = new Vector3f(at).sub(past[1]);
            float gone = age - s.shardSince(i);
            boolean sent = gone < TerraScene.OUT + TerraScene.BACK;
            // Hovering: point down, its face outward, swaying; sent: point first, spinning
            Vector3f out = new Vector3f(at).sub(feet).setComponent(1, 0);
            Quaternionf turn = basis(out.lengthSquared() < 1.0E-5f ? new Vector3f(1, 0, 0) : out, new Vector3f(out).mul(-.22f - .1f * Mth.sin(age * .08f + i)).add(way.x * 1.5f, -1, way.z * 1.5f));
            if (sent) {
                float aim = ramp(gone, 0, 2.5f) * (1 - ramp(gone, TerraScene.OUT + TerraScene.BACK - 3, TerraScene.OUT + TerraScene.BACK));
                turn.slerp(along(way.lengthSquared() < 1.0E-7f ? new Vector3f(0, 0, 1) : way).rotateZ(gone * .9f), aim);
            }
            float size = 1;
            if (formed > 0) {
                float r = 1.3f + i * .67f;
                at = new Vector3f(at).lerp(new Vector3f(arm).mul(r).add(hilt).add(0, (i % 2 == 0 ? .035f : -.035f), 0), formed);
                turn.slerp(along(arm), formed);
                size = 1 + formed * (i == 0 ? .3f : .85f - .05f * i);
            }
            // Out of the ground at first; back into it at the last
            at.y += -(1 - born) * (1.8f + i * .15f) - end * 1.9f;
            stone(ps, b, SHARDS[i], i % 2 == 0 ? TerraLook.OBSIDIAN : TerraLook.CRYING_OBSIDIAN, at, turn, size * (1 - end * .7f), WHITE, lit(light, 9));
            // Violet light along its two edges
            float k = (.55f + .3f * formed) * born * (1 - end);
            for (int e = -1; e <= 1; e += 2) {
                Vector3f a0 = turn.transform(new Vector3f(e * .21f, 0, -.42f).mul(size)).add(at), a1 = turn.transform(new Vector3f(e * .21f, 0, .17f).mul(size)).add(at), a2 = turn.transform(new Vector3f(0, 0, .91f).mul(size)).add(at);
                RitualMesh.thread(trail, ps.last(), view.eye(), new Vector3f[]{a0, a1, a2}, .07f * size, new int[]{BossMesh.glow(VIOLET, k * .4f), BossMesh.glow(VIOLET, k), BossMesh.glow(0xE0C8FF, k)}, FULL);
            }
            if (formed < .3f) {
                int[] fade = new int[past.length];
                for (int j = 0; j < fade.length; j++) {
                    past[j].y += j == 0 ? 0 : -(1 - born) * (1.8f + i * .15f) - end * 1.9f;
                    fade[j] = BossMesh.glow(j < 2 ? 0xC79BFF : VIOLET, (sent ? .9f : .5f) * (1 - j / (past.length - 1f)) * born * (1 - end));
                }
                RitualMesh.thread(trail, ps.last(), view.eye(), past, sent ? .16f : .08f, fade, FULL);
            }
        }
        if (formed > .5f && swung > 0) {
            // The way it swept, still in the air
            float left = 1 - ramp(since, TerraScene.BLADE_FORM + TerraScene.BLADE_SWING, TerraScene.BLADE_FORM + TerraScene.BLADE_SWING + 5);
            float from = Math.max(-1.95f, turnTo - 1.7f), span = turnTo - from;
            VertexConsumer c = BossMesh.light(b, BossMesh.BEAM);
            for (int j = 0; j < 12; j++) {
                // Faint within, bright on the edge its point drew
                float a0 = turnTo - span * j / 12, a1 = turnTo - span * (j + 1) / 12;
                int c0 = BossMesh.glow(0xB070FF, .95f * (1 - j / 12f) * left), c1 = BossMesh.glow(0xB070FF, .95f * (1 - (j + 1) / 12f) * left);
                Vector3f d0 = new Vector3f(face).rotateY(a0), d1 = new Vector3f(face).rotateY(a1);
                for (int k = 0; k < 2; k++) {
                    float in = k == 0 ? 2.4f + j * .16f : 5.9f, out = k == 0 ? 5.9f : 6.25f, vi = k == 0 ? 0 : .5f, vo = k == 0 ? .5f : 1;
                    BossMesh.quad2(c, ps.last(), new Vector3f(d0).mul(in).add(hilt), new Vector3f(d0).mul(out).add(hilt), new Vector3f(d1).mul(out).add(hilt), new Vector3f(d1).mul(k == 0 ? in + .16f : in).add(hilt),
                            .5f, vi, .5f, vo, .5f, vo, .5f, vi, c0, c1, FULL);
                }
            }
        }
    }
}
