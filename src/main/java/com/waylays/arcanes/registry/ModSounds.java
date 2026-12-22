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
    // Its Reflection: a double stepping out, a crowd of them, arms closing, the forge's mass and what comes of it, a distance folded, the globe that forgets
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_DOUBLE = register("void.double");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_FACES = register("void.faces");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_GRASP = register("void.grasp");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_FORGE = register("void.forge");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_HARDEN = register("void.harden");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_SHIFT = register("void.shift");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_OBLIVION = register("void.oblivion");

    /** Arcane Steampunk's own sounds (made by tools/steam_assets.py): machines put together and folded away, the arm's four hands, wheels, rams, a heart running away. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_ASSEMBLE = register("steam.assemble");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_FOLD = register("steam.fold");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_TURN = register("steam.turn");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_LASER = register("steam.laser");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_BLADE = register("steam.blade");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_PINCER = register("steam.pincer");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_SPRING = register("steam.spring");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_CLANG = register("steam.clang");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_PYLON = register("steam.pylon");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_ARC = register("steam.arc");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_PUNCH = register("steam.punch");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_COG = register("steam.cog");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_MACHINE = register("steam.machine");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_RAM = register("steam.ram");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_OVERLOAD = register("steam.overload");

    /** Illusion Magic's own sounds (made by tools/illusion_assets.py): glass and small bells, breath, voices no one can make out. */
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_DOUBLE = register("illusion.double");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_MASK = register("illusion.mask");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_MIRAGE = register("illusion.mirage");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_VANISH = register("illusion.vanish");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_REALITY = register("illusion.reality");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_WARP = register("illusion.warp");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_VOICE = register("illusion.voice");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_SCREAM = register("illusion.scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_BLIND = register("illusion.blind");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_PROJECT = register("illusion.project");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_ECHO = register("illusion.echo");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_MASTER = register("illusion.master");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_SHATTER = register("illusion.shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> ILLUSION_MISS = register("illusion.miss");

    /** Magnetomancy's own sounds (made by tools/magnet_assets.py): a hum that draws, iron on iron, chains, plates falling into place. */
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_PULL = register("magnet.pull");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_PUSH = register("magnet.push");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_GATHER = register("magnet.gather");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_HURL = register("magnet.hurl");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_CLANG = register("magnet.clang");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_SHRAPNEL = register("magnet.shrapnel");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_RECALL = register("magnet.recall");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_PLATE = register("magnet.plate");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_CHAIN = register("magnet.chain");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_HAUL = register("magnet.haul");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_WALL = register("magnet.wall");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_LIFT = register("magnet.lift");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_HUM = register("magnet.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> MAGNET_THRUST = register("magnet.thrust");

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
