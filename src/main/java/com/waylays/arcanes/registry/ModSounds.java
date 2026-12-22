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
    public static final DeferredHolder<SoundEvent, SoundEvent> OZMEK_AMBIENT = register("ozmek.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> OZMEK_HURT = register("ozmek.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> OZMEK_DEATH = register("ozmek.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> OZMEK_SHOUT = register("ozmek.shout");
    public static final DeferredHolder<SoundEvent, SoundEvent> OZMEK_WHOOSH = register("ozmek.whoosh");
    public static final DeferredHolder<SoundEvent, SoundEvent> UMBRELIN_AMBIENT = register("umbrelin.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> UMBRELIN_HURT = register("umbrelin.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> UMBRELIN_DEATH = register("umbrelin.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> UMBRELIN_DODGE = register("umbrelin.dodge");
    public static final DeferredHolder<SoundEvent, SoundEvent> UMBRELIN_ROAR = register("umbrelin.roar");

    /** Void Magic's own sounds (made by tools/umbra_assets.py): the world torn, a foe erased, the ball of darkness, the tendrils, the eclipse, its waves. */
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_RIFT = register("void.rift");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_ERASE = register("void.erase");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_ORB = register("void.orb");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_TENDRILS = register("void.tendrils");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_ECLIPSE = register("void.eclipse");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_WAVE = register("void.wave");

    /** Earth and Stone's own sounds (made by tools/terra_assets.py): the ground breaking, slabs locking, shards, crystals, a titan's hand and its fall. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TERRA_QUAKE = register("terra.quake");
    public static final DeferredHolder<SoundEvent, SoundEvent> TERRA_SLABS = register("terra.slabs");
    public static final DeferredHolder<SoundEvent, SoundEvent> TERRA_SHARDS = register("terra.shards");
    public static final DeferredHolder<SoundEvent, SoundEvent> TERRA_CRYSTAL = register("terra.crystal");
    public static final DeferredHolder<SoundEvent, SoundEvent> TERRA_TITAN = register("terra.titan");
    public static final DeferredHolder<SoundEvent, SoundEvent> TERRA_IMPACT = register("terra.impact");

    private ModSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ArcanesOublies.id(name)));
    }
}
