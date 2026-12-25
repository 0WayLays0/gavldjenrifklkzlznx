package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.aberration.AberrationScene;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;

/**
 * Server-side checks run by CI for the Others school ("Autres"): it holds exactly the ten spells gathered in it (the four
 * plant spells, the five Dispersement smoke spells and Light Corridor), with its codex and its focus; the Light Corridor
 * carries its caster forward and strikes the husk in its way.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class OtherGameTests {
    private OtherGameTests() {}

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "other_school")
    public static void othersAreRegistered(GameTestHelper helper) {
        SchoolType school = SchoolRegistry.getSchool(ModSchools.OTHER_RESOURCE);
        helper.assertTrue(school != null, "no Others school");
        List<DeferredHolder<AbstractSpell, AbstractSpell>> expected = List.of(ModSpells.THORN_BLOOM, ModSpells.POLLEN_CLOUD, ModSpells.SEED_VOLLEY,
                ModSpells.PHOTOSYNTHESIS, ModSpells.WISP_SHOT, ModSpells.SMOKE_STEP, ModSpells.SMOKE_NOVA, ModSpells.SMOKE_CYCLONE,
                ModSpells.DISPERSAL_FORM, ModSpells.LIGHT_CORRIDOR, ModSpells.NEXUS_APPROPRIATION);
        for (DeferredHolder<AbstractSpell, AbstractSpell> spell : expected) {
            helper.assertTrue(spell.get().getSchoolType() == school, spell.getId() + " is not in the Others school");
        }
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == school) {
                count++;
            }
        }
        helper.assertTrue(count == expected.size(), "expected " + expected.size() + " spells in the Others school, found " + count);
        helper.assertTrue(new ItemStack(ModItems.OTHER_CODEX.get()).getItem() instanceof SpellBook, "the Codex of Others is not a spellbook");
        helper.assertTrue(new ItemStack(Items.TINTED_GLASS).is(ModSchools.OTHER_FOCUS), "the others focus tag");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "other_corridor", timeoutTicks = 60)
    public static void theLightCorridorCarriesAndStrikes(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        // With its AI on: a mob without one does not move however it is pushed
        Witch runner = helper.spawn(EntityType.WITCH, new Vec3(1.5, 2, 4.5));
        runner.setYRot(-90);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 4.5));
        Vec3 start = runner.position();
        AberrationScene.spawn(helper.getLevel(), runner, ModSpells.LIGHT_CORRIDOR.get(), AberrationScene.Kind.CORRIDOR, start, new Vec3(1, 0, 0),
                AberrationScene.CORRIDOR_TIME + AberrationScene.CORRIDOR_AFTER, 3);
        helper.runAfterDelay(AberrationScene.CORRIDOR_TIME + 2, () -> {
            helper.assertTrue(runner.position().distanceTo(start) > 2, "the corridor did not carry its caster");
            helper.assertTrue(!husk.isAlive() || husk.getHealth() < husk.getMaxHealth(), "the corridor did not strike the husk in its way");
            runner.discard();
            husk.discard();
            helper.succeed();
        });
    }
}
