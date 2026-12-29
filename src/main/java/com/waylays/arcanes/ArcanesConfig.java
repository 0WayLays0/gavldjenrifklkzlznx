package com.waylays.arcanes;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config (per world: {@code world/serverconfig/arcanes_oublies-server.toml}), for the staff.
 */
public final class ArcanesConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue EXPLOSIONS_BREAK_BLOCKS;
    public static final ModConfigSpec.IntValue MIN_CAST_TICKS;
    public static final ModConfigSpec.IntValue DOME_MARKS;
    public static final ModConfigSpec.DoubleValue DOME_LOCK_MINUTES;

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
                .comment("How many marks the Arcane Dome needs, each laid by a cast somewhere else, before it rises.")
                .defineInRange("arcaneDomeMarks", 6, 3, 12);
        DOME_LOCK_MINUTES = builder
                .comment("The Arcane Dome's price: for how long, in real minutes (it runs on while the player is away), its caster can use no",
                        "magic at all once it rises (fighting moves stay). Never in creative; /arcanes pardonrunes lifts it. 0 turns it off.")
                .defineInRange("arcaneDomeLockMinutes", 10.0, 0, 1440);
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
        return SPEC.isLoaded() ? DOME_MARKS.get() : 6;
    }

    public static double domeLockMinutes() {
        return SPEC.isLoaded() ? DOME_LOCK_MINUTES.get() : 10;
    }

    public static boolean explosionsBreakBlocks() {
        return SPEC.isLoaded() && EXPLOSIONS_BREAK_BLOCKS.get();
    }
}
