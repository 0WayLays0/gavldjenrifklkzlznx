package com.waylays.arcanes.registry;

import com.waylays.arcanes.ArcanesOublies;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The creatures' voices: the goblin's chatter, its cries when hurt and dying, its cackle (a fan of knives, a dart behind
 * its prey, a kill), its snarl before the dagger and the rasp of a knife drawn from its bandolier. Each is a vanilla
 * sound pitched to the goblin's size (sounds.json, written by tools/goblin_assets.py), with its own subtitle.
 */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ArcanesOublies.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_AMBIENT = register("goblin.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_HURT = register("goblin.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_DEATH = register("goblin.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_CACKLE = register("goblin.cackle");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_SNARL = register("goblin.snarl");
    public static final DeferredHolder<SoundEvent, SoundEvent> GOBLIN_DRAW = register("goblin.draw");

    private ModSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ArcanesOublies.id(name)));
    }
}
