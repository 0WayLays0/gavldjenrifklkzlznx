package com.waylays.arcanes;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config (per world: {@code world/serverconfig/arcanes_oublies-server.toml}), for the staff.
 */
public final class ArcanesConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue EXPLOSIONS_BREAK_BLOCKS;
    public static final ModConfigSpec.IntValue MIN_CAST_TICKS;
    public static final ModConfigSpec.IntValue DOME_MARKS, DOME_HEALTH_LOSS, PHILOSOPHER_LEVELS, PHILOSOPHER_HEALTH_LOSS;
    public static final ModConfigSpec.DoubleValue DOME_HEALTH_HOURS, DOME_LOCK_HOURS, PHILOSOPHER_HOURS;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.push("explosion");
        EXPLOSIONS_BREAK_BLOCKS = builder
                .comment("Do Explosion school spells break blocks? Off by default (RP server): they only hurt enemies.")
                .define("explosionsBreakBlocks", false);
        builder.pop();
        builder.push("spells");
        MIN_CAST_TICKS = builder
                .comment("The shortest cast time of any spell a player casts, in ticks (20 = 1 s): Iron's spells, this mod's and every add-on's.",
                        "Instant spells are charged that long before they go off; charged spells shorter than that are drawn out to it.",
                        "Channelled spells and spells cast by mobs are left as they are. 0 turns it off.")
                .defineInRange("minCastTicks", 20, 0, 200);
        builder.pop();
        builder.push("rune_alchemy");
        DOME_MARKS = builder
                .comment("How many marks the Arcane Dome needs around a place before it forms.")
                .defineInRange("arcaneDomeMarks", 4, 3, 8);
        DOME_HEALTH_LOSS = builder
                .comment("The Arcane Dome's price: how much maximum health its caster loses (2 = one heart)...")
                .defineInRange("arcaneDomeHealthLoss", 10, 0, 18);
        DOME_HEALTH_HOURS = builder
                .comment("... and for how long, in real hours (it runs on while the player is away).")
                .defineInRange("arcaneDomeHealthHours", 3.0, 0, 48);
        DOME_LOCK_HOURS = builder
                .comment("How long, in real hours, its caster can cast no spell at all after the dome forms (fighting moves stay).")
                .defineInRange("arcaneDomeLockHours", 1.0, 0, 48);
        PHILOSOPHER_LEVELS = builder
                .comment("The Philosopher's Rune's price: the experience levels it takes...")
                .defineInRange("philosophersRuneLevels", 15, 0, 100);
        PHILOSOPHER_HEALTH_LOSS = builder
                .comment("... the maximum health its caster loses...")
                .defineInRange("philosophersRuneHealthLoss", 4, 0, 18);
        PHILOSOPHER_HOURS = builder
                .comment("... and for how long, in real hours.")
                .defineInRange("philosophersRuneHours", 1.0, 0, 48);
        builder.pop();
        SPEC = builder.build();
    }

    private ArcanesConfig() {}


    /** The shortest cast time of a player's spell, in ticks (see {@code spells.CastTimeFloor}). */
    public static int minCastTicks() {
        return SPEC.isLoaded() ? MIN_CAST_TICKS.get() : 20;
    }

    /** A value of the rune_alchemy part, or its default while the config is not loaded (the tests). */
    public static int domeMarks() {
        return SPEC.isLoaded() ? DOME_MARKS.get() : 4;
    }

    public static int domeHealthLoss() {
        return SPEC.isLoaded() ? DOME_HEALTH_LOSS.get() : 10;
    }

    public static double domeHealthHours() {
        return SPEC.isLoaded() ? DOME_HEALTH_HOURS.get() : 3;
    }

    public static double domeLockHours() {
        return SPEC.isLoaded() ? DOME_LOCK_HOURS.get() : 1;
    }

    public static int philosopherLevels() {
        return SPEC.isLoaded() ? PHILOSOPHER_LEVELS.get() : 15;
    }

    public static int philosopherHealthLoss() {
        return SPEC.isLoaded() ? PHILOSOPHER_HEALTH_LOSS.get() : 4;
    }

    public static double philosopherHours() {
        return SPEC.isLoaded() ? PHILOSOPHER_HOURS.get() : 1;
    }

    public static boolean explosionsBreakBlocks() {
        return SPEC.isLoaded() && EXPLOSIONS_BREAK_BLOCKS.get();
    }
}
