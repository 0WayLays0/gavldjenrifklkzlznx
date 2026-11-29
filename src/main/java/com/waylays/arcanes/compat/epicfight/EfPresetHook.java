package com.waylays.arcanes.compat.epicfight;

import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.registry.WeaponCapabilityPresetRegistryEvent;

/** Epic Fight 21.17's way of asking for weapon types: its own event hooks. Only loaded on 21.17 and newer. */
final class EfPresetHook {
    private EfPresetHook() {}

    static void listen() {
        EpicFightEventHooks.Registry.WEAPON_CAPABILITY_PRESET.registerEvent(EfPresetHook::onPresets);
    }

    private static void onPresets(WeaponCapabilityPresetRegistryEvent event) {
        EfWeapons.addTypes(event.getTypeEntry());
    }
}
