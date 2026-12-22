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
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

import static com.waylays.arcanes.client.render.terra.TerraKit.*;

/**
 * The Crystal Cathedral: columns, spires and ribs of the game's amethyst, violet or turned to turquoise, and a rose window of
 * its stained glass over the choir; and the new clusters its veins run to.
 */
final class CathedralModel {
    private static final List<TerraScene.Crystal> CHURCH = TerraScene.CHURCH;
    private static final Rock[] TALL = new Rock[CHURCH.size()], SMALL = new Rock[5], SHARDS = new Rock[4];
    /** A rib of the vault, a block long. */
    private static final Rock RIB = Rock.crystal(330, .15f, 1);

    static {
        for (int i = 0; i < TALL.length; i++) {
            TALL[i] = Rock.crystal(300 + i, CHURCH.get(i).thick(), CHURCH.get(i).tall());
        }
        for (int i = 0; i < SMALL.length; i++) {
            SMALL[i] = Rock.crystal(340 + i, .30f + .03f * i, 1.7f + .35f * i);
        }
        for (int i = 0; i < SHARDS.length; i++) {
            SHARDS[i] = Rock.crystal(350 + i, .2f, .9f);
        }
    }

    private CathedralModel() {}

    private static ResourceLocation stuff(float hue) {
        return hue > .5f ? TerraLook.AMETHYST : TerraLook.turquoise();
    }

    private static int light(float hue) {
        return hue > .5f ? 0xB070FF : TURQUOISE;
    }

    /**
     * A crystal come out of the ground at {@code at}, {@code grown} (0 to 1, or a little past it) of its height, leaning with its
     * smaller ones round its foot; {@code broken}: ticks since it shattered (0 or less: whole).
     */
    private static void cluster(PoseStack ps, MultiBufferSource b, View view, Rock rock, float tall, float thick, Vector3f at, Vector3f up, float hue, float grown, float broken,
                                float size, int seed, int light) {
        int bright = lit(light, 14);
        Quaternionf turn = basis(up, new Vector3f(Mth.cos(seed), 0, Mth.sin(seed)));
        if (broken > 0) {
            // In pieces, all up its height, and down they come
            int n = 4 + (int) (tall * .8f);
            for (int i = 0; i < n; i++) {
                float h = (i + .5f) / n * tall * size, a = i * 2.4f + seed, v = (.05f + .13f * rnd(seed + i, 1));
                Vector3f p = new Vector3f(up).mul(h).add(at).add(Mth.cos(a) * (thick * .5f + v * broken), .12f * broken * rnd(seed + i, 2) - .034f * broken * broken, Mth.sin(a) * (thick * .5f + v * broken));
                if (p.y > at.y - .4f) {
                    stone(ps, b, SHARDS[i % 4], stuff(i % 3 == 0 ? 1 - hue : hue), p, tumble(seed + i, broken * .4f), size * thick * (1.7f + rnd(seed + i, 3)) * (1 - ramp(broken, 8, 16)), WHITE, bright);
                }
            }
            glow(ps, b, view, new Vector3f(up).mul(tall * .45f * size).add(at), tall * 1.1f * size, light(hue), .8f * (1 - broken / 6));
            return;
        }
        if (grown <= 0) {
            return;
        }
        Vector3f foot = new Vector3f(up).mul(-(1 - grown) * tall * size - .15f).add(at);
        stone(ps, b, rock, stuff(hue), foot, turn, size, WHITE, bright);
        for (int i = 0; i < 4; i++) {
            float a = seed + (i + .4f * swing(seed, i)) * Mth.HALF_PI, k = Mth.clamp(grown * 1.5f - .3f - .1f * i, 0, 1.04f), s = thick * (.95f + .5f * rnd(seed, i + 5)) * size;
            Vector3f o = new Vector3f(Mth.cos(a), 0, Mth.sin(a)), lean = new Vector3f(o).mul(.42f + .25f * rnd(seed, i + 9)).add(0, 1, 0).normalize();
            Vector3f p = new Vector3f(o).mul(thick * .8f * size).add(at).add(new Vector3f(lean).mul(-(1 - k) * 2.6f * s - .1f));
            stone(ps, b, SMALL[(i + seed) % 5], stuff(i % 2 == 0 ? 1 - hue : hue), p, basis(lean, o), s, WHITE, bright);
        }
        // Light in it, and round its foot
        float pulse = .8f + .2f * Mth.sin(seed + grown * 3);
        BossMesh.pool(BossMesh.light(b, BossMesh.GLOW), ps.last(), at.x, at.y + .06f, at.z, thick * 6 * size, 0, BossMesh.glow(light(hue), .5f * Math.min(1, grown) * pulse), FULL);
        glow(ps, b, view, new Vector3f(up).mul(tall * .55f * size * Math.min(1, grown)).add(at), tall * .75f * size, light(hue), .16f * Math.min(1, grown));
    }

