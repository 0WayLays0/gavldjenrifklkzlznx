package com.waylays.arcanes.client.render.pollution;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.RenderHelper;
import com.waylays.arcanes.client.render.SpellRenderTypes;
import com.waylays.arcanes.client.render.boss.BossMesh;
import com.waylays.arcanes.client.render.ritual.RitualMesh;
import com.waylays.arcanes.client.render.water.WaterMesh.View;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The blood-red smoke of Polluted Magic and the lightning in it. The smoke is dozens of soft puffs laid over each other
 * (each one a little cloud worked out as a volume, see tools/smog_kit.py), dusky plum where no light reaches and red
 * where it does; the lightning lights the puffs near it, from inside, as it does a real cloud.
 */
final class Smog {
    /** Sixteen puffs, four a row: heaps (rows 0 and 2), long banks (1), torn ones (3). */
    static final ResourceLocation SMOG = ArcanesOublies.id("textures/entity/polluted/smog.png");
    static final int FULL = LightTexture.FULL_BRIGHT, RED = 0xFF1830, DEEP = 0x9C0A1C, HOT = 0xFFD6D0;

    private record Lit(Vector3f at, float k, float reach) {}

    private record Bolt(Vector3f from, Vector3f to, int seed, float k, float width, int forks) {}

    final PoseStack ps;
    final MultiBufferSource buffer;
    final View view;
    private final VertexConsumer smoke;
    private final List<Lit> lights = new ArrayList<>();
    private final List<Bolt> bolts = new ArrayList<>();
    /** The ground's height: a puff is kept high enough over it that its own soft foot, not the ground, ends it. */
    float floor;

    Smog(PoseStack ps, MultiBufferSource buffer, View view) {
        this.ps = ps;
        this.buffer = buffer;
        this.view = view;
        this.smoke = buffer.getBuffer(SpellRenderTypes.smoke(SMOG));
    }

    static float h(int seed) {
        return BossMesh.hash(seed);
    }

    static float ramp(float x, float a, float b) {
        return BossMesh.ramp(x, a, b);
    }

    // ---------------------------------------------------------------- smoke

    /**
     * A puff at {@code at}, {@code size} across, {@code bright} (0 dusk to 1 full red) before any lightning, {@code there}
     * (0 to 1) thick. One the eye is in thins out, so that it never slaps the whole screen.
     */
    void puff(Vector3f at, float size, float lean, int which, float bright, float there) {
        at.y = Math.max(at.y, floor + size * .41f);
        there *= ramp(at.distance(view.eye()), size * .16f, size * .55f);
        if (there < .015f || size < .02f) {
            return;
        }
        float k = bright;
        for (Lit l : lights) {
            float d = at.distance(l.at) / l.reach;
            if (d < 1) {
                k += l.k * (1 - d) * (1 - d);
            }
        }
        k = Mth.clamp(k, 0, 1);
        int tint = BossMesh.mix(0x58323E, 0xFFFFFF, k);
        RitualMesh.billboard(smoke, ps, view, at, size, lean, which & 15, BossMesh.argb(tint, Math.min(1, there)), FULL);
    }

    /**
     * The {@code n}th puff of a cloud that keeps making and losing them: it swells, rises and thins over about
     * {@code life} ticks, then another takes its place somewhere else. {@code k} is the puff's number, {@code place} says where.
     */
    void living(int seed, int k, float age, float life, Place place, float size, float there) {
        float t = age / (life * (.75f + .5f * h(seed + k * 5))) + h(seed + k * 7);
        int turn = Mth.floor(t), s = seed + k * 131 + turn * 977;
        float f = t - turn;
        // Early on the cloud is whole at once: its first puffs are there from the start
        float shown = Mth.sin(f * Mth.PI);
        shown = 1 - (1 - shown) * (1 - shown);
        Spot spot = place.at(s, f);
        puff(spot.at, size * spot.size * (.82f + .36f * f), (h(s + 3) - .5f) * .7f, spot.torn ? 12 + (s & 3) : s & 11, spot.bright, there * shown);
    }

    /** Where a puff is, how bright, how large (of the cloud's own size), whether it is one of the torn ones. */
    record Spot(Vector3f at, float bright, float size, boolean torn) {}

    interface Place {
        Spot at(int seed, float f);
    }

    /** Smoke lying flat over the ground, that the puffs come out of. */
    void pool(float x, float y, float z, float size, float spin, int which, float bright, float there) {
        int cell = which & 11;
        float half = size / 2, cos = Mth.cos(spin) * half, sin = Mth.sin(spin) * half, u = (cell % 4) * .25f, v = (cell / 4) * .25f;
        int c = BossMesh.argb(BossMesh.mix(0x58323E, 0xFFFFFF, bright), there);
        PoseStack.Pose p = ps.last();
        RenderHelper.vertex(smoke, p, x - cos - sin, y, z - sin + cos, u, v + .25f, c, FULL, 0, 1, 0);
        RenderHelper.vertex(smoke, p, x + cos - sin, y, z + sin + cos, u + .25f, v + .25f, c, FULL, 0, 1, 0);
        RenderHelper.vertex(smoke, p, x + cos + sin, y, z + sin - cos, u + .25f, v, c, FULL, 0, 1, 0);
        RenderHelper.vertex(smoke, p, x - cos + sin, y, z - sin - cos, u, v, c, FULL, 0, 1, 0);
    }

