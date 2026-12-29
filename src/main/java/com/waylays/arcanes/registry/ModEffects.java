package com.waylays.arcanes.registry;


import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.effect.BlastLeapEffect;
import com.waylays.arcanes.effect.BleedingEffect;
import com.waylays.arcanes.effect.EntangledEffect;
import com.waylays.arcanes.effect.GildedArmorEffect;
import com.waylays.arcanes.effect.GlyphFrozenEffect;
import com.waylays.arcanes.effect.GlyphMarkEffect;
import com.waylays.arcanes.effect.LowGravityEffect;
import com.waylays.arcanes.effect.MidasCurseEffect;
import com.waylays.arcanes.effect.ParchmentAegisEffect;
import com.waylays.arcanes.effect.PetrifiedEffect;
import com.waylays.arcanes.effect.PinnedEffect;
import com.waylays.arcanes.effect.ReactiveShieldEffect;
import com.waylays.arcanes.effect.RuneEdgeEffect;
import com.waylays.arcanes.effect.RustedEffect;
import com.waylays.arcanes.effect.SilenceEffect;
import com.waylays.arcanes.effect.SunderedEffect;
import com.waylays.arcanes.effect.VolatileBrandEffect;
import com.waylays.arcanes.effect.WeightlessEffect;
import com.waylays.arcanes.spells.glyph.GlyphElement;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Arrays;
import java.util.List;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, ArcanesOublies.MODID);

    public static final DeferredHolder<MobEffect, MobEffect> MIDAS_CURSE = EFFECTS.register("midas_curse", MidasCurseEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> GILDED_ARMOR = EFFECTS.register("gilded_armor", GildedArmorEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> VOLATILE_BRAND = EFFECTS.register("volatile_brand", VolatileBrandEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> BLAST_LEAP = EFFECTS.register("blast_leap", BlastLeapEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> REACTIVE_SHIELD = EFFECTS.register("reactive_shield", ReactiveShieldEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> SILENCE = EFFECTS.register("silence", SilenceEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> PARCHMENT_AEGIS = EFFECTS.register("parchment_aegis", ParchmentAegisEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> BLEEDING = EFFECTS.register("bleeding", BleedingEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> SUNDERED = EFFECTS.register("sundered", SunderedEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> PINNED = EFFECTS.register("pinned", PinnedEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> PETRIFIED = EFFECTS.register("petrified", PetrifiedEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> RUNE_EDGE = EFFECTS.register("rune_edge", RuneEdgeEffect::new);
    /** The runes of Alchemy: the Philosopher's Stone's paralysis and price, the Portal of Judgement's void. */
    public static final DeferredHolder<MobEffect, MobEffect> PARALYSED = EFFECTS.register("paralysed", com.waylays.arcanes.effect.ParalysedEffect::new);
    /** Stunned: no step, no jump, no blow, no spell. */
    public static final DeferredHolder<MobEffect, MobEffect> STUNNED = EFFECTS.register("stunned", () -> new com.waylays.arcanes.effect.ParalysedEffect("stunned", 0x6A52B8));
    public static final DeferredHolder<MobEffect, MobEffect> STONE_PRICE = EFFECTS.register("stone_price", com.waylays.arcanes.effect.StonePriceEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> VOID_BOUND = EFFECTS.register("void_bound", com.waylays.arcanes.effect.VoidBoundEffect::new);
    /** Seen on the player's screen only (see ScreenFxClient): for the consequences of the medical system, or /effect. */
    public static final DeferredHolder<MobEffect, MobEffect> SPOTTED_VISION = EFFECTS.register("spotted_vision",
            () -> new com.waylays.arcanes.effect.ScreenFxEffect(0x2A1838));
    public static final DeferredHolder<MobEffect, MobEffect> PURPLE_VEINS = EFFECTS.register("purple_veins",
            () -> new com.waylays.arcanes.effect.ScreenFxEffect(0x9A40E0));
    public static final DeferredHolder<MobEffect, MobEffect> RED_VEINS = EFFECTS.register("red_veins",
            () -> new com.waylays.arcanes.effect.ScreenFxEffect(0xD02030));
    public static final DeferredHolder<MobEffect, MobEffect> GREEN_VEINS = EFFECTS.register("green_veins",
            () -> new com.waylays.arcanes.effect.ScreenFxEffect(0x50B040));
    public static final DeferredHolder<MobEffect, MobEffect> BLURRED_VISION = EFFECTS.register("blurred_vision",
            () -> new com.waylays.arcanes.effect.ScreenFxEffect(0xB8C4D8));
    public static final DeferredHolder<MobEffect, MobEffect> CRYSTALS = EFFECTS.register("crystals",
            () -> new com.waylays.arcanes.effect.ScreenFxEffect(0xA8E0FF));
    public static final DeferredHolder<MobEffect, MobEffect> SWEAT = EFFECTS.register("sweat",
            () -> new com.waylays.arcanes.effect.ScreenFxEffect(0x9AC8F0));
    public static final DeferredHolder<MobEffect, MobEffect> STAINS = EFFECTS.register("stains",
            () -> new com.waylays.arcanes.effect.ScreenFxEffect(0x6A3018));
    /** The dread of the Void (see client/render/umbra/Dread): less light, one's own heart, someone at the edge of sight. Given by /arcanes void peur too. */
    public static final DeferredHolder<MobEffect, MobEffect> DREAD = EFFECTS.register("dread",
            () -> new com.waylays.arcanes.effect.ScreenFxEffect(0x101014));
    /** The Void: its hold on those it takes out of the world. */
    public static final DeferredHolder<MobEffect, MobEffect> VOID_HELD = EFFECTS.register("void_held", com.waylays.arcanes.effect.VoidHeldEffect::new);
    /** Earth and Stone: granite worn, a cage's hold, a colossus's strength and its roots, and what a titan's hand costs. */
    public static final DeferredHolder<MobEffect, MobEffect> GRANITE_BASTION = EFFECTS.register("granite_bastion", com.waylays.arcanes.effect.GraniteBastionEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> STONE_HELD = EFFECTS.register("stone_held", com.waylays.arcanes.effect.StoneHeldEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> COLOSSUS = EFFECTS.register("colossus", com.waylays.arcanes.effect.ColossusEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> ANCHORED = EFFECTS.register("anchored", com.waylays.arcanes.effect.AnchoredEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> TELLURIC_FATIGUE = EFFECTS.register("telluric_fatigue",
            com.waylays.arcanes.effect.TelluricFatigueEffect::new);
    /** Alphard: Malleable Flesh's hold, and the three mutations Forced Mutation leaves. */
    public static final DeferredHolder<MobEffect, MobEffect> ENGULFED = EFFECTS.register("engulfed", com.waylays.arcanes.effect.EngulfedEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> MUTATION_BLOAT = EFFECTS.register("mutation_bloat",
            () -> new com.waylays.arcanes.effect.MutationEffect(com.waylays.arcanes.effect.MutationEffect.Kind.BLOAT));
    public static final DeferredHolder<MobEffect, MobEffect> MUTATION_SHRINK = EFFECTS.register("mutation_shrink",
            () -> new com.waylays.arcanes.effect.MutationEffect(com.waylays.arcanes.effect.MutationEffect.Kind.SHRINK));
    public static final DeferredHolder<MobEffect, MobEffect> MUTATION_TWIST = EFFECTS.register("mutation_twist",
            () -> new com.waylays.arcanes.effect.MutationEffect(com.waylays.arcanes.effect.MutationEffect.Kind.TWIST));
    /** Glyph Magic: an element's glyph inscribed on a creature, one effect per element (in {@link GlyphElement} order). */
    public static final List<DeferredHolder<MobEffect, MobEffect>> GLYPH_MARKS = Arrays.stream(GlyphElement.values())
            .map(element -> EFFECTS.register("glyph_" + element.id, () -> (MobEffect) new GlyphMarkEffect(element))).toList();
    public static final DeferredHolder<MobEffect, MobEffect> GLYPH_FROZEN = EFFECTS.register("glyph_frozen", GlyphFrozenEffect::new);
    /** Moss, Copper and Rust: rusted armour (protects less, wears away), and vines holding a creature in place. */
    public static final DeferredHolder<MobEffect, MobEffect> RUSTED = EFFECTS.register("rusted", RustedEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> ENTANGLED = EFFECTS.register("entangled", EntangledEffect::new);
    // Cosmos
    public static final DeferredHolder<MobEffect, MobEffect> WEIGHTLESS = EFFECTS.register("weightless", WeightlessEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> LOW_GRAVITY = EFFECTS.register("low_gravity", LowGravityEffect::new);
    // Stellar Fire: how hot its caster burns

    // The Gale: the air's weight bowing those under it
    public static final DeferredHolder<MobEffect, MobEffect> CRUSHING_GRAVITY = EFFECTS.register("crushing_gravity",
            com.waylays.arcanes.effect.CrushingGravityEffect::new);
    /** Arcane Steampunk: walking on the air, wheels turning up underfoot. */
    public static final DeferredHolder<MobEffect, MobEffect> COGWALK = EFFECTS.register("cogwalk", com.waylays.arcanes.effect.CogwalkEffect::new);
    /** Magnetomancy: a body magnets act on as if it wore metal; one held by chains of iron. */
    public static final DeferredHolder<MobEffect, MobEffect> MAGNETIZED = EFFECTS.register("magnetized", com.waylays.arcanes.effect.MagnetizedEffect::new);
    /** Someone else's warmth, given (Heat Debt). */
    public static final DeferredHolder<MobEffect, MobEffect> WARMED = EFFECTS.register("warmed", com.waylays.arcanes.effect.WarmedEffect::new);
    public static final DeferredHolder<MobEffect, MobEffect> IRON_BOUND = EFFECTS.register("iron_bound", com.waylays.arcanes.effect.IronBoundEffect::new);
    /** A broken bone, when no other mod brings that effect (see rp/medical/ConsequenceEffects). */
    public static final DeferredHolder<MobEffect, MobEffect> BONE_FRACTURE = EFFECTS.register("bone_fracture", com.waylays.arcanes.effect.BoneFractureEffect::new);
    /** Walking on water (/arcanes marchesurleau, for the staff). */
    public static final DeferredHolder<MobEffect, MobEffect> WATER_WALKING = EFFECTS.register("water_walking",
            com.waylays.arcanes.effect.WaterWalkingEffect::new);

    private ModEffects() {}
}
