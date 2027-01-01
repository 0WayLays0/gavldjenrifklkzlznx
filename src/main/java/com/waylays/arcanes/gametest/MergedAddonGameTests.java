package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.merge.MergedAddon;
import com.waylays.arcanes.registry.ModCreativeTabs;
import com.waylays.arcanes.registry.ModItems;
import fr.eclipse.magies.registry.GeminiItems;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.ISpellContainer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

/** The addon merged into the mod (merge/MergedAddon): all of it is there, under the names it had, and alive. */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class MergedAddonGameTests {
    private MergedAddonGameTests() {}

    @GameTest(template = "platform")
    public static void theMergedAddonIsWhole(GameTestHelper helper) {
        helper.assertTrue(!ModList.get().isLoaded("eclipse"), "the addon is still a mod of its own");
        List<AbstractSpell> spells = MergedAddon.spells();
        helper.assertTrue(spells.size() >= 95, "only " + spells.size() + " of its spells are there");
        for (AbstractSpell spell : spells) {
            helper.assertTrue(ModCreativeTabs.SECTIONS.stream().anyMatch(s -> s.takes().test(spell)), spell.getSpellId() + " is on no page of the spells");
        }
        var commands = helper.getLevel().getServer().getCommands().getDispatcher().getRoot();
        helper.assertTrue(commands.getChild("eveil") != null, "/eveil is gone");
        helper.assertTrue(commands.getChild("arcanes") != null, "/arcanes is gone");
        // The tags both had are put together
        TagKey<net.minecraft.world.item.Item> books = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("curios", "spellbook"));
        helper.assertTrue(new ItemStack(GeminiItems.GRIMOIRE.get()).is(books), "the grimoire of Pollux cannot be worn");
        helper.assertTrue(new ItemStack(ModItems.RIFT_CODEX.get()).is(books), "the mod's own codices cannot be worn any more");
        // Books to fill, not with their spells set for good
        ItemStack moon = new ItemStack(GeminiItems.GRIMOIRE_LUNE.get());
        helper.assertTrue(ISpellContainer.isSpellContainer(moon) && ISpellContainer.get(moon).isEmpty() && ISpellContainer.get(moon).getMaxSpellCount() == 12,
                "the grimoire of the Moon is not twelve empty places");
        var filled = ISpellContainer.get(moon).mutableCopy();
        helper.assertTrue(filled.addSpell(spells.get(0), 1, false) && filled.toImmutable().getSpellAtIndex(0).canRemove(), "a spell cannot be put in it and taken out");
        // One from before: its spells kept, room made
        ItemStack old = new ItemStack(GeminiItems.GRIMOIRE.get());
        var set = ISpellContainer.create(1, true, true).mutableCopy();
        set.addSpell(spells.get(0), 5, true);
        ISpellContainer.set(old, set.toImmutable());
        ((io.redspace.ironsspellbooks.item.UniqueSpellBook) old.getItem()).initializeSpellContainer(old);
        helper.assertTrue(ISpellContainer.get(old).getActiveSpellCount() == 1 && ISpellContainer.get(old).getMaxSpellCount() == 12, "an old grimoire lost its spell, or has no room");
        helper.succeed();
    }

    /** The mod's casting gestures are everybody's: Iron's spells and those of any addon, but for what is drawn as a bow or has a movement made for it. */
    @GameTest(template = "platform")
    public static void everySpellHasItsGesture(GameTestHelper helper) {
        int without = 0, all = 0;
        StringBuilder which = new StringBuilder();
        for (AbstractSpell spell : io.redspace.ironsspellbooks.api.registry.SpellRegistry.REGISTRY) {
            String of = spell.getSpellResource().getNamespace();
            if (of.equals(ArcanesOublies.MODID) || spell.getSpellId().equals("irons_spellbooks:none")) {
                continue;
            }
            all++;
            if (com.waylays.arcanes.spells.Gesture.of(spell) == null) {
                without++;
                which.append(spell.getSpellId()).append(' ');
            }
        }
        ArcanesOublies.LOGGER.info("Gestures: {} spells of others, {} keep their own movement: {}", all, without, which);
        helper.assertTrue(all > 150 && without < 12, without + " of " + all + " spells have no gesture: " + which);
        helper.assertTrue(com.waylays.arcanes.spells.Gesture.of(io.redspace.ironsspellbooks.api.registry.SpellRegistry.FIREBALL_SPELL.get()) == com.waylays.arcanes.spells.Gesture.GREAT,
                "a fireball is not a great spell");
        helper.succeed();
    }

    /** Each of its creatures comes into the world and lives a moment. */
    @GameTest(template = "platform", skyAccess = true, batch = "merged_creatures", timeoutTicks = 200)
    public static void theMergedCreaturesLive(GameTestHelper helper) {
        List<Entity> made = new ArrayList<>();
        Vec3 at = helper.absoluteVec(new Vec3(4.5, 3, 4.5));
        BuiltInRegistries.ENTITY_TYPE.entrySet().stream().filter(e -> e.getKey().location().getNamespace().equals(MergedAddon.CREATURES)).forEach(e -> {
            // The giants, whose bodies are of many parts and wreck what is round them, are not let loose in a test
            if (e.getKey().location().getPath().contains("thalmyr") || e.getKey().location().getPath().contains("phalyndre")) {
                return;
            }
            Entity one = e.getValue().create(helper.getLevel());
            if (one instanceof Mob mob) {
                mob.moveTo(at.x, at.y, at.z);
                mob.setNoAi(true);
                helper.assertTrue(helper.getLevel().addFreshEntity(mob), e.getKey().location() + " does not come");
                made.add(mob);
            }
        });
        helper.assertTrue(made.size() >= 50, "only " + made.size() + " of its creatures are there");
        helper.runAfterDelay(20, () -> {
            made.forEach(e -> helper.assertTrue(e instanceof LivingEntity l && l.tickCount > 0, e.getType() + " does not live"));
            made.forEach(Entity::discard);
            helper.succeed();
        });
    }
}
