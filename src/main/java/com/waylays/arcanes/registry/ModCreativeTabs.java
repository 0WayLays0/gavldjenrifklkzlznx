package com.waylays.arcanes.registry;

import com.waylays.arcanes.ArcanesOublies;
import fr.eclipse.creatures.artefact.Artefacts;
import fr.eclipse.creatures.registry.CreatureRegistry;
import fr.eclipse.magies.registry.GeminiItems;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.registries.ItemRegistry;
import net.minecraft.core.registries.Registries;
import com.waylays.arcanes.spells.fire.HeatColors;
import com.waylays.arcanes.spells.fire.StarfireSpell;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javax.annotation.Nullable;

/**
 * Three creative tabs: the spells, then all other things ({@link #THINGS}), then the creatures ({@link #CREATURES}). The first is laid out school by school (its spellbook first, then a scroll of each of its
 * spells at every level, in the order they were added). Stellar Fire is laid out by colour: a part for each of its
 * seven colours (red to violet, then green), each with every spell of that colour at every level. The bar of schools
 * beside the tab (client/CreativeTabFilter) shows one school (or one heat) at a time.
 */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ArcanesOublies.MODID);

    /**
     * A part of the tab: its spellbooks, then the scrolls of the spells it takes ({@code takes}); a part of another
     * ({@code parent}, shown with it) has its own {@code title} and {@code color}, else the school's.
     */
    public record Section(Supplier<SchoolType> school, Supplier<ItemStack> icon, List<Supplier<? extends Item>> books, Predicate<AbstractSpell> takes,
                          @Nullable Section parent, @Nullable Supplier<Component> title, int color, @Nullable ResourceLocation picture) {
        /** A school's part: every spell of the school. */
        public Section(Supplier<SchoolType> school, Supplier<ItemStack> icon, List<Supplier<? extends Item>> books) {
            this(school, icon, books, spell -> spell.getSchoolType() == school.get(), null, null, -1, null);
        }

        public boolean sub() {
            return parent != null;
        }
    }

    /** Stellar Fire's own part: its codex (its spells are in its heats' parts, shown with it). */
    public static final Section STARFIRE = new Section(ModSchools.STARFIRE, () -> new ItemStack(ModItems.STARFIRE_CODEX.get()),
            List.of(ModItems.STARFIRE_CODEX), spell -> false, null, null, -1, null);

    /** A part for heat {@code tier} of Stellar Fire: every spell of that heat. */
    private static Section heat(int tier) {
        return new Section(ModSchools.STARFIRE, () -> new ItemStack(ModItems.STARFIRE_CODEX.get()), List.of(),
                spell -> spell instanceof StarfireSpell fire && fire.tier() == tier, STARFIRE,
                () -> Component.translatable("gui." + ArcanesOublies.MODID + ".creative.heat", Component.translatable("heat." + ArcanesOublies.MODID + "." + tier),
                        HeatColors.CLASS[tier]), HeatColors.BODY[tier],
                ArcanesOublies.id("textures/gui/spell_icons/ember_bolt_" + HeatColors.ID[tier] + ".png"));
    }

    /** Rune Magic's own part: its codex (its spells are in its four kinds' parts, shown with it). */
    public static final Section RUNE = new Section(ModSchools.RUNE, () -> new ItemStack(ModItems.ELDER_RUNE_CODEX.get()),
            List.of(ModItems.ELDER_RUNE_CODEX), spell -> false, null, null, -1, null);

    /** A part for one kind of Rune Magic spell: Défensive, Offensive, Soutien, Alchimie. */
    private static Section rune(com.waylays.arcanes.spells.rune.RuneCategory c) {
        return new Section(ModSchools.RUNE, () -> new ItemStack(ModItems.ELDER_RUNE_CODEX.get()), List.of(),
                spell -> spell instanceof com.waylays.arcanes.spells.rune.RuneSpell r && r.category() == c, RUNE,
                () -> Component.translatable("gui." + ArcanesOublies.MODID + ".creative.rune", c.title()), c.color,
                ArcanesOublies.id("textures/gui/spell_icons/" + c.iconSpell + ".png"));
    }

    /** The mod's own; those of the merged addon come after them. */
    private static final List<Section> OWN = List.of(
            new Section(ModSchools.GOLD, () -> new ItemStack(ModItems.GOLDEN_GRIMOIRE.get()), List.of(ModItems.GOLDEN_GRIMOIRE)),
            new Section(ModSchools.EXPLOSION, () -> new ItemStack(ModItems.DETONATION_CODEX.get()), List.of(ModItems.DETONATION_CODEX)),
            new Section(ModSchools.BOOK, () -> new ItemStack(ModItems.LIVING_GRIMOIRE.get()), List.of(ModItems.LIVING_GRIMOIRE)),
            new Section(ModSchools.ERRETHYS, () -> scroll(ModSpells.MANA_DROMEDARY.get(), 1), List.of()),
            new Section(ModSchools.PHYSICAL, () -> scroll(ModSpells.PUNCH.get(), 1), List.of()),
            RUNE, rune(com.waylays.arcanes.spells.rune.RuneCategory.DEFENSIVE), rune(com.waylays.arcanes.spells.rune.RuneCategory.OFFENSIVE),
            rune(com.waylays.arcanes.spells.rune.RuneCategory.SUPPORT), rune(com.waylays.arcanes.spells.rune.RuneCategory.ALCHEMY),
            new Section(ModSchools.GLYPH, () -> new ItemStack(ModItems.SIX_INKS_CODEX.get()), List.of(ModItems.SIX_INKS_CODEX)),
            new Section(ModSchools.TOKEN, () -> new ItemStack(ModItems.SOUL_LEDGER.get()), List.of(ModItems.SOUL_LEDGER, ModItems.SOUL_TOKEN)),
            new Section(ModSchools.VERDIGRIS, () -> new ItemStack(ModItems.RUSTED_CODEX.get()), List.of(ModItems.RUSTED_CODEX)),
            new Section(ModSchools.WALL, () -> new ItemStack(ModItems.RAMPART_CODEX.get()), List.of(ModItems.RAMPART_CODEX)),
            new Section(ModSchools.GEM, () -> new ItemStack(ModItems.JEWELLERS_CODEX.get()), List.of(ModItems.JEWELLERS_CODEX)),
            new Section(ModSchools.COSMOS, () -> new ItemStack(ModItems.CODEX_OUT_OF_TIME.get()), List.of(ModItems.CODEX_OUT_OF_TIME)),
            new Section(ModSchools.BONE, () -> new ItemStack(ModItems.OSSUARY_CODEX.get()), List.of(ModItems.OSSUARY_CODEX)),
            new Section(ModSchools.WOOD, () -> new ItemStack(ModItems.SYLVAN_CODEX.get()), List.of(ModItems.SYLVAN_CODEX)),
            new Section(ModSchools.WATER, () -> new ItemStack(ModItems.TIDE_CODEX.get()), List.of(ModItems.TIDE_CODEX)),
            STARFIRE, heat(0), heat(1), heat(2), heat(3), heat(4), heat(5), heat(6),
            new Section(ModSchools.WIND, () -> new ItemStack(ModItems.WINDS_CODEX.get()), List.of(ModItems.WINDS_CODEX)),
            new Section(ModSchools.LOTUS, () -> new ItemStack(ModItems.LOTUS_CODEX.get()), List.of(ModItems.LOTUS_CODEX)),
            new Section(ModSchools.AURORA, () -> new ItemStack(ModItems.BOREAL_CODEX.get()), List.of(ModItems.BOREAL_CODEX)),
            new Section(ModSchools.MEND, () -> new ItemStack(ModItems.CODEX_OF_MENDING.get()), List.of(ModItems.CODEX_OF_MENDING)),
            new Section(ModSchools.TRAP, () -> new ItemStack(ModItems.TRAPPERS_CODEX.get()), List.of(ModItems.TRAPPERS_CODEX)),
            new Section(ModSchools.GALE, () -> new ItemStack(ModItems.VIOLET_GALE_CODEX.get()), List.of(ModItems.VIOLET_GALE_CODEX)),
            new Section(ModSchools.RINGS, () -> new ItemStack(ModItems.EIGHT_RINGS_CODEX.get()), List.of(ModItems.EIGHT_RINGS_CODEX)),
            new Section(ModSchools.OTHER, () -> new ItemStack(ModItems.OTHER_CODEX.get()), List.of(ModItems.OTHER_CODEX)),
            new Section(ModSchools.SPIRIT_FISTS, () -> new ItemStack(ModItems.SPIRIT_FISTS_CODEX.get()), List.of(ModItems.SPIRIT_FISTS_CODEX)),
            new Section(ModSchools.POLLUTED, () -> new ItemStack(ModItems.POLLUTED_CODEX.get()), List.of(ModItems.POLLUTED_CODEX)),
            new Section(ModSchools.CLAWS, () -> new ItemStack(ModItems.PLAGUE_CLAWS_CODEX.get()), List.of(ModItems.PLAGUE_CLAWS_CODEX)),
            new Section(ModSchools.OBSIDIAN, () -> new ItemStack(ModItems.DISASTER_OBSIDIAN_CODEX.get()), List.of(ModItems.DISASTER_OBSIDIAN_CODEX)),
            new Section(ModSchools.ARITHMANCY, () -> new ItemStack(ModItems.ARITHMANCY_CODEX.get()), List.of(ModItems.ARITHMANCY_CODEX)),
            new Section(ModSchools.CHRONOMANCY, () -> new ItemStack(ModItems.CHRONOMANCY_CODEX.get()), List.of(ModItems.CHRONOMANCY_CODEX)),
            new Section(ModSchools.UMBRA, () -> new ItemStack(ModItems.ECLIPSE_CODEX.get()), List.of(ModItems.ECLIPSE_CODEX, ModItems.ABYSSAL_BLADE)),
            new Section(ModSchools.STEAM, () -> new ItemStack(ModItems.STEAM_CODEX.get()), List.of(ModItems.STEAM_CODEX)),
            new Section(ModSchools.MAGNET, () -> new ItemStack(ModItems.MAGNET_CODEX.get()), List.of(ModItems.MAGNET_CODEX)),
            new Section(ModSchools.NIGHTMARE, () -> new ItemStack(ModItems.NIGHTMARE_CODEX.get()), List.of(ModItems.NIGHTMARE_CODEX)),
            new Section(ModSchools.TELEPORT, () -> new ItemStack(ModItems.RIFT_CODEX.get()), List.of(ModItems.RIFT_CODEX)),
            new Section(ModSchools.FROST, () -> new ItemStack(ModItems.FROST_CODEX.get()), List.of(ModItems.FROST_CODEX)),
            new Section(ModSchools.TERRA, () -> new ItemStack(ModItems.TERRA_CODEX.get()), List.of(ModItems.TERRA_CODEX)));

    /** One of the merged addon's schools: its spellbook, then what else goes with it, as the addon had them together. */
    private static Section merged(fr.eclipse.magies.registry.MagiesTab.Power power) {
        return new Section(power.school(), () -> new ItemStack(power.items().get(0).get()), power.items());
    }

    public static final List<Section> SECTIONS = java.util.stream.Stream.concat(OWN.stream(), fr.eclipse.magies.registry.MagiesTab.POWERS.stream().map(ModCreativeTabs::merged)).toList();

    /** Every spell of the mod: its own, then the merged addon's. */
    public static List<AbstractSpell> spells() {
        List<AbstractSpell> all = new java.util.ArrayList<>();
        ModSpells.SPELLS.getEntries().forEach(e -> all.add(e.get()));
        all.addAll(com.waylays.arcanes.merge.MergedAddon.spells());
        return all;
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + ArcanesOublies.MODID))
            .icon(() -> new ItemStack(ModItems.ECLIPSE_CODEX.get()))
            // Minecraft's own creative background: only the bar of schools beside it is the addon's
            .displayItems((parameters, output) -> {
                for (Section section : SECTIONS) {
                    section.books().forEach(book -> output.accept(book.get()));
                    for (AbstractSpell spell : spells()) {
                        if (!spell.isEnabled() || !section.takes().test(spell)) {
                            continue;
                        }
                        for (int level = spell.getMinLevel(); level <= spell.getMaxLevel(); level++) {
                            output.accept(scroll(spell, level));
                        }
                    }
                }
            })
            .build());

    /** All that is not a spell nor a creature, on one page: blocks, tools, weapons, artefacts, traps, then the blocks to build with. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> THINGS = TABS.register("objets", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + ArcanesOublies.MODID + ".objets"))
            .icon(() -> new ItemStack(ModItems.ABYSSAL_BLADE.get()))
            .withTabsBefore(MAIN.getId())
            .displayItems((parameters, output) -> things().forEach(output::accept))
            .build());

    /** Every creature's egg, and what makes them come. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CREATURES = TABS.register("creatures", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + ArcanesOublies.MODID + ".creatures"))
            .icon(() -> new ItemStack(ModItems.UMBRELIN_FIGHTER_SPAWN_EGG.get()))
            .withTabsBefore(THINGS.getId())
            .displayItems((parameters, output) -> {
                output.accept(CreatureRegistry.SPAWNER_ITEM.get());
                net.minecraft.core.registries.BuiltInRegistries.ITEM.stream().filter(i -> i instanceof net.minecraft.world.item.SpawnEggItem && ours(i)).forEach(output::accept);
            })
            .build());

    private static boolean ours(Item item) {
        String of = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).getNamespace();
        return of.equals(ArcanesOublies.MODID) || of.equals(com.waylays.arcanes.merge.MergedAddon.MAGIC) || of.equals(com.waylays.arcanes.merge.MergedAddon.CREATURES);
    }

    private static List<ItemStack> things() {
        List<ItemStack> out = new java.util.ArrayList<>();
        java.util.function.Consumer<Supplier<? extends Item>> add = i -> out.add(new ItemStack(i.get()));
        // Stations, chests, rituals
        List.<Supplier<? extends Item>>of(ModItems.RITUAL_CHALK, ModItems.ALTAR_OF_RITES, ModItems.ALEMBIC, ModItems.MEDICAL_TABLE, ModItems.LOOT_BOX, CreatureRegistry.SPAWNER_ITEM,
                // Care, and the staff's
                ModItems.NEEDLE, ModItems.BANDAGE, ModItems.SCALPEL, ModItems.SYRINGE, ModItems.CRUTCH, ModItems.CANE, ModItems.WHETSTONE, ModItems.OVERSEER_BRACER,
                // Weapons
                ModItems.ABYSSAL_BLADE, CreatureRegistry.DRAGONNE, CreatureRegistry.GLAIVE, CreatureRegistry.SPECTRAL_SPEAR, GeminiItems.BRISE_CIEL, GeminiItems.ECLAT_BRISE_CIEL,
                GeminiItems.SELENE,
                // Artefacts
                GeminiItems.ASTROLABE, GeminiItems.ECLAT_ASTROLABE, GeminiItems.COEUR_DE_LION, GeminiItems.MONOCLE, GeminiItems.CISEAU, GeminiItems.COEUR_D_ORAGE,
                GeminiItems.ECLAT_DE_LUNE, Artefacts.BALISE_ITEM, Artefacts.CLE, Artefacts.OEIL_ITEM, Artefacts.MASQUE).forEach(add);
        // The mask again, its breath whole
        ItemStack mask = new ItemStack(Artefacts.MASQUE.get());
        mask.set(Artefacts.SOUFFLE.get(), 100);
        out.add(mask);
        List.<Supplier<? extends Item>>of(Artefacts.SILLAGE, Artefacts.OBOLE, Artefacts.REGISTRE).forEach(add);
        Artefacts.ANNEAUX.values().forEach(add);
        fr.eclipse.magies.objets.Relics.ALL.values().forEach(add);
        fr.eclipse.creatures.pouch.Pouches.ALL.forEach(add);
        // What creatures leave, and the arena's plans
        List.<Supplier<? extends Item>>of(CreatureRegistry.DRAK_SCALE, CreatureRegistry.DRAK_STING, CreatureRegistry.WATCH_TORCH, CreatureRegistry.BALLISTA_PLAN, CreatureRegistry.ARENA_PLAN,
                CreatureRegistry.ARENA_REMOVER).forEach(add);
        com.waylays.arcanes.piege.Pieges.TRAP_ITEMS.values().forEach(t -> out.add(new ItemStack(t.get())));
        fr.eclipse.magies.registry.MyceliusBlocks.BLOCK_ITEMS.forEach(add);
        return out;
    }

    private ModCreativeTabs() {}

    /** The section a stack of the tab belongs to: a scroll by the section taking its spell, a spellbook by the section listing it. */
    @Nullable
    public static Section sectionOf(ItemStack stack) {
        AbstractSpell spell = stack.is(ItemRegistry.SCROLL.get()) && ISpellContainer.isSpellContainer(stack)
                ? ISpellContainer.get(stack).getSpellAtIndex(0).getSpell() : null;
        for (Section section : SECTIONS) {
            if (spell != null ? section.takes().test(spell) : section.books().stream().anyMatch(book -> stack.is(book.get()))) {
                return section;
            }
        }
        return null;
    }

    /** Whether choosing {@code section} shows {@code stack}: it is the section's own, or one of its parts'. */
    public static boolean shows(Section section, ItemStack stack) {
        Section of = sectionOf(stack);
        return of == section || of != null && of.parent() == section;
    }

    /** Whether {@code section} (or one of its parts) takes {@code spell}. */
    public static boolean covers(Section section, AbstractSpell spell) {
        for (Section s : SECTIONS) {
            if ((s == section || s.parent() == section) && s.takes().test(spell)) {
                return true;
            }
        }
        return false;
    }

    private static ItemStack scroll(AbstractSpell spell, int level) {
        ItemStack scroll = new ItemStack(ItemRegistry.SCROLL.get());
        ISpellContainer.createScrollContainer(spell, level, scroll);
        return scroll;
    }
}
