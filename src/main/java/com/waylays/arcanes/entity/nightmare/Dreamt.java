package com.waylays.arcanes.entity.nightmare;

/** The sceneries of Oneiric World: a maze where the ground is flat, a passage without end, isles adrift in a sky. */
public enum Dreamt {
    MAZE, PASSAGE, ISLES;

    public static Dreamt of(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
