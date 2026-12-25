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
    // Its Reflection: a double stepping out, the forge's mass and what comes of it, places changed
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_DOUBLE = register("void.double");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_FORGE = register("void.forge");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_HARDEN = register("void.harden");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_SHIFT = register("void.shift");
    // At its barest: someone gone hollow, a line cut, a slab come down, its hush, a hole in the sky and its needles, being nowhere, a disc, a ray
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_INCARNATE = register("void.incarnate");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_CUT = register("void.cut");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_MONOLITH = register("void.monolith");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_HUSH = register("void.hush");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_RAIN = register("void.rain");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_NEEDLE = register("void.needle");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_NOWHERE = register("void.nowhere");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_DISC = register("void.disc");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOID_RAY = register("void.ray");

    /** Arcane Steampunk's own sounds (made by tools/steam_assets.py): machines put together and folded away, the arm's four hands, wheels, rams, a heart running away. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_ASSEMBLE = register("steam.assemble");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_FOLD = register("steam.fold");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_TURN = register("steam.turn");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_LASER = register("steam.laser");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_CHARGE = register("steam.charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEAM_SMASH = register("steam.smash");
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
    /** The Galvanic Leg's (made by tools/leg_assets.py): a spring let go, a landing, a kick, a step of lightning. */
    public static final DeferredHolder<SoundEvent, SoundEvent> LEG_SPRING = register("leg.spring");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEG_LAND = register("leg.land");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEG_KICK = register("leg.kick");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEG_DASH = register("leg.dash");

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
    /** Nightmare's own sounds (made by tools/nightmare_assets.py): wet blades, a hunger, bells, sighs, a pen of light, lids that open. */
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_FANG = register("nightmare.fang");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_FUSE = register("nightmare.fuse");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_SCYTHE = register("nightmare.scythe");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_WAR = register("nightmare.war");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_PLUNGE = register("nightmare.plunge");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_NAUGHT = register("nightmare.naught");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_OPEN = register("nightmare.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_SWALLOW = register("nightmare.swallow");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_FALL = register("nightmare.fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_BURST = register("nightmare.burst");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_ABYSS = register("nightmare.abyss");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_COLLAPSE = register("nightmare.collapse");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_REQUIEM = register("nightmare.requiem");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_BELL = register("nightmare.bell");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_KNELL = register("nightmare.knell");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_DESPAIR = register("nightmare.despair");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_SKETCH = register("nightmare.sketch");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_INK = register("nightmare.ink");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_DREAM = register("nightmare.dream");
    public static final DeferredHolder<SoundEvent, SoundEvent> NIGHTMARE_EYES = register("nightmare.eyes");
    /** Teleportation's own sounds (made by tools/teleport_assets.py). */
    public static final DeferredHolder<SoundEvent, SoundEvent> TELEPORT_STEP = register("teleport.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> TELEPORT_OPEN = register("teleport.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> TELEPORT_PASS = register("teleport.pass");
    public static final DeferredHolder<SoundEvent, SoundEvent> TELEPORT_GALE = register("teleport.gale");
    public static final DeferredHolder<SoundEvent, SoundEvent> TELEPORT_HAND = register("teleport.hand");
    public static final DeferredHolder<SoundEvent, SoundEvent> TELEPORT_EXCHANGE = register("teleport.exchange");
    public static final DeferredHolder<SoundEvent, SoundEvent> TELEPORT_DROP = register("teleport.drop");
    public static final DeferredHolder<SoundEvent, SoundEvent> TELEPORT_MARK = register("teleport.mark");

    /** Earth and Stone's own sounds (made by tools/terra_assets.py): the ground breaking, slabs locking, shards, crystals, a titan's hand and its fall. */
    public static final DeferredHolder<SoundEvent, SoundEvent> TERRA_QUAKE = register("terra.quake");
    public static final DeferredHolder<SoundEvent, SoundEvent> TERRA_SLABS = register("terra.slabs");
    public static final DeferredHolder<SoundEvent, SoundEvent> TERRA_SHARDS = register("terra.shards");
    public static final DeferredHolder<SoundEvent, SoundEvent> TERRA_TITAN = register("terra.titan");
    public static final DeferredHolder<SoundEvent, SoundEvent> TERRA_IMPACT = register("terra.impact");
    /** The sixty seconds of the Appropriation of the Nexus, in one piece. */
    public static final DeferredHolder<SoundEvent, SoundEvent> NEXUS_FILM = register("nexus.film");

    private ModSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(ArcanesOublies.id(name)));
    }
}
