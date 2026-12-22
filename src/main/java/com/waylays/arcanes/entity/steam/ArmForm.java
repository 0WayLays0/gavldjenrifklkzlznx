package com.waylays.arcanes.entity.steam;

import net.minecraft.util.Mth;

import java.util.Locale;

/** What the hand of the arcane prosthesis can be: itself, or one of the four its panel offers. */
public enum ArmForm {
    HAND, CANNON, BLADE, PINCER, SPRING;

    public static ArmForm of(int id) {
        return values()[Mth.clamp(id, 0, values().length - 1)];
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Ticks between two uses of it. */
    public int cooldown() {
        return switch (this) {
            case HAND -> 10;
            case CANNON -> 24;
            case BLADE -> 11;
            case PINCER -> 16;
            case SPRING -> 20;
        };
    }
}
