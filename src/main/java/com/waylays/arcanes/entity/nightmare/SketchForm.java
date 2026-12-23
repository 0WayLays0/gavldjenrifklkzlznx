package com.waylays.arcanes.entity.nightmare;

/** What can be drawn with Sketch of the Impossible, and the mana each asks for on top of the spell's: the more there is of it, the more it costs. */
public enum SketchForm {
    SWORD(0), SHIELD(10), PLATFORM(20), WALL(35);

    public final int mana;

    SketchForm(int mana) {
        this.mana = mana;
    }

    public static SketchForm of(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
