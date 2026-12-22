package com.waylays.arcanes.entity.umbra;

import net.minecraft.util.Mth;

/** What the Abyssal Forge can give shape to: four things to hold, and two to stand on or behind. */
public enum ForgeForm {
    BLADE, AXE, PICKAXE, SHIELD, BRIDGE, WALL;

    public String id() {
        return name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Whether it is put in the caster's hand (else: set in the world). */
    public boolean held() {
        return ordinal() <= SHIELD.ordinal();
    }

    public static ForgeForm of(int number) {
        ForgeForm[] all = values();
        return all[Mth.clamp(number, 0, all.length - 1)];
    }
}
