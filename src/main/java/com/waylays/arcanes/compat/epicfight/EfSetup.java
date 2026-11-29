package com.waylays.arcanes.compat.epicfight;

import com.waylays.arcanes.ArcanesOublies;
import net.neoforged.bus.api.IEventBus;
import yesman.epicfight.api.animation.AnimationManager;

/** Hooks the movesets into Epic Fight; only loaded when Epic Fight is there (see {@link EfMovesets}). */
final class EfSetup {
    private EfSetup() {}

    static void init(IEventBus modBus) {
        // Epic Fight builds every mod's animations while the mods are being constructed, before the registries
        modBus.addListener(AnimationManager.AnimationRegistryEvent.class,
                event -> event.newBuilder(ArcanesOublies.MODID, EfAnimations::build));
        EfSkills.SKILLS.register(modBus);
        EfWeapons.listen(modBus);
    }
}
