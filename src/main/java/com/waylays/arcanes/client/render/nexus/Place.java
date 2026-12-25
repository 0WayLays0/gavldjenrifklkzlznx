package com.waylays.arcanes.client.render.nexus;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the film is played: the very place the spell was cast in, as the film needs to know it (its own measures: the Nexus on the origin, whoever plays it on +Z). How the ground goes, where there is a
 * wall to fasten a chain to, how high the ceiling is, and copies of the blocks round about, for those that seem to come off. Nothing of the place itself is ever touched.
 */
final class Place {
    static final int HALF = 14;
    /** What a chain is fastened to: eight places; whether there is a wall there (else it comes out of a black rift in the air). */
    final Vector3f[] holds = new Vector3f[8];
    final boolean[] firm = new boolean[8];
    /** How high the ground is, block by block, from -HALF to HALF both ways. */
    final float[] ground = new float[(2 * HALF + 1) * (2 * HALF + 1)];
    /** Where whoever plays it stands at first; how high the ceiling is (or where the sky is taken to crack); how bright the place is (0 to 1). */
    float start = 10.6f, ceiling = 14, day = 1;
    final List<Stone> stones = new ArrayList<>();

    /** A copy of a block: its faces round its middle (four corners, four places in the picture, which way they look, their colour), where it is, what it does. */
    static final class Stone {
        static final int CIRCLES = 0, PARTS = 1, FALLS = 2;
        final Vector3f home = new Vector3f();
        final List<float[]> faces = new ArrayList<>();
        final List<Integer> tints = new ArrayList<>();
        ResourceLocation picture;
        int role;
        float seed;
    }

    /** Which way the eight chains go: two and two to the sides from the wrists, two low behind, two up. */
    static final Vector3f[] WAYS = {new Vector3f(-1, .12f, -.15f), new Vector3f(1, .12f, -.15f), new Vector3f(-.62f, -.10f, .75f), new Vector3f(.62f, -.10f, .75f), new Vector3f(-1, .55f, .25f), new Vector3f(1, .55f, .25f),
            new Vector3f(-.45f, 1, -.35f), new Vector3f(.45f, 1, .30f)};

    Place() {
        for (int i = 0; i < 8; i++) {
            holds[i] = new Vector3f(WAYS[i]).normalize().mul(13).add(0, Film.HANG_Y + 1.2f, Film.HANG_Z);
            holds[i].y = Math.max(.3f, holds[i].y);
        }
    }

    static int cell(int x, int z) {
        return (Mth.clamp(z, -HALF, HALF) + HALF) * (2 * HALF + 1) + Mth.clamp(x, -HALF, HALF) + HALF;
    }

    /** How high the ground is at (x, z). */
    float ground(float x, float z) {
        int i = Mth.floor(x), j = Mth.floor(z);
        float u = x - i, v = z - j;
        // On a step one is on it or under it: no slope but over the last third
        u = Mth.clamp((u - .33f) * 3, 0, 1);
        v = Mth.clamp((v - .33f) * 3, 0, 1);
        return Mth.lerp(v, Mth.lerp(u, ground[cell(i, j)], ground[cell(i + 1, j)]), Mth.lerp(u, ground[cell(i, j + 1)], ground[cell(i + 1, j + 1)]));
    }
}