    /** How far a crystal that comes at {@code from} is out of the ground. */
    private static float grown(float age, float from) {
        return spring((age - from) / TerraScene.GROWING);
    }

    static void cathedral(TerraScene s, Land land, float age, PoseStack ps, MultiBufferSource b, View view, int light) {
        float size = s.getSize(), broken = age - (s.getLife() - TerraScene.SHATTER);
        Vec3 here = s.position();
        Vector3f f = new Vector3f((float) s.aim().x, 0, (float) s.aim().z).normalize(), right = new Vector3f(-f.z, 0, f.x);
        Vector3f[] tops = new Vector3f[CHURCH.size()];
        float left = 1 - Mth.clamp(broken / 6, 0, 1);
        for (int i = 0; i < CHURCH.size(); i++) {
            TerraScene.Crystal c = CHURCH.get(i);
            Vec3 w = s.stands(c);
            float x = (float) (w.x - here.x), z = (float) (w.z - here.z), y = land.y(x, z);
            Vector3f at = new Vector3f(x, Float.isNaN(y) ? 0 : y, z), up = new Vector3f(right).mul(c.leanX()).add(new Vector3f(f).mul(c.leanZ())).add(0, 1, 0).normalize();
            tops[i] = new Vector3f(up).mul(c.tall() * size).add(at);
            // The ground splits a little before it comes
            float near = ramp(age, 0, c.at()) * left;
            for (int k = 0; k < 3; k++) {
                float a = i + k * 2.1f;
                split(ps, b, land, at, new Vector3f(Mth.cos(a), 0, Mth.sin(a)), (1.4f + c.thick()) * size, near, c.hue(), i * 5 + k, light);
            }
            cluster(ps, b, view, TALL[i], c.tall(), c.thick(), at, up, c.hue(), grown(age, c.at()), broken - i % 4, size, 17 + i * 5, light);
        }
        // The vault: from each pair of columns two ribs lean together over the nave, and a ridge joins them
        int bright = lit(light, 14);
        Vector3f before = null;
        for (int row = 0; row < 4 && broken <= 2; row++) {
            Vector3f l = tops[row * 2], r = tops[row * 2 + 1], mid = new Vector3f(l).add(r).mul(.5f).add(0, 2.7f * size, 0);
            float k = ramp(age, CHURCH.get(row * 2).at() + 7, CHURCH.get(row * 2).at() + 15);
            for (Vector3f from : new Vector3f[]{l, r}) {
                // A pointed arch: bowed outward on its way up
                Vector3f knee = new Vector3f(from).lerp(mid, .5f).add(new Vector3f(from).sub(mid).setComponent(1, 0).mul(.13f)).add(0, .45f * size, 0);
                Vector3f a = new Vector3f(from).add(0, -.7f * size, 0);
                rib(ps, b, a, knee, k * 2, row % 2 == 0 ? 0 : 1, size, bright);
                rib(ps, b, knee, mid, k * 2 - 1, row % 2 == 0 ? 0 : 1, size, bright);
            }
            if (before != null) {
                rib(ps, b, before, mid, k * 2 - 1, .3f, size * .9f, bright);
            }
            glow(ps, b, view, mid, 1.6f * size, 0xD8F4FF, .5f * ramp(k, .7f, 1));
            before = mid;
        }
        if (broken <= 3) {
            rose(s, age, f, right, size, left, ps, b, view, land);
        }
    }

