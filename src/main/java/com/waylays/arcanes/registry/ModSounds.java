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
    /** An incursion's sound (original, from tools/incursion_assets.py): the drone, the hits, quakes, cracks, thunder, the rush, the impact, the ringing. */
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_DRONE = register("incursion.drone");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_BRAAM = register("incursion.braam");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_QUAKE = register("incursion.quake");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_CRACK = register("incursion.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_THUNDER = register("incursion.thunder");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_RUSH = register("incursion.rush");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_IMPACT = register("incursion.impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_RING = register("incursion.ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_HEARTBEAT = register("incursion.heartbeat");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_WIND = register("incursion.wind");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_METEOR_FALL = register("incursion.meteor_fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_METEOR_IMPACT = register("incursion.meteor_impact");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_GLASS = register("incursion.glass");
    public static final DeferredHolder<SoundEvent, SoundEvent> INCURSION_TYPE = register("incursion.type");

    private ModSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ArcanesOublies.id(name)));
    }
}
