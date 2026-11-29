package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.ArcanesOublies;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;

/**
 * The movesets of the Soldier's Longsword, the Glitch Blade and the Ring Chakrams under Epic Fight: new animations
 * (written by tools/moveset_animations.py), each weapon's combo, dash, air attack and idle stance, and an innate skill
 * of its own. Nothing happens without Epic Fight, and the weapons are ordinary weapons then.
 * <p>
 * Written for Epic Fight 21.17 (the version the mod is built and tested with) and kept working with 21.12, whose
 * weapon types and skill builder differ (see {@link EfWeapons} and {@link EfSkills}). If this version of Epic Fight
 * cannot take them, the game goes on without the movesets. This class touches no Epic Fight class itself.
 */
public final class EfMovesets {
    private EfMovesets() {}

    public static boolean active() {
        ModList mods = ModList.get();
        return mods != null && mods.isLoaded("epicfight");
    }

    public static void init(IEventBus modBus) {
        if (!active()) {
            return;
        }
        try {
            EfSetup.init(modBus);
            ArcanesOublies.LOGGER.info("Epic Fight is here: the Soldier's Longsword, the Glitch Blade and the Ring Chakrams get their movesets");
        } catch (LinkageError | RuntimeException e) {
            ArcanesOublies.LOGGER.warn("The weapons' Epic Fight movesets could not be set up with this version of Epic Fight; the weapons work without them", e);
        }
    }
}