    /** The ground split round a crystal to come: light of its colour in the split. */
    private static void split(PoseStack ps, MultiBufferSource b, Land land, Vector3f at, Vector3f d, float len, float k, float hue, int seed, int light) {
        VertexConsumer c = solid(b, stuff(hue)), glow = BossMesh.light(b, BossMesh.GLOW);
        Vector3f side = new Vector3f(-d.z, 0, d.x);
        for (int i = 0; i * .25f < len * k; i++) {
            float s = i * .25f, w = Math.max(1, Math.round((1 - s / len) * 3 * (.5f + rnd(seed, i)))) / 16f, mid = Math.round(3.4f * Mth.sin(s * 2.4f + seed)) / 16f * Math.min(1, s);
            float x = at.x + d.x * s + side.x * mid, z = at.z + d.z * s + side.z * mid, y = land.y(x, z);
            if (Float.isNaN(y)) {
                continue;
            }
            Vector3f a = new Vector3f(x, y + .025f, z).sub(side.x * w, 0, side.z * w), e = new Vector3f(x, y + .025f, z).add(side.x * w, 0, side.z * w);
            Vector3f a1 = new Vector3f(a).add(d.x * .25f, 0, d.z * .25f), e1 = new Vector3f(e).add(d.x * .25f, 0, d.z * .25f);
            float u = (i % 4) * .25f;
            BossMesh.quad(c, ps.last(), a, e, e1, a1, u, .5f - w, u, .5f + w, u + .25f, .5f + w, u + .25f, .5f - w, WHITE, WHITE, FULL, new Vector3f(0, 1, 0));
            if (i % 3 == 0) {
                BossMesh.pool(glow, ps.last(), x, y + .05f, z, 1.1f, 0, BossMesh.glow(light(hue), .4f * k), FULL);
            }
        }
    }

    private static void rib(PoseStack ps, MultiBufferSource b, Vector3f from, Vector3f to, float k, float hue, float size, int light) {
        k = Mth.clamp(k, 0, 1);
        if (k <= .02f) {
            return;
        }
        Vector3f d = new Vector3f(to).sub(from);
        float len = d.length() * k * 1.06f;
        RIB.draw(solid(b, stuff(hue)), ps, from, basis(d, new Vector3f(0, 1, .01f)), size, len, size, WHITE, light);
    }

    /** The rose window: petals of the game's stained glass round an eye, in a ring of crystal, high between the spires of the choir. */
    private static void rose(TerraScene s, float age, Vector3f f, Vector3f right, float size, float left, PoseStack ps, MultiBufferSource b, View view, Land land) {
        float k = ramp(age, TerraScene.GROW_AT + 19, TerraScene.GROW_AT + 31);
        if (k <= .01f) {
            return;
        }
        float r = 2.25f * size;
        Vector3f c = new Vector3f(f).mul(7.35f * size).add(0, 6.4f * size, 0);
        PoseStack.Pose p = ps.last();
        Vector3f n = new Vector3f(f).negate();
        float turn = age * .006f;
        for (int ring = 0; ring < 2; ring++) {
            int m = ring == 0 ? 8 : 16;
            float in = ring == 0 ? .16f : .57f, out = ring == 0 ? .53f : .95f, spin = ring == 0 ? turn : -turn;
            for (int i = 0; i < m; i++) {
                float a = (i + .5f) * Mth.TWO_PI / m + spin, half = Mth.PI / m * .86f, open = Mth.clamp(k * 2.4f - ring * .7f - (float) i / m * .7f, 0, 1);
                if (open <= 0) {
                    continue;
                }
                ResourceLocation glass = ring == 0 ? (i % 2 == 0 ? TerraLook.CYAN_GLASS : TerraLook.PURPLE_GLASS) : i % 3 == 0 ? TerraLook.MAGENTA_GLASS : i % 3 == 1 ? TerraLook.CYAN_GLASS : TerraLook.PURPLE_GLASS;
                Vector3f a0 = ray(c, right, a - half * .8f, in * r), a1 = ray(c, right, a + half * .8f, in * r);
                Vector3f b0 = ray(c, right, a - half, Mth.lerp(open, in, out) * r), b1 = ray(c, right, a + half, Mth.lerp(open, in, out) * r);
                int look = BossMesh.argb(0xFFFFFF, .95f * left);
                BossMesh.quad(BossMesh.see(b, glass), p, a0, b0, b1, a1, 0, 0, 0, 1, 1, 1, 1, 0, look, look, FULL, n);
                int shine = BossMesh.glow(ring == 0 ? (i % 2 == 0 ? TURQUOISE : VIOLET) : i % 3 == 1 ? TURQUOISE : VIOLET, .55f * open * left);
                BossMesh.quad2(BossMesh.light(b, glass), p, a0, b0, b1, a1, 0, 0, 0, 1, 1, 1, 1, 0, shine, shine, FULL);
            }
        }
        int bright = FULL;
        for (int i = 0; i < 16; i++) {
            float a = i * Mth.TWO_PI / 16, b0 = (i + 1) * Mth.TWO_PI / 16;
            rib(ps, b, ray(c, right, a, r), ray(c, right, b0, r), k * 3 - i / 16f * 2, i % 2, size * .75f, bright);
            if (i % 2 == 0) {
                rib(ps, b, ray(c, right, a + turn, .55f * r), ray(c, right, a + turn + Mth.TWO_PI / 8, .55f * r), k * 3 - i / 16f * 2, .2f, size * .5f, bright);
            }
        }
        stone(ps, b, TerraModels.LUMPS[0], TerraLook.turquoise(), c, new Quaternionf().rotationZ(age * .02f), .62f * size * k * left, WHITE, bright);
        glow(ps, b, view, c, 7.5f * size, 0x7FD8F0, .30f * k * left);
        // Its light falling into the nave
        VertexConsumer beam = BossMesh.light(b, BossMesh.BEAM);
        for (int i = -2; i <= 2; i++) {
            Vector3f from = new Vector3f(right).mul(i * .75f * size).add(c), to = new Vector3f(right).mul(i * 1.7f * size).add(new Vector3f(f).mul(-1.5f * size));
            float y = land.y(to.x, to.z);
            to.y = Float.isNaN(y) ? 0 : y + .05f;
            RitualMesh.shaft(beam, p, view.eye(), from, to, 1.3f * size, BossMesh.glow(i % 2 == 0 ? TURQUOISE : VIOLET, .16f * k * left), FULL);
            BossMesh.pool(BossMesh.light(b, BossMesh.GLOW), p, to.x, to.y + .03f, to.z, 2.6f * size, 0, BossMesh.glow(i % 2 == 0 ? TURQUOISE : VIOLET, .45f * k * left), FULL);
        }
    }

