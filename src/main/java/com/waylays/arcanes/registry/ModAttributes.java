package com.waylays.arcanes.registry;

import com.waylays.arcanes.ArcanesOublies;
import io.redspace.ironsspellbooks.api.attribute.MagicRangedAttribute;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Per-school power and resistance attributes, built like Iron's own (default 1.0 = 100%).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class ModAttributes {
    public static final DeferredRegister<Attribute> ATTRIBUTES = DeferredRegister.create(Registries.ATTRIBUTE, ArcanesOublies.MODID);

    public static final DeferredHolder<Attribute, Attribute> GOLD_SPELL_POWER = powerAttribute("gold");
    public static final DeferredHolder<Attribute, Attribute> GOLD_MAGIC_RESIST = resistanceAttribute("gold");
    public static final DeferredHolder<Attribute, Attribute> EXPLOSION_SPELL_POWER = powerAttribute("explosion");
    public static final DeferredHolder<Attribute, Attribute> EXPLOSION_MAGIC_RESIST = resistanceAttribute("explosion");
    public static final DeferredHolder<Attribute, Attribute> BOOK_SPELL_POWER = powerAttribute("book");
    public static final DeferredHolder<Attribute, Attribute> BOOK_MAGIC_RESIST = resistanceAttribute("book");
    public static final DeferredHolder<Attribute, Attribute> ERRETHYS_SPELL_POWER = powerAttribute("errethys");
    public static final DeferredHolder<Attribute, Attribute> ERRETHYS_MAGIC_RESIST = resistanceAttribute("errethys");
    /** Physical Prowess: how hard the fighter's moves hit, and how well they shrug off others' moves. */
    public static final DeferredHolder<Attribute, Attribute> PHYSICAL_SPELL_POWER = powerAttribute("physical");
    public static final DeferredHolder<Attribute, Attribute> PHYSICAL_MAGIC_RESIST = resistanceAttribute("physical");
    public static final DeferredHolder<Attribute, Attribute> RUNE_SPELL_POWER = powerAttribute("rune");
    public static final DeferredHolder<Attribute, Attribute> RUNE_MAGIC_RESIST = resistanceAttribute("rune");
    public static final DeferredHolder<Attribute, Attribute> GLYPH_SPELL_POWER = powerAttribute("glyph");
    public static final DeferredHolder<Attribute, Attribute> GLYPH_MAGIC_RESIST = resistanceAttribute("glyph");
    public static final DeferredHolder<Attribute, Attribute> TOKEN_SPELL_POWER = powerAttribute("token");
    public static final DeferredHolder<Attribute, Attribute> TOKEN_MAGIC_RESIST = resistanceAttribute("token");
    public static final DeferredHolder<Attribute, Attribute> VERDIGRIS_SPELL_POWER = powerAttribute("verdigris");
    public static final DeferredHolder<Attribute, Attribute> VERDIGRIS_MAGIC_RESIST = resistanceAttribute("verdigris");
    public static final DeferredHolder<Attribute, Attribute> WALL_SPELL_POWER = powerAttribute("wall");
    public static final DeferredHolder<Attribute, Attribute> WALL_MAGIC_RESIST = resistanceAttribute("wall");
    public static final DeferredHolder<Attribute, Attribute> GEM_SPELL_POWER = powerAttribute("gem");
    public static final DeferredHolder<Attribute, Attribute> GEM_MAGIC_RESIST = resistanceAttribute("gem");
    public static final DeferredHolder<Attribute, Attribute> COSMOS_SPELL_POWER = powerAttribute("cosmos");
    public static final DeferredHolder<Attribute, Attribute> COSMOS_MAGIC_RESIST = resistanceAttribute("cosmos");
    public static final DeferredHolder<Attribute, Attribute> BONE_SPELL_POWER = powerAttribute("bone");
    public static final DeferredHolder<Attribute, Attribute> BONE_MAGIC_RESIST = resistanceAttribute("bone");
    public static final DeferredHolder<Attribute, Attribute> WOOD_SPELL_POWER = powerAttribute("wood");
    public static final DeferredHolder<Attribute, Attribute> WOOD_MAGIC_RESIST = resistanceAttribute("wood");
    public static final DeferredHolder<Attribute, Attribute> WATER_SPELL_POWER = powerAttribute("water");
    public static final DeferredHolder<Attribute, Attribute> WATER_MAGIC_RESIST = resistanceAttribute("water");
    public static final DeferredHolder<Attribute, Attribute> STARFIRE_SPELL_POWER = powerAttribute("starfire");
    public static final DeferredHolder<Attribute, Attribute> STARFIRE_MAGIC_RESIST = resistanceAttribute("starfire");
    public static final DeferredHolder<Attribute, Attribute> WIND_SPELL_POWER = powerAttribute("wind");
    public static final DeferredHolder<Attribute, Attribute> WIND_MAGIC_RESIST = resistanceAttribute("wind");
    public static final DeferredHolder<Attribute, Attribute> LOTUS_SPELL_POWER = powerAttribute("lotus");
    public static final DeferredHolder<Attribute, Attribute> LOTUS_MAGIC_RESIST = resistanceAttribute("lotus");
    public static final DeferredHolder<Attribute, Attribute> AURORA_SPELL_POWER = powerAttribute("aurora");
    public static final DeferredHolder<Attribute, Attribute> AURORA_MAGIC_RESIST = resistanceAttribute("aurora");
    public static final DeferredHolder<Attribute, Attribute> MEND_SPELL_POWER = powerAttribute("mend");
    public static final DeferredHolder<Attribute, Attribute> MEND_MAGIC_RESIST = resistanceAttribute("mend");
    public static final DeferredHolder<Attribute, Attribute> TRAP_SPELL_POWER = powerAttribute("trap");
    public static final DeferredHolder<Attribute, Attribute> TRAP_MAGIC_RESIST = resistanceAttribute("trap");
    public static final DeferredHolder<Attribute, Attribute> GALE_SPELL_POWER = powerAttribute("gale");
    public static final DeferredHolder<Attribute, Attribute> GALE_MAGIC_RESIST = resistanceAttribute("gale");
    public static final DeferredHolder<Attribute, Attribute> RINGS_SPELL_POWER = powerAttribute("rings");
    public static final DeferredHolder<Attribute, Attribute> RINGS_MAGIC_RESIST = resistanceAttribute("rings");
    public static final DeferredHolder<Attribute, Attribute> OTHER_SPELL_POWER = powerAttribute("other");
    public static final DeferredHolder<Attribute, Attribute> OTHER_MAGIC_RESIST = resistanceAttribute("other");
    public static final DeferredHolder<Attribute, Attribute> SPIRIT_FISTS_SPELL_POWER = powerAttribute("spirit_fists");
    public static final DeferredHolder<Attribute, Attribute> SPIRIT_FISTS_MAGIC_RESIST = resistanceAttribute("spirit_fists");
    public static final DeferredHolder<Attribute, Attribute> POLLUTED_SPELL_POWER = powerAttribute("polluted");
    public static final DeferredHolder<Attribute, Attribute> POLLUTED_MAGIC_RESIST = resistanceAttribute("polluted");
    public static final DeferredHolder<Attribute, Attribute> CLAWS_SPELL_POWER = powerAttribute("claws");
    public static final DeferredHolder<Attribute, Attribute> CLAWS_MAGIC_RESIST = resistanceAttribute("claws");
    public static final DeferredHolder<Attribute, Attribute> OBSIDIAN_SPELL_POWER = powerAttribute("obsidian");
    public static final DeferredHolder<Attribute, Attribute> OBSIDIAN_MAGIC_RESIST = resistanceAttribute("obsidian");
    public static final DeferredHolder<Attribute, Attribute> ARITHMANCY_SPELL_POWER = powerAttribute("arithmancy");
    public static final DeferredHolder<Attribute, Attribute> ARITHMANCY_MAGIC_RESIST = resistanceAttribute("arithmancy");
    public static final DeferredHolder<Attribute, Attribute> CHRONOMANCY_SPELL_POWER = powerAttribute("chronomancy");
    public static final DeferredHolder<Attribute, Attribute> CHRONOMANCY_MAGIC_RESIST = resistanceAttribute("chronomancy");
    public static final DeferredHolder<Attribute, Attribute> SCRIPTOMANCY_SPELL_POWER = powerAttribute("scriptomancy");
    public static final DeferredHolder<Attribute, Attribute> SCRIPTOMANCY_MAGIC_RESIST = resistanceAttribute("scriptomancy");
    public static final DeferredHolder<Attribute, Attribute> ALPHARD_SPELL_POWER = powerAttribute("alphard");
    public static final DeferredHolder<Attribute, Attribute> ALPHARD_MAGIC_RESIST = resistanceAttribute("alphard");
    public static final DeferredHolder<Attribute, Attribute> UMBRA_SPELL_POWER = powerAttribute("umbra");
    public static final DeferredHolder<Attribute, Attribute> UMBRA_MAGIC_RESIST = resistanceAttribute("umbra");
    public static final DeferredHolder<Attribute, Attribute> STEAM_SPELL_POWER = powerAttribute("steam");
    public static final DeferredHolder<Attribute, Attribute> STEAM_MAGIC_RESIST = resistanceAttribute("steam");
    public static final DeferredHolder<Attribute, Attribute> MAGNET_SPELL_POWER = powerAttribute("magnet");
    public static final DeferredHolder<Attribute, Attribute> MAGNET_MAGIC_RESIST = resistanceAttribute("magnet");
    public static final DeferredHolder<Attribute, Attribute> NIGHTMARE_SPELL_POWER = powerAttribute("nightmare");
    public static final DeferredHolder<Attribute, Attribute> NIGHTMARE_MAGIC_RESIST = resistanceAttribute("nightmare");
    public static final DeferredHolder<Attribute, Attribute> TELEPORT_SPELL_POWER = powerAttribute("teleport");
    public static final DeferredHolder<Attribute, Attribute> TELEPORT_MAGIC_RESIST = resistanceAttribute("teleport");
    public static final DeferredHolder<Attribute, Attribute> FROST_SPELL_POWER = powerAttribute("frost");
    public static final DeferredHolder<Attribute, Attribute> FROST_MAGIC_RESIST = resistanceAttribute("frost");
    public static final DeferredHolder<Attribute, Attribute> VIGIL_SPELL_POWER = powerAttribute("vigil");
    public static final DeferredHolder<Attribute, Attribute> VIGIL_MAGIC_RESIST = resistanceAttribute("vigil");
    public static final DeferredHolder<Attribute, Attribute> TERRA_SPELL_POWER = powerAttribute("terra");
    public static final DeferredHolder<Attribute, Attribute> TERRA_MAGIC_RESIST = resistanceAttribute("terra");

    private ModAttributes() {}

    @SubscribeEvent
    public static void addToEntities(EntityAttributeModificationEvent event) {
        event.getTypes().forEach(type -> ATTRIBUTES.getEntries().forEach(attribute -> event.add(type, attribute)));
    }

    private static DeferredHolder<Attribute, Attribute> powerAttribute(String school) {
        String name = school + "_spell_power";
        return ATTRIBUTES.register(name, () -> new MagicRangedAttribute("attribute." + ArcanesOublies.MODID + "." + name, 1.0D, -100, 100).setSyncable(true));
    }

    private static DeferredHolder<Attribute, Attribute> resistanceAttribute(String school) {
        String name = school + "_magic_resist";
        return ATTRIBUTES.register(name, () -> new MagicRangedAttribute("attribute." + ArcanesOublies.MODID + "." + name, 1.0D, -100, 100).setSyncable(true));
    }
}
