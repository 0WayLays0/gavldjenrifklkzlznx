package com.waylays.arcanes.registry;

import com.waylays.arcanes.ArcanesOublies;
import io.redspace.ironsspellbooks.api.registry.AttributeRegistry;
import io.redspace.ironsspellbooks.item.SpellBook;
import io.redspace.ironsspellbooks.item.weapons.AttributeContainer;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, ArcanesOublies.MODID);


    /** Gold school spellbook: 10 slots, +10% Gold Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> GOLDEN_GRIMOIRE = ITEMS.register("golden_grimoire",
            () -> spellbook(10, ModAttributes.GOLD_SPELL_POWER));

    /** Explosion school spellbook: 10 slots, +10% Explosion Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> DETONATION_CODEX = ITEMS.register("detonation_codex",
            () -> spellbook(10, ModAttributes.EXPLOSION_SPELL_POWER));

    /** Book school spellbook: 12 slots, +10% Book Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> LIVING_GRIMOIRE = ITEMS.register("living_grimoire",
            () -> spellbook(12, ModAttributes.BOOK_SPELL_POWER));


    /** Rune Magic spellbook (bound between two carved stone plates): 10 slots, +10% Rune Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> ELDER_RUNE_CODEX = ITEMS.register("elder_rune_codex",
            () -> spellbook(10, ModAttributes.RUNE_SPELL_POWER));

    /** Glyph Magic spellbook (six inks set in its cover): 10 slots, +10% Glyph Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> SIX_INKS_CODEX = ITEMS.register("six_inks_codex",
            () -> spellbook(10, ModAttributes.GLYPH_SPELL_POWER));

    /** Token Magic spellbook (a ledger set with soul tokens): 10 slots, +10% Token Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> SOUL_LEDGER = ITEMS.register("soul_ledger",
            () -> spellbook(10, ModAttributes.TOKEN_SPELL_POWER));

    /** A Soul Token (the server team's own model): the Token Magic focus, crafted from prismarine, gold and soul sand. */
    public static final DeferredHolder<Item, Item> SOUL_TOKEN = ITEMS.register("soul_token",
            () -> new Item(new Item.Properties().rarity(Rarity.UNCOMMON)));

    /** Moss, Copper and Rust spellbook (bound in verdigrised copper, overgrown): 10 slots, +10% power, +200 max mana. */
    public static final DeferredHolder<Item, Item> RUSTED_CODEX = ITEMS.register("rusted_codex",
            () -> spellbook(10, ModAttributes.VERDIGRIS_SPELL_POWER));

    /** Wall Magic spellbook (bound between two plates of stone brick): 10 slots, +10% Wall Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> RAMPART_CODEX = ITEMS.register("rampart_codex",
            () -> spellbook(10, ModAttributes.WALL_SPELL_POWER));

    /** Gem Magic spellbook (the Jeweller's Codex, five cut gems set in its cover): 10 slots, +10% power, +200 max mana. */
    public static final DeferredHolder<Item, Item> JEWELLERS_CODEX = ITEMS.register("jewellers_codex",
            () -> spellbook(10, ModAttributes.GEM_SPELL_POWER));

    /** Cosmos spellbook (the Codex Out of Time: deep space on its cover, the TVA's clock set in it): 12 slots, +10% power, +200 max mana. */
    public static final DeferredHolder<Item, Item> CODEX_OUT_OF_TIME = ITEMS.register("codex_out_of_time",
            () -> spellbook(12, ModAttributes.COSMOS_SPELL_POWER));

    /** Bone Magic spellbook (the Ossuary Codex: bound in bone, a skull set in its cover): 10 slots, +10% power, +200 max mana. */
    public static final DeferredHolder<Item, Item> OSSUARY_CODEX = ITEMS.register("ossuary_codex",
            () -> spellbook(10, ModAttributes.BONE_SPELL_POWER));

    /** Wood Magic spellbook (the Sylvan Codex: bound in bark between two boards, leaves growing out of it): 10 slots, +10% power, +200 max mana. */
    public static final DeferredHolder<Item, Item> SYLVAN_CODEX = ITEMS.register("sylvan_codex",
            () -> spellbook(10, ModAttributes.WOOD_SPELL_POWER));

    /** Water Magic spellbook (the Codex of the Tides: bound in sea-worn leather, a pearl in a shell on its cover): 10 slots, +10% power, +200 max mana. */
    public static final DeferredHolder<Item, Item> TIDE_CODEX = ITEMS.register("tide_codex",
            () -> spellbook(10, ModAttributes.WATER_SPELL_POWER));

    /** Stellar Fire spellbook (the Starfire Codex: bound in blackened leather, six flames burning round a star on its cover): 10 slots, +10% power, +200 max mana. */
    public static final DeferredHolder<Item, Item> STARFIRE_CODEX = ITEMS.register("starfire_codex",
            () -> spellbook(10, ModAttributes.STARFIRE_SPELL_POWER));
    public static final DeferredHolder<Item, Item> WINDS_CODEX = ITEMS.register("winds_codex",
            () -> spellbook(10, ModAttributes.WIND_SPELL_POWER));
    public static final DeferredHolder<Item, Item> LOTUS_CODEX = ITEMS.register("lotus_codex",
            () -> spellbook(10, ModAttributes.LOTUS_SPELL_POWER));
    public static final DeferredHolder<Item, Item> BOREAL_CODEX = ITEMS.register("boreal_codex",
            () -> spellbook(10, ModAttributes.AURORA_SPELL_POWER));
    public static final DeferredHolder<Item, Item> CODEX_OF_MENDING = ITEMS.register("codex_of_mending",
            () -> spellbook(10, ModAttributes.MEND_SPELL_POWER));
    public static final DeferredHolder<Item, Item> TRAPPERS_CODEX = ITEMS.register("trappers_codex",
            () -> spellbook(10, ModAttributes.TRAP_SPELL_POWER));
    public static final DeferredHolder<Item, Item> VIOLET_GALE_CODEX = ITEMS.register("violet_gale_codex",
            () -> spellbook(10, ModAttributes.GALE_SPELL_POWER));
    public static final DeferredHolder<Item, Item> EIGHT_RINGS_CODEX = ITEMS.register("eight_rings_codex",
            () -> spellbook(10, ModAttributes.RINGS_SPELL_POWER));
    public static final DeferredHolder<Item, Item> OTHER_CODEX = ITEMS.register("other_codex",
            () -> spellbook(10, ModAttributes.OTHER_SPELL_POWER));
    /** The Spirit Fists' spellbook: 10 slots, +10% Spirit Fists Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> SPIRIT_FISTS_CODEX = ITEMS.register("spirit_fists_codex",
            () -> spellbook(10, ModAttributes.SPIRIT_FISTS_SPELL_POWER));
    /** Polluted Magic's spellbook: 8 slots, +10% Polluted Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> POLLUTED_CODEX = ITEMS.register("polluted_codex",
            () -> spellbook(8, ModAttributes.POLLUTED_SPELL_POWER));
    /** The Plague Claws' spellbook: 8 slots, +10% Plague Claws Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> PLAGUE_CLAWS_CODEX = ITEMS.register("plague_claws_codex",
            () -> spellbook(8, ModAttributes.CLAWS_SPELL_POWER));
    /** Disaster Obsidian's spellbook: 8 slots, +10% Disaster Obsidian Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> DISASTER_OBSIDIAN_CODEX = ITEMS.register("disaster_obsidian_codex",
            () -> spellbook(8, ModAttributes.OBSIDIAN_SPELL_POWER));
    /** Arithmancy's spellbook: 8 slots, +10% Arithmancy Spell Power, +200 max mana; with it equipped, its operator can be changed. */
    public static final DeferredHolder<Item, Item> ARITHMANCY_CODEX = ITEMS.register("arithmancy_codex",
            () -> spellbook(8, ModAttributes.ARITHMANCY_SPELL_POWER));
    /** Chronomancy's spellbook: 8 slots, +10% Chronomancy Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> CHRONOMANCY_CODEX = ITEMS.register("chronomancy_codex",
            () -> spellbook(8, ModAttributes.CHRONOMANCY_SPELL_POWER));
    /** Scriptomancy's spellbook: 8 slots, +10% Scriptomancy Spell Power, +200 max mana; written in with a right-click. */
    /** The Void's spellbook: 8 slots, +10% Void Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> ECLIPSE_CODEX = ITEMS.register("eclipse_codex",
            () -> spellbook(8, ModAttributes.UMBRA_SPELL_POWER));
    /** Arcane Steampunk's spellbook: 8 slots, +10% Arcane Steampunk Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> STEAM_CODEX = ITEMS.register("steam_codex",
            () -> spellbook(8, ModAttributes.STEAM_SPELL_POWER));
    /** Magnetomancy's spellbook: 8 slots, +10% Magnetomancy Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> MAGNET_CODEX = ITEMS.register("magnet_codex",
            () -> spellbook(8, ModAttributes.MAGNET_SPELL_POWER));
    /** Nightmare's spellbook: 8 slots, +10% Nightmare Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> NIGHTMARE_CODEX = ITEMS.register("nightmare_codex",
            () -> spellbook(8, ModAttributes.NIGHTMARE_SPELL_POWER));
    /** Teleportation's spellbook: 8 slots, +10% Teleportation Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> RIFT_CODEX = ITEMS.register("rift_codex",
            () -> spellbook(8, ModAttributes.TELEPORT_SPELL_POWER));
    /** Earth and Stone's spellbook: 8 slots, +10% Earth and Stone Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> TERRA_CODEX = ITEMS.register("terra_codex",
            () -> spellbook(8, ModAttributes.TERRA_SPELL_POWER));
    /** Alphard's spellbook, Hydra's arsenal: 8 slots, +10% Alphard Spell Power, +200 max mana. */
    public static final DeferredHolder<Item, Item> ALPHARD_CODEX = ITEMS.register("alphard_codex",
            () -> spellbook(8, ModAttributes.ALPHARD_SPELL_POWER));
    public static final DeferredHolder<Item, Item> SCRIPTOMANCY_CODEX = ITEMS.register("scriptomancy_codex",
            () -> new com.waylays.arcanes.spells.scriptomancy.ScriptCodexItem(8, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant())
                    .withSpellbookAttributes(new AttributeContainer(ModAttributes.SCRIPTOMANCY_SPELL_POWER, .10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                            new AttributeContainer(AttributeRegistry.MAX_MANA, 200, AttributeModifier.Operation.ADD_VALUE)));


    /** A white cane (see CaneItem): its tap, right click, lights a blind player's surroundings (/ecran ... aveugle). */
    /** Six mechanical legs worn at the belt. */
    public static final DeferredHolder<Item, Item> ARACHNID_EXOSKELETON = ITEMS.register("arachnid_exoskeleton",
            () -> new com.waylays.arcanes.item.ExoskeletonItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    /** Worn on the forearm by the staff only: a right click with an empty hand unfolds its hologram (see Bracer). */
    public static final DeferredHolder<Item, Item> OVERSEER_BRACER = ITEMS.register("overseer_bracer",
            () -> new com.waylays.arcanes.rp.bracer.BracerItem(new Item.Properties().stacksTo(1).rarity(net.minecraft.world.item.Rarity.EPIC).fireResistant()));
    public static final DeferredHolder<Item, Item> CANE = ITEMS.register("cane", () -> new com.waylays.arcanes.item.CaneItem(new Item.Properties().stacksTo(1)));
    /** The goblin's egg: mossy green with a leather-brown speckle. */
    public static final DeferredHolder<Item, Item> GOBLIN_SPAWN_EGG = ITEMS.register("goblin_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.GOBLIN, 0x5C7A2E, 0x7A4E2C, new Item.Properties()));
    /** Ozmek's egg: blue with white war paint. */
    public static final DeferredHolder<Item, Item> OZMEK_SPAWN_EGG = ITEMS.register("ozmek_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.OZMEK, 0x4A6698, 0xE4EAF2, new Item.Properties()));
    /** The Umbrelins' eggs: black plate or robe with violet flame. */
    public static final DeferredHolder<Item, Item> UMBRELIN_FIGHTER_SPAWN_EGG = ITEMS.register("umbrelin_fighter_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.UMBRELIN_FIGHTER, 0x2E2A3C, 0xB05CFF, new Item.Properties()));
    public static final DeferredHolder<Item, Item> UMBRELIN_PROTECTOR_SPAWN_EGG = ITEMS.register("umbrelin_protector_spawn_egg",
            () -> new net.neoforged.neoforge.common.DeferredSpawnEggItem(ModEntities.UMBRELIN_PROTECTOR, 0x1A1424, 0xE2B0FF, new Item.Properties()));

    /** Ritual Chalk: chooses a group ritual and draws its circle on the ground (32 circles). */
    public static final DeferredHolder<Item, Item> RITUAL_CHALK = ITEMS.register("ritual_chalk",
            () -> new com.waylays.arcanes.ritual.RitualChalkItem(new Item.Properties().stacksTo(1).durability(32).rarity(Rarity.UNCOMMON)));

    /** The Altar of Rites (see AltarOfRitesBlock). */
    public static final DeferredHolder<Item, Item> ALTAR_OF_RITES = ITEMS.register("altar_of_rites",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.ALTAR_OF_RITES.get(), new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> ALEMBIC = ITEMS.register("alembic",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.ALEMBIC.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> MEDICAL_TABLE = ITEMS.register("medical_table",
            () -> new net.minecraft.world.item.BlockItem(ModBlocks.MEDICAL_TABLE.get(), new Item.Properties()));

    /** What the Abyssal Forge puts in a hand, for a time (see umbra/Abyssal). */
    public static final DeferredHolder<Item, Item> ABYSSAL_BLADE = ITEMS.register("abyssal_blade",
            () -> new com.waylays.arcanes.umbra.Abyssal.Blade(new Item.Properties().rarity(Rarity.RARE).fireResistant()
                    .attributes(net.minecraft.world.item.DiggerItem.createAttributes(com.waylays.arcanes.umbra.Abyssal.TIER, 5, -2.2f))));
    public static final DeferredHolder<Item, Item> ABYSSAL_AXE = ITEMS.register("abyssal_axe",
            () -> new com.waylays.arcanes.umbra.Abyssal.Axe(new Item.Properties().rarity(Rarity.RARE).fireResistant()
                    .attributes(net.minecraft.world.item.DiggerItem.createAttributes(com.waylays.arcanes.umbra.Abyssal.TIER, 8, -3.1f))));
    public static final DeferredHolder<Item, Item> ABYSSAL_PICKAXE = ITEMS.register("abyssal_pickaxe",
            () -> new com.waylays.arcanes.umbra.Abyssal.Pickaxe(new Item.Properties().rarity(Rarity.RARE).fireResistant()
                    .attributes(net.minecraft.world.item.DiggerItem.createAttributes(com.waylays.arcanes.umbra.Abyssal.TIER, 1, -2.8f))));
    public static final DeferredHolder<Item, Item> ABYSSAL_SHIELD = ITEMS.register("abyssal_shield",
            () -> new com.waylays.arcanes.umbra.Abyssal.Shield(new Item.Properties().rarity(Rarity.RARE).fireResistant().durability(1200)));

    /** The potions (see umbra/FlaskItem): drunk, or set down as an ornament (sneaking). */
    public static final DeferredHolder<Item, Item> ROOTBOUND_FLASK = ITEMS.register("rootbound_flask",
            () -> new com.waylays.arcanes.umbra.FlaskItem(ModBlocks.ROOTBOUND_FLASK.get(), new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredHolder<Item, Item> CHAINED_PHYLACTERY = ITEMS.register("chained_phylactery",
            () -> new com.waylays.arcanes.umbra.FlaskItem(ModBlocks.CHAINED_PHYLACTERY.get(), new Item.Properties().stacksTo(4).rarity(Rarity.EPIC)));
    public static final DeferredHolder<Item, Item> BLOODGLASS_BOTTLE = ITEMS.register("bloodglass_bottle",
            () -> new com.waylays.arcanes.umbra.FlaskItem(ModBlocks.BLOODGLASS_BOTTLE.get(), new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final DeferredHolder<Item, Item> NIGHTCUT_FLACON = ITEMS.register("nightcut_flacon",
            () -> new com.waylays.arcanes.umbra.FlaskItem(ModBlocks.NIGHTCUT_FLACON.get(), new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));

    private ModItems() {}

    /** A legendary school spellbook, like Iron's own: +10% power in its school and +200 max mana. */
    private static Item spellbook(int slots, Holder<Attribute> schoolPower) {
        return new SpellBook(slots, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC).fireResistant()).withSpellbookAttributes(
                new AttributeContainer(schoolPower, .10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE),
                new AttributeContainer(AttributeRegistry.MAX_MANA, 200, AttributeModifier.Operation.ADD_VALUE));
    }
}
