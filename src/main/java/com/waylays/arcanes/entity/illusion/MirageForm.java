package com.waylays.arcanes.entity.illusion;

import net.minecraft.util.Mth;

/** What a Mirage shows. Some draw creatures to them, some drive them off, one hides who stands behind it. */
public enum MirageForm {
    TREASURE("treasure", Pull.DRAWS, 1.6f),
    GUARDS("guards", Pull.DRAWS, 1.2f),
    BEAST("beast", Pull.SCARES, 1.8f),
    FIRE("fire", Pull.SCARES, 4),
    WALL("wall", Pull.HIDES, 4.5f),
    CHASM("chasm", Pull.SCARES, 3.5f);

    /** What it does to the creatures that see it. */
    public enum Pull { DRAWS, SCARES, HIDES }

    private final String id;
    private final Pull pull;
    private final float half;

    MirageForm(String id, Pull pull, float half) {
        this.id = id;
        this.pull = pull;
        this.half = half;
    }

    public String id() {
        return id;
    }

    public Pull pull() {
        return pull;
    }

    /** Half its width, in blocks. */
    public float half() {
        return half;
    }

    public static MirageForm of(int i) {
        MirageForm[] all = values();
        return all[Mth.clamp(i, 0, all.length - 1)];
    }
}
