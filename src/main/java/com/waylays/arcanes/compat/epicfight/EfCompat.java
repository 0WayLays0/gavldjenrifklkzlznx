package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.ArcanesOublies;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;

/**
 * What the addon does with Epic Fight, when it is there: the Rings' rings drawn on the forearms Epic Fight moves
 * ({@link EfRingBracers}); the players' sizes given to Epic Fight's bodies ({@link EfSize}, through mixins of
 * compat/epicnpc). This class touches no Epic Fight class itself.
 */
public final class EfCompat {
    private EfCompat() {}

    public static boolean active() {
        ModList mods = ModList.get();
        return mods != null && mods.isLoaded("epicfight");
    }

    /** Whoever flies or fires with the Eclipse Frame does so in the game's own way: see {@link EfStance}. */
    public static void aside(net.minecraft.server.level.ServerPlayer player, boolean aside) {
        if (active()) {
            try {
                EfStance.aside(player, aside);
            } catch (LinkageError e) {
                ArcanesOublies.LOGGER.debug("This version of Epic Fight keeps its mode", e);
            }
        }
    }

    public static void init(IEventBus modBus) {
        if (!active()) {
            return;
        }
        try {
            EfSetup.init(modBus);
        } catch (LinkageError | RuntimeException e) {
            ArcanesOublies.LOGGER.warn("The addon could not hook into this version of Epic Fight; it goes on without it", e);
        }
    }
}