    private static Vector3f ray(Vector3f c, Vector3f right, float a, float r) {
        return new Vector3f(right).mul(Mth.cos(a) * r).add(0, Mth.sin(a) * r, 0).add(c);
    }

    // ---------------------------------------------------------------- a vein, and what grows at its end

    private static final Rock GROWN = Rock.crystal(370, .8f, 4.6f);

    static void growth(TerraScene s, Land land, float age, PoseStack ps, MultiBufferSource b, View view, int light) {
        float far = s.getSize(), broken = age - (s.getLife() - TerraScene.SHATTER);
        Vector3f back = new Vector3f((float) s.aim().x, 0, (float) s.aim().z);
        if (back.lengthSquared() < 1.0E-4f) {
            back.set(0, 0, 1);
        }
        back.normalize();
        // The vein comes from the root crystal to here
        float run = Mth.clamp(age / TerraScene.VEIN, 0, 1), left = 1 - Mth.clamp(broken / 8, 0, 1);
        Vector3f from = new Vector3f(back).mul(far), way = new Vector3f(back).negate();
        split(ps, b, land, from, way, far * 1.6f, run * left / 1.6f, .1f, s.getId(), light);
        for (int i = 1; i < far * 1.4f; i++) {
            float at = i / 1.4f, k = spring((age - at / far * TerraScene.VEIN) / 5), side = (i % 2 == 0 ? .28f : -.28f);
            if (k <= 0 || broken > 0 || at > far - .9f) {
                continue;
            }
            Vector3f p = new Vector3f(way).mul(at).add(from).add(back.z * side, 0, -back.x * side);
            float y = land.y(p.x, p.z), big = .26f + .16f * rnd(i, 3);
            if (!Float.isNaN(y)) {
                Vector3f lean = new Vector3f(back.z * side * 1.6f, 1, -back.x * side * 1.6f);
                stone(ps, b, SMALL[i % 5], stuff(i % 3 == 0 ? 1 : 0), new Vector3f(p.x, y - (1 - k) * 2 * big, p.z), basis(lean, back), big, WHITE, lit(light, 14));
            }
        }
        float y = land.y(0, 0);
        cluster(ps, b, view, GROWN, 4.6f, .8f, new Vector3f(0, Float.isNaN(y) ? 0 : y, 0), new Vector3f(.05f, 1, -.04f).normalize(), s.getId() % 2 == 0 ? .1f : .9f,
                spring((age - TerraScene.VEIN) / TerraScene.GROWING), broken, 1, Math.floorMod(s.getId(), 50) + 5, light);
    }
}