    // ---------------------------------------------------------------- lightning

    /** A bolt to be drawn over the smoke, {@code k} (0 to 1) strong; it lights the smoke round it from now on. */
    void bolt(Vector3f from, Vector3f to, int seed, float k, float width, int forks) {
        if (k > .03f) {
            bolts.add(new Bolt(from, to, seed, Math.min(1, k), width, forks));
            float len = from.distance(to);
            lights.add(new Lit(new Vector3f(from).lerp(to, .5f), .75f * k, 1.6f + len * .55f + width));
            lights.add(new Lit(to, .8f * k, 1.4f + width));
        }
    }

    /** Lights the smoke round {@code at}. */
    void light(Vector3f at, float k, float reach) {
        if (k > .02f) {
            lights.add(new Lit(at, k, reach));
        }
    }

    /**
     * How strong the {@code i}th lightning of a cloud is now, and which one it is: each strikes, flickers twice and dies,
     * a few ticks each, then another comes. Returns the strength; {@code seed + strike(...)} tells them apart.
     */
    static float strike(float age, int seed, int i, float every) {
        float t = age / every + h(seed + i * 17) * 3;
        float f = (t - Mth.floor(t)) * every;
        float k = f < 1 ? 1 : f < 2 ? .35f : f < 3.2f ? .95f : Math.max(0, .8f - (f - 3.2f) * .22f);
        // Now and then one does not come
        return h(seed + i * 29 + Mth.floor(t) * 53) < .16f ? 0 : k;
    }

    static int beat(float age, int seed, int i, float every) {
        return Mth.floor(age / every + h(seed + i * 17) * 3) * 7919 + i * 389 + seed;
    }

    /** Draws the bolts given so far, over the smoke: a wide halo, a red body, a core nearly white, forks off it, flares at its ends. */
    void strikeAll() {
        for (Bolt b : bolts) {
            float len = b.from.distance(b.to);
            int n = Mth.clamp((int) (len * 2.4f), 6, 20);
            Vector3f[] way = BossMesh.jagged(b.from, b.to, n, .34f / (1 + len * .05f), b.seed);
            stroke(way, b.width, b.k, 1);
            for (int i = 0; i < b.forks; i++) {
                int s = b.seed * 3 + i * 71, at = 1 + (int) (h(s) * (n - 2));
                Vector3f d = new Vector3f(b.to).sub(b.from).mul(.22f + .25f * h(s + 1));
                float side = len * (.18f + .2f * h(s + 2)), a = h(s + 3) * Mth.TWO_PI;
                Vector3f end = new Vector3f(way[at]).add(d).add(Mth.cos(a) * side, Mth.sin(a) * side * .7f, Mth.sin(a * 1.7f) * side);
                stroke(BossMesh.jagged(way[at], end, 6, .4f, s + 9), b.width * .55f, b.k * .8f, .15f);
            }
            glow(b.from, b.width * 1.5f, RED, .5f * b.k);
            glow(b.to, b.width * 2.6f, RED, .75f * b.k);
            glow(b.to, b.width * .9f, HOT, .9f * b.k);
        }
        bolts.clear();
    }

    private void stroke(Vector3f[] way, float width, float k, float tip) {
        int n = way.length;
        int[] halo = new int[n], body = new int[n], core = new int[n];
        for (int i = 0; i < n; i++) {
            // Fading where it passes right by the eye: a bolt is a line, never a white wall
            float f = (1 + (tip - 1) * i / (n - 1f)) * ramp(way[i].distance(view.eye()), .7f, 3.2f);
            halo[i] = BossMesh.glow(DEEP, .8f * k * f);
            body[i] = BossMesh.glow(RED, k * f);
            core[i] = BossMesh.glow(HOT, k * f);
        }
        VertexConsumer c = BossMesh.light(buffer, BossMesh.BEAM);
        RitualMesh.thread(c, ps.last(), view.eye(), way, width * 1.25f, halo, FULL);
        RitualMesh.thread(c, ps.last(), view.eye(), way, width * .5f, body, FULL);
        RitualMesh.thread(c, ps.last(), view.eye(), way, width * .24f, core, FULL);
    }

    void glow(Vector3f at, float size, int rgb, float k) {
        k *= ramp(at.distance(view.eye()), size * .3f, size);
        if (k > .01f) {
            RitualMesh.billboard(BossMesh.light(buffer, BossMesh.GLOW), ps, view, at, size, 0, -1, BossMesh.glow(rgb, k), FULL);
        }
    }
}
