package com.waylays.arcanes.registry;

import com.waylays.arcanes.ArcanesOublies;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Schools of magic added to Iron's school registry. Each school needs, besides this entry: a damage type json,
 * a focus item tag, power/resistance attributes, and the item/scroll_{@code <school>} and
 * item/affinity_ring_{@code <school>} models that Iron's looks up by school id. The scroll model shows Iron's own scroll
 * recoloured by the game with the school's palette (tools/scroll_assets.py).
 */
public final class ModSchools {
    public static final DeferredRegister<SchoolType> SCHOOLS = DeferredRegister.create(SchoolRegistry.SCHOOL_REGISTRY_KEY, ArcanesOublies.MODID);

    public static final ResourceLocation GOLD_RESOURCE = ArcanesOublies.id("gold");
    public static final TagKey<Item> GOLD_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("gold_focus"));
    public static final ResourceKey<DamageType> GOLD_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("gold_magic"));
    public static final int GOLD_COLOR = 0xFFC93C;

    public static final DeferredHolder<SchoolType, SchoolType> GOLD = SCHOOLS.register(GOLD_RESOURCE.getPath(), () -> new SchoolType(
            GOLD_RESOURCE,
            GOLD_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".gold").withStyle(Style.EMPTY.withColor(GOLD_COLOR)),
            ModAttributes.GOLD_SPELL_POWER,
            ModAttributes.GOLD_MAGIC_RESIST,
            SoundEvents.ARMOR_EQUIP_GOLD,
            GOLD_MAGIC
    ));

    public static final ResourceLocation EXPLOSION_RESOURCE = ArcanesOublies.id("explosion");
    public static final TagKey<Item> EXPLOSION_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("explosion_focus"));
    public static final ResourceKey<DamageType> EXPLOSION_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("explosion_magic"));
    public static final int EXPLOSION_COLOR = 0xFF6A2A;

    public static final DeferredHolder<SchoolType, SchoolType> EXPLOSION = SCHOOLS.register(EXPLOSION_RESOURCE.getPath(), () -> new SchoolType(
            EXPLOSION_RESOURCE,
            EXPLOSION_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".explosion").withStyle(Style.EMPTY.withColor(EXPLOSION_COLOR)),
            ModAttributes.EXPLOSION_SPELL_POWER,
            ModAttributes.EXPLOSION_MAGIC_RESIST,
            sound(SoundEvents.FIRECHARGE_USE),
            EXPLOSION_MAGIC
    ));

    public static final ResourceLocation BOOK_RESOURCE = ArcanesOublies.id("book");
    public static final TagKey<Item> BOOK_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("book_focus"));
    public static final ResourceKey<DamageType> BOOK_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("book_magic"));
    public static final int BOOK_COLOR = 0x9A5CFF;

    public static final DeferredHolder<SchoolType, SchoolType> BOOK = SCHOOLS.register(BOOK_RESOURCE.getPath(), () -> new SchoolType(
            BOOK_RESOURCE,
            BOOK_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".book").withStyle(Style.EMPTY.withColor(BOOK_COLOR)),
            ModAttributes.BOOK_SPELL_POWER,
            ModAttributes.BOOK_MAGIC_RESIST,
            sound(SoundEvents.BOOK_PAGE_TURN),
            BOOK_MAGIC
    ));

    /** Errethys: creatures of sky-blue mana summoned to fight or carry their caster. */
    public static final ResourceLocation ERRETHYS_RESOURCE = ArcanesOublies.id("errethys");
    public static final TagKey<Item> ERRETHYS_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("errethys_focus"));
    public static final ResourceKey<DamageType> ERRETHYS_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("errethys_magic"));
    public static final int ERRETHYS_COLOR = 0x87CEEB;

    public static final DeferredHolder<SchoolType, SchoolType> ERRETHYS = SCHOOLS.register(ERRETHYS_RESOURCE.getPath(), () -> new SchoolType(
            ERRETHYS_RESOURCE,
            ERRETHYS_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".errethys").withStyle(Style.EMPTY.withColor(ERRETHYS_COLOR)),
            ModAttributes.ERRETHYS_SPELL_POWER,
            ModAttributes.ERRETHYS_MAGIC_RESIST,
            sound(SoundEvents.AMETHYST_BLOCK_CHIME),
            ERRETHYS_MAGIC
    ));

    /**
     * Physical Prowess: fighting moves, not magic (punches, slashes, a dash, a leap, weapon techniques). It lives in
     * Iron's school system so the moves sit in spellbooks and on weapons like spells, but its damage is plain physical
     * damage that armor reduces, and the Seal of Silence does not stop it.
     */
    public static final ResourceLocation PHYSICAL_RESOURCE = ArcanesOublies.id("physical");
    public static final TagKey<Item> PHYSICAL_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("physical_focus"));
    public static final ResourceKey<DamageType> PHYSICAL_STRIKE = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("physical_strike"));
    public static final int PHYSICAL_COLOR = 0xC9875A;

    public static final DeferredHolder<SchoolType, SchoolType> PHYSICAL = SCHOOLS.register(PHYSICAL_RESOURCE.getPath(), () -> new SchoolType(
            PHYSICAL_RESOURCE,
            PHYSICAL_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".physical").withStyle(Style.EMPTY.withColor(PHYSICAL_COLOR)),
            ModAttributes.PHYSICAL_SPELL_POWER,
            ModAttributes.PHYSICAL_MAGIC_RESIST,
            sound(SoundEvents.PLAYER_ATTACK_STRONG),
            PHYSICAL_STRIKE
    ));



    /**
     * Rune Magic: runes carved into the ground, into stone and into weapons. Set down ahead of the fight, they keep
     * working for a while: half of them shield and heal, half of them strike.
     */
    public static final ResourceLocation RUNE_RESOURCE = ArcanesOublies.id("rune");
    public static final TagKey<Item> RUNE_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("rune_focus"));
    public static final ResourceKey<DamageType> RUNE_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("rune_magic"));
    public static final int RUNE_COLOR = 0xB57BFF;

    public static final DeferredHolder<SchoolType, SchoolType> RUNE = SCHOOLS.register(RUNE_RESOURCE.getPath(), () -> new SchoolType(
            RUNE_RESOURCE,
            RUNE_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".rune").withStyle(Style.EMPTY.withColor(RUNE_COLOR)),
            ModAttributes.RUNE_SPELL_POWER,
            ModAttributes.RUNE_MAGIC_RESIST,
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE),
            RUNE_MAGIC
    ));

    /**
     * Glyph Magic: elemental glyphs written in light, in the air or on the ground (fire, frost, storm, tide, gale and
     * stone). Each glyph inscribes its element on what it strikes; another element striking the mark sets off their
     * reaction.
     */
    public static final ResourceLocation GLYPH_RESOURCE = ArcanesOublies.id("glyph");
    public static final TagKey<Item> GLYPH_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("glyph_focus"));
    public static final ResourceKey<DamageType> GLYPH_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("glyph_magic"));
    public static final int GLYPH_COLOR = 0xFFD27A;

    public static final DeferredHolder<SchoolType, SchoolType> GLYPH = SCHOOLS.register(GLYPH_RESOURCE.getPath(), () -> new SchoolType(
            GLYPH_RESOURCE,
            GLYPH_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".glyph").withStyle(Style.EMPTY.withColor(GLYPH_COLOR)),
            ModAttributes.GLYPH_SPELL_POWER,
            ModAttributes.GLYPH_MAGIC_RESIST,
            sound(SoundEvents.AMETHYST_BLOCK_CHIME),
            GLYPH_MAGIC
    ));

    /**
     * Token Magic: soul tokens, cyan-blue coins holding a soul's spark. Thrown, scattered, whirled or gathered into a
     * giant hand; one thrown token is a door the caster can step through.
     */
    public static final ResourceLocation TOKEN_RESOURCE = ArcanesOublies.id("token");
    public static final TagKey<Item> TOKEN_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("token_focus"));
    public static final ResourceKey<DamageType> TOKEN_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("token_magic"));
    public static final int TOKEN_COLOR = 0x33D6FF;

    public static final DeferredHolder<SchoolType, SchoolType> TOKEN = SCHOOLS.register(TOKEN_RESOURCE.getPath(), () -> new SchoolType(
            TOKEN_RESOURCE,
            TOKEN_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".token").withStyle(Style.EMPTY.withColor(TOKEN_COLOR)),
            ModAttributes.TOKEN_SPELL_POWER,
            ModAttributes.TOKEN_MAGIC_RESIST,
            sound(SoundEvents.CHAIN_PLACE),
            TOKEN_MAGIC
    ));

    /**
     * Moss, Copper and Rust: the ancient magic of drowned temples. Copper spikes, pillars and walls burst out of the
     * ground, green with verdigris and hung with vines; rust eats armour and moss chokes. Offensive throughout.
     */
    public static final ResourceLocation VERDIGRIS_RESOURCE = ArcanesOublies.id("verdigris");
    public static final TagKey<Item> VERDIGRIS_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("verdigris_focus"));
    public static final ResourceKey<DamageType> VERDIGRIS_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("verdigris_magic"));
    public static final int VERDIGRIS_COLOR = 0x4FBF96;

    public static final DeferredHolder<SchoolType, SchoolType> VERDIGRIS = SCHOOLS.register(VERDIGRIS_RESOURCE.getPath(), () -> new SchoolType(
            VERDIGRIS_RESOURCE,
            VERDIGRIS_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".verdigris").withStyle(Style.EMPTY.withColor(VERDIGRIS_COLOR)),
            ModAttributes.VERDIGRIS_SPELL_POWER,
            ModAttributes.VERDIGRIS_MAGIC_RESIST,
            sound(SoundEvents.COPPER_PLACE),
            VERDIGRIS_MAGIC
    ));

    /**
     * Wall Magic: walls, bricks and fortresses, built of three blocks only (stone, mossy and cracked stone bricks).
     * Walls burst out of the ground to stop shots, cage, crush and charge; bricks are hurled, lobbed and rained.
     */
    public static final ResourceLocation WALL_RESOURCE = ArcanesOublies.id("wall");
    public static final TagKey<Item> WALL_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("wall_focus"));
    public static final ResourceKey<DamageType> WALL_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("wall_magic"));
    public static final int WALL_COLOR = 0x9A9A92;

    public static final DeferredHolder<SchoolType, SchoolType> WALL = SCHOOLS.register(WALL_RESOURCE.getPath(), () -> new SchoolType(
            WALL_RESOURCE,
            WALL_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".wall").withStyle(Style.EMPTY.withColor(WALL_COLOR)),
            ModAttributes.WALL_SPELL_POWER,
            ModAttributes.WALL_MAGIC_RESIST,
            sound(SoundEvents.STONE_PLACE),
            WALL_MAGIC
    ));

    /**
     * Gem Magic: five cut gems, each with its own nature. The ruby burns (focused light), the lapis seals (the night
     * sky and its golden stars), the diamond refracts and endures, the amethyst resonates, the emerald heals; the
     * crown of the five unites them.
     */
    public static final ResourceLocation GEM_RESOURCE = ArcanesOublies.id("gem");
    public static final TagKey<Item> GEM_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("gem_focus"));
    public static final ResourceKey<DamageType> GEM_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("gem_magic"));
    public static final int GEM_COLOR = 0xE0457B;

    public static final DeferredHolder<SchoolType, SchoolType> GEM = SCHOOLS.register(GEM_RESOURCE.getPath(), () -> new SchoolType(
            GEM_RESOURCE,
            GEM_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".gem").withStyle(Style.EMPTY.withColor(GEM_COLOR)),
            ModAttributes.GEM_SPELL_POWER,
            ModAttributes.GEM_MAGIC_RESIST,
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE),
            GEM_MAGIC
    ));

    /**
     * Cosmos: the magic of space and time. Time is the orange of the Time Variance Authority's doors and clocks (a
     * universe in a pocket, doors back to where you were, loops, variants, stopped time); space is deep blue and
     * violet sown with stars (planets, comets, moons and constellations).
     */
    public static final ResourceLocation COSMOS_RESOURCE = ArcanesOublies.id("cosmos");
    public static final TagKey<Item> COSMOS_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("cosmos_focus"));
    public static final ResourceKey<DamageType> COSMOS_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("cosmos_magic"));
    public static final int COSMOS_COLOR = 0x6C7CFF;

    public static final DeferredHolder<SchoolType, SchoolType> COSMOS = SCHOOLS.register(COSMOS_RESOURCE.getPath(), () -> new SchoolType(
            COSMOS_RESOURCE,
            COSMOS_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".cosmos").withStyle(Style.EMPTY.withColor(COSMOS_COLOR)),
            ModAttributes.COSMOS_SPELL_POWER,
            ModAttributes.COSMOS_MAGIC_RESIST,
            sound(SoundEvents.BEACON_POWER_SELECT),
            COSMOS_MAGIC
    ));

    /**
     * Bone Magic: bones called up out of the ground and grown out of the caster, ivory white, the marrow glowing
     * crimson: lances, spikes, a whip of vertebrae, ribs closing like a cage, a skeletal hand, a wyrm of vertebrae and a
     * giant skeleton.
     */
    public static final ResourceLocation BONE_RESOURCE = ArcanesOublies.id("bone");
    public static final TagKey<Item> BONE_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("bone_focus"));
    public static final ResourceKey<DamageType> BONE_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("bone_magic"));
    public static final int BONE_COLOR = 0xE8DCC0;

    public static final DeferredHolder<SchoolType, SchoolType> BONE = SCHOOLS.register(BONE_RESOURCE.getPath(), () -> new SchoolType(
            BONE_RESOURCE,
            BONE_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".bone").withStyle(Style.EMPTY.withColor(BONE_COLOR)),
            ModAttributes.BONE_SPELL_POWER,
            ModAttributes.BONE_MAGIC_RESIST,
            sound(SoundEvents.BONE_BLOCK_PLACE),
            BONE_MAGIC
    ));

    /**
     * Wood Magic: living wood called up out of the ground: a rolling log, roots that seize, brambles and seed pods, a
     * vine that yanks, a saw of tree rings, a cyclone of splinters, amber that sets round its prey, a guardian of
     * braided wood and the World Tree; its life glows spring green.
     */
    public static final ResourceLocation WOOD_RESOURCE = ArcanesOublies.id("wood");
    public static final TagKey<Item> WOOD_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("wood_focus"));
    public static final ResourceKey<DamageType> WOOD_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("wood_magic"));
    public static final int WOOD_COLOR = 0xB07A3E;

    public static final DeferredHolder<SchoolType, SchoolType> WOOD = SCHOOLS.register(WOOD_RESOURCE.getPath(), () -> new SchoolType(
            WOOD_RESOURCE,
            WOOD_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".wood").withStyle(Style.EMPTY.withColor(WOOD_COLOR)),
            ModAttributes.WOOD_SPELL_POWER,
            ModAttributes.WOOD_MAGIC_RESIST,
            sound(SoundEvents.WOOD_PLACE),
            WOOD_MAGIC
    ));

    /**
     * Water Magic: the sea answering a call: lances of spiralling water, a jet that cuts, geysers, bubbles that carry
     * their prey off, a cleansing rain, a maelstrom, glowing jellyfish, a typhoon, a tidal wave, and the Abyssal Dome
     * that drowns the land.
     */
    public static final ResourceLocation WATER_RESOURCE = ArcanesOublies.id("water");
    public static final TagKey<Item> WATER_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("water_focus"));
    public static final ResourceKey<DamageType> WATER_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("water_magic"));
    public static final int WATER_COLOR = 0x2E9FE0;

    public static final DeferredHolder<SchoolType, SchoolType> WATER = SCHOOLS.register(WATER_RESOURCE.getPath(), () -> new SchoolType(
            WATER_RESOURCE,
            WATER_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".water").withStyle(Style.EMPTY.withColor(WATER_COLOR)),
            ModAttributes.WATER_SPELL_POWER,
            ModAttributes.WATER_MAGIC_RESIST,
            sound(SoundEvents.BUCKET_EMPTY),
            WATER_MAGIC
    ));

    /**
     * Stellar Fire: flames that burn in the colours of the stars and of copper, each spell in each of seven colours that
     * all strike alike: red, orange, yellow, white, blue, violet and green (see {@link com.waylays.arcanes.spells.fire.HeatColors}).
     */
    public static final ResourceLocation STARFIRE_RESOURCE = ArcanesOublies.id("starfire");
    public static final TagKey<Item> STARFIRE_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("starfire_focus"));
    public static final ResourceKey<DamageType> STARFIRE_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("starfire_magic"));
    public static final int STARFIRE_COLOR = 0xFF8A1E;

    public static final DeferredHolder<SchoolType, SchoolType> STARFIRE = SCHOOLS.register(STARFIRE_RESOURCE.getPath(), () -> new SchoolType(
            STARFIRE_RESOURCE,
            STARFIRE_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".starfire").withStyle(Style.EMPTY.withColor(STARFIRE_COLOR)),
            ModAttributes.STARFIRE_SPELL_POWER,
            ModAttributes.STARFIRE_MAGIC_RESIST,
            sound(SoundEvents.FIRECHARGE_USE),
            STARFIRE_MAGIC
    ));

    /** Wind Magic: blades and blasts of wind, whirlwinds, walls of wind, the lift of the air, and the hurricane. */
    public static final ResourceLocation WIND_RESOURCE = ArcanesOublies.id("wind");
    public static final TagKey<Item> WIND_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("wind_focus"));
    public static final ResourceKey<DamageType> WIND_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("wind_magic"));
    public static final int WIND_COLOR = 0x8FE3C8;

    public static final DeferredHolder<SchoolType, SchoolType> WIND = SCHOOLS.register(WIND_RESOURCE.getPath(), () -> new SchoolType(
            WIND_RESOURCE,
            WIND_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".wind").withStyle(Style.EMPTY.withColor(WIND_COLOR)),
            ModAttributes.WIND_SPELL_POWER,
            ModAttributes.WIND_MAGIC_RESIST,
            sound(SoundEvents.BREEZE_SHOOT),
            WIND_MAGIC
    ));



    /** Lotus Magic: the lotus rising pure out of the mud; keen petals, the sacred pond, roots and seeds, the light of its heart. */
    public static final ResourceLocation LOTUS_RESOURCE = ArcanesOublies.id("lotus");
    public static final TagKey<Item> LOTUS_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("lotus_focus"));
    public static final ResourceKey<DamageType> LOTUS_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("lotus_magic"));
    public static final int LOTUS_COLOR = 0xF58AC0;

    public static final DeferredHolder<SchoolType, SchoolType> LOTUS = SCHOOLS.register(LOTUS_RESOURCE.getPath(), () -> new SchoolType(
            LOTUS_RESOURCE,
            LOTUS_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".lotus").withStyle(Style.EMPTY.withColor(LOTUS_COLOR)),
            ModAttributes.LOTUS_SPELL_POWER,
            ModAttributes.LOTUS_MAGIC_RESIST,
            sound(SoundEvents.AZALEA_LEAVES_BREAK),
            LOTUS_MAGIC
    ));

    /** Aurora Magic: the northern lights; curtains and ribbons of green, turquoise and violet light, stars and ice. */
    public static final ResourceLocation AURORA_RESOURCE = ArcanesOublies.id("aurora");
    public static final TagKey<Item> AURORA_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("aurora_focus"));
    public static final ResourceKey<DamageType> AURORA_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("aurora_magic"));
    public static final int AURORA_COLOR = 0x5CF5B8;

    public static final DeferredHolder<SchoolType, SchoolType> AURORA = SCHOOLS.register(AURORA_RESOURCE.getPath(), () -> new SchoolType(
            AURORA_RESOURCE,
            AURORA_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".aurora").withStyle(Style.EMPTY.withColor(AURORA_COLOR)),
            ModAttributes.AURORA_SPELL_POWER,
            ModAttributes.AURORA_MAGIC_RESIST,
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE),
            AURORA_MAGIC
    ));

    /** Mending Magic: healing laid on one ally at a time, each spell its own way of keeping them alive. */
    public static final ResourceLocation MEND_RESOURCE = ArcanesOublies.id("mend");
    public static final TagKey<Item> MEND_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("mend_focus"));
    public static final ResourceKey<DamageType> MEND_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("mend_magic"));
    public static final int MEND_COLOR = 0x7CFFB0;

    public static final DeferredHolder<SchoolType, SchoolType> MEND = SCHOOLS.register(MEND_RESOURCE.getPath(), () -> new SchoolType(
            MEND_RESOURCE,
            MEND_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".mend").withStyle(Style.EMPTY.withColor(MEND_COLOR)),
            ModAttributes.MEND_SPELL_POWER,
            ModAttributes.MEND_MAGIC_RESIST,
            sound(SoundEvents.AMETHYST_BLOCK_CHIME),
            MEND_MAGIC
    ));

    /** Trap Magic: traps hidden on the ground that never stun, only weaken: poison, bleeding, rust, curses. */
    public static final ResourceLocation TRAP_RESOURCE = ArcanesOublies.id("trap");
    public static final TagKey<Item> TRAP_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("trap_focus"));
    public static final ResourceKey<DamageType> TRAP_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("trap_magic"));
    public static final int TRAP_COLOR = 0x9CE05A;

    public static final DeferredHolder<SchoolType, SchoolType> TRAP = SCHOOLS.register(TRAP_RESOURCE.getPath(), () -> new SchoolType(
            TRAP_RESOURCE,
            TRAP_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".trap").withStyle(Style.EMPTY.withColor(TRAP_COLOR)),
            ModAttributes.TRAP_SPELL_POWER,
            ModAttributes.TRAP_MAGIC_RESIST,
            sound(SoundEvents.TRIPWIRE_CLICK_ON),
            TRAP_MAGIC
    ));







    /**
     * The Gale: blades, spheres and waves of air so dense they bend the light (shimmering, faintly violet), its weight
     * crushing, and Cor Leonis (the star's old name), a storm of blades round the caster.
     */
    public static final ResourceLocation GALE_RESOURCE = ArcanesOublies.id("gale");
    public static final TagKey<Item> GALE_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("gale_focus"));
    public static final ResourceKey<DamageType> GALE_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("gale_magic"));
    public static final int GALE_COLOR = 0xC9A8FF;

    public static final DeferredHolder<SchoolType, SchoolType> GALE = SCHOOLS.register(GALE_RESOURCE.getPath(), () -> new SchoolType(
            GALE_RESOURCE,
            GALE_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".gale").withStyle(Style.EMPTY.withColor(GALE_COLOR)),
            ModAttributes.GALE_SPELL_POWER,
            ModAttributes.GALE_MAGIC_RESIST,
            sound(SoundEvents.BREEZE_WHIRL),
            GALE_MAGIC
    ));

    /**
     * The Rings: eight rings of dark bronze worn on the forearms, a crimson-gold light running in them, thrown, linked
     * into a chain, spun into a shield, stacked on the fist, spun under the feet, grown huge into a maelstrom. A fighting
     * art's magic; nothing summoned.
     */
    public static final ResourceLocation RINGS_RESOURCE = ArcanesOublies.id("rings");
    public static final TagKey<Item> RINGS_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("rings_focus"));
    public static final ResourceKey<DamageType> RINGS_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("rings_magic"));
    public static final int RINGS_COLOR = 0xF0A040;

    public static final DeferredHolder<SchoolType, SchoolType> RINGS = SCHOOLS.register(RINGS_RESOURCE.getPath(), () -> new SchoolType(
            RINGS_RESOURCE,
            RINGS_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".rings").withStyle(Style.EMPTY.withColor(RINGS_COLOR)),
            ModAttributes.RINGS_SPELL_POWER,
            ModAttributes.RINGS_MAGIC_RESIST,
            sound(SoundEvents.CHAIN_HIT),
            RINGS_MAGIC
    ));

    /**
     * Others ("Autres"): the spells of the small schools gathered in one, so none of them has a codex of its own for a
     * handful of spells. Plant (Thorn Bloom, Pollen Cloud, Seed Volley, Photosynthesis), the Dispersement smoke (Wisp
     * Shot, Smoke Step, Smoke Nova, Smoke Cyclone, Dispersal Form) and Light Corridor. Nothing summoned.
     */
    public static final ResourceLocation OTHER_RESOURCE = ArcanesOublies.id("other");
    public static final TagKey<Item> OTHER_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("other_focus"));
    public static final ResourceKey<DamageType> OTHER_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("other_magic"));
    public static final int OTHER_COLOR = 0xE27CFF;

    public static final DeferredHolder<SchoolType, SchoolType> OTHER = SCHOOLS.register(OTHER_RESOURCE.getPath(), () -> new SchoolType(
            OTHER_RESOURCE,
            OTHER_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".other").withStyle(Style.EMPTY.withColor(OTHER_COLOR)),
            ModAttributes.OTHER_SPELL_POWER,
            ModAttributes.OTHER_MAGIC_RESIST,
            sound(SoundEvents.AMETHYST_BLOCK_CHIME),
            OTHER_MAGIC
    ));

    /**
     * The Spirit Fists: ghostly hands, clear as water, thrust out of swirling violet portals; a jab from
     * beside the caster, a barrage from all round a foe, an uppercut from the ground, a palm slammed down from above, a
     * hand that rises and grips, two fists that stand guard, and a colossal fist out of the sky. Nothing summoned.
     */
    public static final ResourceLocation SPIRIT_FISTS_RESOURCE = ArcanesOublies.id("spirit_fists");
    public static final TagKey<Item> SPIRIT_FISTS_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("spirit_fists_focus"));
    public static final ResourceKey<DamageType> SPIRIT_FISTS_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("spirit_fists_magic"));
    public static final int SPIRIT_FISTS_COLOR = 0x46E8A8;

    public static final DeferredHolder<SchoolType, SchoolType> SPIRIT_FISTS = SCHOOLS.register(SPIRIT_FISTS_RESOURCE.getPath(), () -> new SchoolType(
            SPIRIT_FISTS_RESOURCE,
            SPIRIT_FISTS_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".spirit_fists").withStyle(Style.EMPTY.withColor(SPIRIT_FISTS_COLOR)),
            ModAttributes.SPIRIT_FISTS_SPELL_POWER,
            ModAttributes.SPIRIT_FISTS_MAGIC_RESIST,
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE),
            SPIRIT_FISTS_MAGIC
    ));

    /**
     * Polluted Magic: red mana gone foul. Thick smoke of black and crimson, crawling with red lightning; nothing but
     * areas, and they spare no one but the caster (allies, team-mates and the caster's own summons are struck too):
     * a magic for one alone, never for a fight side by side. Four spells: a lasting miasma, a contagion that spreads from
     * one to the next, a storm round the caster, and a collapse that gathers and bursts. Nothing summoned.
     */
    public static final ResourceLocation POLLUTED_RESOURCE = ArcanesOublies.id("polluted");
    public static final TagKey<Item> POLLUTED_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("polluted_focus"));
    public static final ResourceKey<DamageType> POLLUTED_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("polluted_magic"));
    public static final int POLLUTED_COLOR = 0xE0283A;

    public static final DeferredHolder<SchoolType, SchoolType> POLLUTED = SCHOOLS.register(POLLUTED_RESOURCE.getPath(), () -> new SchoolType(
            POLLUTED_RESOURCE,
            POLLUTED_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".polluted").withStyle(Style.EMPTY.withColor(POLLUTED_COLOR)),
            ModAttributes.POLLUTED_SPELL_POWER,
            ModAttributes.POLLUTED_MAGIC_RESIST,
            sound(SoundEvents.BLAZE_SHOOT),
            POLLUTED_MAGIC
    ));

    /**
     * The Plague Claws: claws of blood-red energy with a glowing toxic green edge, curved, sharp and twisted, leaving
     * trails behind them and turning in circles; brutal, wild, uncanny. Five spells, their wounds toxic. Nothing summoned.
     */
    public static final ResourceLocation CLAWS_RESOURCE = ArcanesOublies.id("claws");
    public static final TagKey<Item> CLAWS_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("claws_focus"));
    public static final ResourceKey<DamageType> CLAWS_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("claws_magic"));
    public static final int CLAWS_COLOR = 0xC8102E;

    public static final DeferredHolder<SchoolType, SchoolType> CLAWS = SCHOOLS.register(CLAWS_RESOURCE.getPath(), () -> new SchoolType(
            CLAWS_RESOURCE,
            CLAWS_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".claws").withStyle(Style.EMPTY.withColor(CLAWS_COLOR)),
            ModAttributes.CLAWS_SPELL_POWER,
            ModAttributes.CLAWS_MAGIC_RESIST,
            sound(SoundEvents.PLAYER_ATTACK_SWEEP),
            CLAWS_MAGIC
    ));

    /**
     * Disaster Obsidian: volcanic obsidian, deep black and dark violet, a magenta glow at its roots, in sharp spikes,
     * curved blades and crystal formations that are made, moved and reshaped; brutal, mineral, destructive, majestic.
     * Four spells. Nothing summoned.
     */
    public static final ResourceLocation OBSIDIAN_RESOURCE = ArcanesOublies.id("obsidian");
    public static final TagKey<Item> OBSIDIAN_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("obsidian_focus"));
    public static final ResourceKey<DamageType> OBSIDIAN_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("obsidian_magic"));
    public static final int OBSIDIAN_COLOR = 0xB02CD8;

    public static final DeferredHolder<SchoolType, SchoolType> OBSIDIAN = SCHOOLS.register(OBSIDIAN_RESOURCE.getPath(), () -> new SchoolType(
            OBSIDIAN_RESOURCE,
            OBSIDIAN_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".obsidian").withStyle(Style.EMPTY.withColor(OBSIDIAN_COLOR)),
            ModAttributes.OBSIDIAN_SPELL_POWER,
            ModAttributes.OBSIDIAN_MAGIC_RESIST,
            sound(SoundEvents.BASALT_BREAK),
            OBSIDIAN_MAGIC
    ));

    /**
     * Arithmancy: magic drawn as mathematics, gold on black: circles, polygons and equations traced in the air, their
     * structure changed by an operator (multiplied, divided, rooted). Three spells. Nothing summoned.
     */
    public static final ResourceLocation ARITHMANCY_RESOURCE = ArcanesOublies.id("arithmancy");
    public static final TagKey<Item> ARITHMANCY_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("arithmancy_focus"));
    public static final ResourceKey<DamageType> ARITHMANCY_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("arithmancy_magic"));
    public static final int ARITHMANCY_COLOR = 0xF2C75C;

    public static final DeferredHolder<SchoolType, SchoolType> ARITHMANCY = SCHOOLS.register(ARITHMANCY_RESOURCE.getPath(), () -> new SchoolType(
            ARITHMANCY_RESOURCE,
            ARITHMANCY_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".arithmancy").withStyle(Style.EMPTY.withColor(ARITHMANCY_COLOR)),
            ModAttributes.ARITHMANCY_SPELL_POWER,
            ModAttributes.ARITHMANCY_MAGIC_RESIST,
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE),
            ARITHMANCY_MAGIC
    ));

    /**
     * Chronomancy: the magic of time, gold, white, bronze and pale blue: floating clocks, hands, gears, hourglasses and
     * circles of time. Four spells. Nothing summoned.
     */
    public static final ResourceLocation CHRONOMANCY_RESOURCE = ArcanesOublies.id("chronomancy");
    public static final TagKey<Item> CHRONOMANCY_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("chronomancy_focus"));
    public static final ResourceKey<DamageType> CHRONOMANCY_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("chronomancy_magic"));
    public static final int CHRONOMANCY_COLOR = 0x9FD8F0;

    public static final DeferredHolder<SchoolType, SchoolType> CHRONOMANCY = SCHOOLS.register(CHRONOMANCY_RESOURCE.getPath(), () -> new SchoolType(
            CHRONOMANCY_RESOURCE,
            CHRONOMANCY_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".chronomancy").withStyle(Style.EMPTY.withColor(CHRONOMANCY_COLOR)),
            ModAttributes.CHRONOMANCY_SPELL_POWER,
            ModAttributes.CHRONOMANCY_MAGIC_RESIST,
            sound(SoundEvents.AMETHYST_BLOCK_CHIME),
            CHRONOMANCY_MAGIC
    ));

    /**
     * Scriptomancy: the magic of writing, letters and words given a body; luminous white, gold, violet and electric blue:
     * floating letters, parchments, glyphs and luminous inscriptions. Four spells. Nothing summoned.
     */
    public static final ResourceLocation SCRIPTOMANCY_RESOURCE = ArcanesOublies.id("scriptomancy");
    public static final TagKey<Item> SCRIPTOMANCY_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("scriptomancy_focus"));
    public static final ResourceKey<DamageType> SCRIPTOMANCY_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("scriptomancy_magic"));
    public static final int SCRIPTOMANCY_COLOR = 0xB89CFF;

    public static final DeferredHolder<SchoolType, SchoolType> SCRIPTOMANCY = SCHOOLS.register(SCRIPTOMANCY_RESOURCE.getPath(), () -> new SchoolType(
            SCRIPTOMANCY_RESOURCE,
            SCRIPTOMANCY_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".scriptomancy").withStyle(Style.EMPTY.withColor(SCRIPTOMANCY_COLOR)),
            ModAttributes.SCRIPTOMANCY_SPELL_POWER,
            ModAttributes.SCRIPTOMANCY_MAGIC_RESIST,
            sound(SoundEvents.BOOK_PAGE_TURN),
            SCRIPTOMANCY_MAGIC
    ));

    /**
     * Alphard, Hydra's arsenal of transfiguration: flesh that grows, bone that bursts out, the world twisting where it is
     * touched; dark flesh, pale bone, red veins. Ten spells; two of them summon (a parasite limb, an aberrant beast).
     */
    public static final ResourceLocation ALPHARD_RESOURCE = ArcanesOublies.id("alphard");
    public static final TagKey<Item> ALPHARD_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("alphard_focus"));
    public static final ResourceKey<DamageType> ALPHARD_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("alphard_magic"));
    public static final int ALPHARD_COLOR = 0xC0485A;

    public static final DeferredHolder<SchoolType, SchoolType> ALPHARD = SCHOOLS.register(ALPHARD_RESOURCE.getPath(), () -> new SchoolType(
            ALPHARD_RESOURCE,
            ALPHARD_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".alphard").withStyle(Style.EMPTY.withColor(ALPHARD_COLOR)),
            ModAttributes.ALPHARD_SPELL_POWER,
            ModAttributes.ALPHARD_MAGIC_RESIST,
            sound(SoundEvents.SCULK_BLOCK_SPREAD),
            ALPHARD_MAGIC
    ));

    /**
     * The Void, the school of the Eclipse: a darkness with nothing in it; the world torn open, foes smashed into their shadows
     * or shut in a ball of it, a torrent of black tendrils, the sun put out; and their own reflection, black, given a body.
     * Twelve spells. ("void" is a word of Java's: the school is "umbra" in the code.)
     */
    public static final ResourceLocation UMBRA_RESOURCE = ArcanesOublies.id("umbra");
    public static final TagKey<Item> UMBRA_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("umbra_focus"));
    public static final ResourceKey<DamageType> UMBRA_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("umbra_magic"));
    public static final int UMBRA_COLOR = 0xAAB4C4;

    public static final DeferredHolder<SchoolType, SchoolType> UMBRA = SCHOOLS.register(UMBRA_RESOURCE.getPath(), () -> new SchoolType(
            UMBRA_RESOURCE,
            UMBRA_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".umbra").withStyle(Style.EMPTY.withColor(UMBRA_COLOR)),
            ModAttributes.UMBRA_SPELL_POWER,
            ModAttributes.UMBRA_MAGIC_RESIST,
            sound(SoundEvents.ILLUSIONER_PREPARE_BLINDNESS),
            UMBRA_MAGIC
    ));

    /**
     * Magnetomancy: all that is iron, gold or steel answers; crimson lines of force, dark plates and girders, sparks.
     * Eight spells ("magnet" in the code).
     */
    public static final ResourceLocation MAGNET_RESOURCE = ArcanesOublies.id("magnet");
    public static final TagKey<Item> MAGNET_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("magnet_focus"));
    public static final ResourceKey<DamageType> MAGNET_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("magnet_magic"));
    public static final int MAGNET_COLOR = 0xE0425A;

    public static final DeferredHolder<SchoolType, SchoolType> MAGNET = SCHOOLS.register(MAGNET_RESOURCE.getPath(), () -> new SchoolType(
            MAGNET_RESOURCE,
            MAGNET_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".magnet").withStyle(Style.EMPTY.withColor(MAGNET_COLOR)),
            ModAttributes.MAGNET_SPELL_POWER,
            ModAttributes.MAGNET_MAGIC_RESIST,
            sound(SoundEvents.CHAIN_PLACE),
            MAGNET_MAGIC
    ));

    /**
     * Nightmare: blood that hardens, a hunger that is nothing, bells for the dead, a heart that fails, dreams drawn and dreamt, and eyes.
     * Nine spells ("nightmare" in the code).
     */
    public static final ResourceLocation NIGHTMARE_RESOURCE = ArcanesOublies.id("nightmare");
    public static final TagKey<Item> NIGHTMARE_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("nightmare_focus"));
    public static final ResourceKey<DamageType> NIGHTMARE_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("nightmare_magic"));
    public static final int NIGHTMARE_COLOR = 0x9C86E8;

    public static final DeferredHolder<SchoolType, SchoolType> NIGHTMARE = SCHOOLS.register(NIGHTMARE_RESOURCE.getPath(), () -> new SchoolType(
            NIGHTMARE_RESOURCE,
            NIGHTMARE_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".nightmare").withStyle(Style.EMPTY.withColor(NIGHTMARE_COLOR)),
            ModAttributes.NIGHTMARE_SPELL_POWER,
            ModAttributes.NIGHTMARE_MAGIC_RESIST,
            sound(SoundEvents.ILLUSIONER_PREPARE_BLINDNESS),
            NIGHTMARE_MAGIC
    ));

    /** Teleportation: bodies cut in two places at once, torn gates, arms that reach through them. Seven spells ("teleport" in the code). */
    public static final ResourceLocation TELEPORT_RESOURCE = ArcanesOublies.id("teleport");
    public static final TagKey<Item> TELEPORT_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("teleport_focus"));
    public static final ResourceKey<DamageType> TELEPORT_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("teleport_magic"));
    public static final int TELEPORT_COLOR = 0xB26BFF;

    public static final DeferredHolder<SchoolType, SchoolType> TELEPORT = SCHOOLS.register(TELEPORT_RESOURCE.getPath(), () -> new SchoolType(
            TELEPORT_RESOURCE,
            TELEPORT_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".teleport").withStyle(Style.EMPTY.withColor(TELEPORT_COLOR)),
            ModAttributes.TELEPORT_SPELL_POWER,
            ModAttributes.TELEPORT_MAGIC_RESIST,
            sound(SoundEvents.ENDERMAN_TELEPORT),
            TELEPORT_MAGIC
    ));

    /** Ice magic, the White Silence: it does not freeze, it takes warmth away. Ten spells ("frost" in the code). */
    public static final ResourceLocation FROST_RESOURCE = ArcanesOublies.id("frost");
    public static final TagKey<Item> FROST_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("frost_focus"));
    public static final ResourceKey<DamageType> FROST_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("frost_magic"));
    public static final int FROST_COLOR = 0x9FE8FF;

    public static final DeferredHolder<SchoolType, SchoolType> FROST = SCHOOLS.register(FROST_RESOURCE.getPath(), () -> new SchoolType(
            FROST_RESOURCE,
            FROST_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".frost").withStyle(Style.EMPTY.withColor(FROST_COLOR)),
            ModAttributes.FROST_SPELL_POWER,
            ModAttributes.FROST_MAGIC_RESIST,
            sound(SoundEvents.AMETHYST_BLOCK_RESONATE),
            FROST_MAGIC
    ));

    /** Necromancy, the Order of the Vigil: the dead are not raised, they are listened to. Eight spells ("vigil" in the code). */
    public static final ResourceLocation VIGIL_RESOURCE = ArcanesOublies.id("vigil");
    public static final TagKey<Item> VIGIL_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("vigil_focus"));
    public static final ResourceKey<DamageType> VIGIL_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("vigil_magic"));
    public static final int VIGIL_COLOR = 0x8FA6F0;

    public static final DeferredHolder<SchoolType, SchoolType> VIGIL = SCHOOLS.register(VIGIL_RESOURCE.getPath(), () -> new SchoolType(
            VIGIL_RESOURCE,
            VIGIL_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".vigil").withStyle(Style.EMPTY.withColor(VIGIL_COLOR)),
            ModAttributes.VIGIL_SPELL_POWER,
            ModAttributes.VIGIL_MAGIC_RESIST,
            sound(SoundEvents.BELL_RESONATE),
            VIGIL_MAGIC
    ));

    /**
     * Arcane Steampunk: meshed wheels, brass, copper and gold, violet crystals for engines, runes for circuits; an arm of
     * enamel and gold that turns into weapons, a floor of wheels under foes' feet. Seven spells ("steam" in the code).
     */
    public static final ResourceLocation STEAM_RESOURCE = ArcanesOublies.id("steam");
    public static final TagKey<Item> STEAM_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("steam_focus"));
    public static final ResourceKey<DamageType> STEAM_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("steam_magic"));
    public static final int STEAM_COLOR = 0xE0A94A;

    public static final DeferredHolder<SchoolType, SchoolType> STEAM = SCHOOLS.register(STEAM_RESOURCE.getPath(), () -> new SchoolType(
            STEAM_RESOURCE,
            STEAM_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".steam").withStyle(Style.EMPTY.withColor(STEAM_COLOR)),
            ModAttributes.STEAM_SPELL_POWER,
            ModAttributes.STEAM_MAGIC_RESIST,
            sound(SoundEvents.PISTON_EXTEND),
            STEAM_MAGIC
    ));

    /**
     * Earth and Stone: soil, granite, schist, obsidian, crystal; the ground split open, armour and cages of rock, a nave of
     * crystals, the hand of a titan. Eight spells.
     */
    public static final ResourceLocation TERRA_RESOURCE = ArcanesOublies.id("terra");
    public static final TagKey<Item> TERRA_FOCUS = TagKey.create(Registries.ITEM, ArcanesOublies.id("terra_focus"));
    public static final ResourceKey<DamageType> TERRA_MAGIC = ResourceKey.create(Registries.DAMAGE_TYPE, ArcanesOublies.id("terra_magic"));
    public static final int TERRA_COLOR = 0xD9A860;

    public static final DeferredHolder<SchoolType, SchoolType> TERRA = SCHOOLS.register(TERRA_RESOURCE.getPath(), () -> new SchoolType(
            TERRA_RESOURCE,
            TERRA_FOCUS,
            Component.translatable("school." + ArcanesOublies.MODID + ".terra").withStyle(Style.EMPTY.withColor(TERRA_COLOR)),
            ModAttributes.TERRA_SPELL_POWER,
            ModAttributes.TERRA_MAGIC_RESIST,
            sound(SoundEvents.DEEPSLATE_PLACE),
            TERRA_MAGIC
    ));

    private ModSchools() {}

    /** A school's default cast sound, as the holder Iron's asks for. */
    private static Holder<SoundEvent> sound(SoundEvent sound) {
        return BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound);
    }
}
