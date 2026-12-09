package com.waylays.arcanes.client.render.blocks;

import net.minecraft.util.Mth;

/** Small curves the block scenes are timed with. */
public final class Anim {
    private Anim() {}

    /** 0 before {@code a}, 1 after {@code b}, smoothly between. */
    public static float ramp(float x, float a, float b) {
        float t = Mth.clamp((x - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** 0 before {@code a}, 1 after {@code b}, straight between. */
    public static float line(float x, float a, float b) {
        return Mth.clamp((x - a) / (b - a), 0, 1);
    }

    /** A number between 0 and 1 of its own for {@code n}, the same each time. */
    public static float hash(int n) {
        int h = n * 0x27d4eb2d;
        h ^= h >>> 15;
        h *= 0x85ebca6b;
        h ^= h >>> 13;
        return (h & 0xFFFFFF) / 16777216f;
    }

    /** Overshoots a little before settling (an arrival with weight): 0 to 1. */
    public static float slam(float t) {
        t = Mth.clamp(t, 0, 1);
        return 1 + 2.2f * (t - 1) * (t - 1) * (t - 1) + 1.2f * (t - 1) * (t - 1);
    }
}
