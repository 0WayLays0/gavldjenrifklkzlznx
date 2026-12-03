package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.ArcanesOublies;
import net.neoforged.bus.api.IEventBus;

/** Hooks the addon into Epic Fight; only loaded when Epic Fight is there (see {@link EfCompat}). */
final class EfSetup {
    private EfSetup() {}

    static void init(IEventBus modBus) {
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
            // The Rings' rings drawn on the forearms Epic Fight moves
            try {
                EfRingBracers.register(modBus);
            } catch (LinkageError | RuntimeException e) {
                ArcanesOublies.LOGGER.warn("The Rings' rings could not be put on Epic Fight's arms: {}", e.toString());
            }
        }
    }
}
