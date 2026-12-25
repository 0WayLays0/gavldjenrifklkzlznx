package com.waylays.arcanes.client.render.nexus;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Where the film is played: the very place the spell was cast in, as the film needs to know it (its own measures: the Nexus on the origin, whoever plays it on +Z): how the ground goes, how high the
 * ceiling is, and copies of a few blocks of the ground, for those that rise when nothing weighs any more. Nothing of the place itself is ever touched.
 */
final class Place {
    static final int HALF = 14;
    /** How high the ground is, block by block, from -HALF to HALF both ways. */
    final float[] ground = new float[(2 * HALF + 1) * (2 * HALF + 1)];
    /** Where whoever plays it stands at first; how high the ceiling is; how bright the place is (0 to 1). */
    float start = 10.6f, ceiling = 14, day = 1;
    final List<Stone> stones = new ArrayList<>();

    /** A copy of a block, or of a few that hold together: its faces round its middle (four corners, four places in the picture, which way they look), their colours, where it is. */
    static final class Stone {
        final Vector3f home = new Vector3f();
        final List<float[]> faces = new ArrayList<>();
        final List<Integer> tints = new ArrayList<>();
        ResourceLocation picture;
        float seed;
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
