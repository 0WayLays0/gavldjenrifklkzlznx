package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.plant.PlantScene;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.CastTimeFloor;
import com.waylays.arcanes.spells.ElementSpell;
import com.waylays.arcanes.ArcanesConfig;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for the plant spells: the bloom's thorns hurt; the pollen weakens enemies and heals the
 * caster; the seeds' spores poison; the sunlight heals. Also the minimum cast time every player's spell is charged for.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class ElementGameTests {
    private ElementGameTests() {}

    private static Witch caster(GameTestHelper helper, double x, double z) {
        Witch w = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(x, 2, z));
        w.setYRot(0);
        return w;
    }

    private static Vindicator foe(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.VINDICATOR, new Vec3(x, 2, z));
    }

    private static void done(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }

    private static int count(ResourceLocation id, GameTestHelper helper) {
        SchoolType school = SchoolRegistry.getSchool(id);
        helper.assertTrue(school != null, "no school " + id);
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            AbstractSpell spell = SpellRegistry.getSpell(entry.getId());
            if (spell.getSchoolType() == school) {
                helper.assertTrue(spell instanceof ElementSpell, entry.getId() + " is in the school but not one of its spells");
                count++;
            }
        }
        return count;
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void elementSchoolsAreRegistered(GameTestHelper helper) {
        helper.assertTrue(count(ModSchools.PLANT_RESOURCE, helper) == 5, "expected 5 Plant spells");
        helper.assertTrue(new ItemStack(ModItems.HERBARIUM_CODEX.get()).getItem() instanceof SpellBook, "the Herbarium Codex is not a spellbook");
        helper.assertTrue(new ItemStack(Items.BONE_MEAL).is(ModSchools.PLANT_FOCUS), "the plant focus tag");
        helper.succeed();
    }

    private static Vec3 at(GameTestHelper helper, double x, double z) {
        return helper.absoluteVec(new Vec3(x, 2, z));
    }







    /** The bloom's thorns make bleed; the pollen weakens enemies and heals the caster; the seeds' spores poison. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "plant_bloom", timeoutTicks = 100)
    public static void bloomPollenAndSeeds(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch caster = caster(helper, 4.5, .5);
        caster.setHealth(caster.getMaxHealth() * .4f);
        float hurt = caster.getHealth();
        Vindicator pierced = foe(helper, 1.5, 7.5);
        Vindicator sneezing = foe(helper, 5.5, 1.5);
        PlantScene.spawn(helper.getLevel(), caster, ModSpells.THORN_BLOOM.get(), PlantScene.Kind.BLOOM, at(helper, 2.5, 6.5), 0, PlantScene.BLOOM_TIME, 5);
        PlantScene pollen = PlantScene.spawn(helper.getLevel(), caster, ModSpells.POLLEN_CLOUD.get(), PlantScene.Kind.POLLEN, at(helper, 4.5, 1), 0,
                PlantScene.POLLEN_TIME, 4);
        Vindicator poisoned = foe(helper, 7.5, 7.5);
        // A volley thrown from the corner toward the far one (yaw -45: south-east)
        PlantScene seeds = PlantScene.spawn(helper.getLevel(), caster, ModSpells.SEED_VOLLEY.get(), PlantScene.Kind.SEEDS, at(helper, 3, 3), -45, PlantScene.SEEDS_TIME, 5);
        helper.runAfterDelay(PlantScene.SEED_BURST + 3, () -> {
            helper.assertTrue(pierced.getHealth() < pierced.getMaxHealth(), "the bloom's thorns did not hurt the enemy");
            helper.assertTrue(sneezing.hasEffect(MobEffects.WEAKNESS) && caster.getHealth() > hurt && pollen.healed() > 0,
                    "the pollen did not weaken the enemy and heal its caster");
            helper.assertTrue(seeds.strikes() > 0 && poisoned.hasEffect(MobEffects.POISON), "the seeds' spores did not poison");
            done(helper);
        });
    }

    /** The sunlight heals its caster. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "plant_sun", timeoutTicks = 100)
    public static void sunlightHeals(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch sunned = caster(helper, 1.5, 1.5);
        sunned.setHealth(sunned.getMaxHealth() * .4f);
        PlantScene sun = PlantScene.spawn(helper.getLevel(), sunned, ModSpells.PHOTOSYNTHESIS.get(), PlantScene.Kind.SUN, at(helper, 1.5, 1.5), 0,
                PlantScene.SUN_TIME, 4);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(sun.healed() > 0, "the sunlight did not heal its caster");
            done(helper);
        });
    }





    /** A player's spells take at least the minimum cast time (instant ones are charged); a mob's are left alone. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "cast_time")
    public static void playersChargeEverySpell(GameTestHelper helper) {
        int min = ArcanesConfig.minCastTicks();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Witch witch = caster(helper, 1.5, 1.5);
        AbstractSpell spray = ModSpells.THORN_BLOOM.get();
        helper.assertTrue(CastTimeFloor.apply(spray, player, 0) == min, "an instant spell is not charged for " + min + " ticks");
        helper.assertTrue(CastTimeFloor.apply(spray, witch, 0) == 0, "a mob's instant spell was slowed");
        AbstractSpell tide = ModSpells.BLACK_HOLE.get();
        helper.assertTrue(CastTimeFloor.apply(tide, player, min + 5) == min + 5, "a long cast was changed");
        helper.assertTrue(CastTimeFloor.apply(tide, player, 1) == Math.max(1, min), "a short charged cast was not drawn out");
        AbstractSpell firebolt = SpellRegistry.getSpell(ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "firebolt"));
        if (firebolt != null && firebolt != SpellRegistry.none()) {
            helper.assertTrue(CastTimeFloor.apply(firebolt, player, 0) == min, "Iron's own instant spell is not charged");
        }
        // A cast time set in the spell editor wins: an instant spell charged as long as it says, or not at all
        java.util.Map<ResourceLocation, java.util.Map<com.waylays.arcanes.editor.SpellTuning.Stat, Double>> before = com.waylays.arcanes.editor.SpellTuning.all();
        try {
            java.util.Map<ResourceLocation, java.util.Map<com.waylays.arcanes.editor.SpellTuning.Stat, Double>> tuned = new java.util.HashMap<>(before);
            tuned.put(spray.getSpellResource(), java.util.Map.of(com.waylays.arcanes.editor.SpellTuning.Stat.CAST_TIME, 47.0));
            com.waylays.arcanes.editor.SpellTuning.replace(tuned);
            helper.assertTrue(CastTimeFloor.forCast(spray, player, 0) == 47, "the editor's cast time was not taken: " + CastTimeFloor.forCast(spray, player, 0));
            tuned.put(spray.getSpellResource(), java.util.Map.of(com.waylays.arcanes.editor.SpellTuning.Stat.CAST_TIME, 0.0));
            com.waylays.arcanes.editor.SpellTuning.replace(tuned);
            helper.assertTrue(CastTimeFloor.forCast(spray, player, 0) == 0 && !CastTimeFloor.chargesInstant(spray), "a cast time of 0 did not make it instant");
        } finally {
            com.waylays.arcanes.editor.SpellTuning.replace(before);
        }
        helper.assertTrue(CastTimeFloor.forCast(spray, player, 0) == min, "the spell did not go back to the minimum");
        // "Sans incantation" set in the spell editor: at once, even with a cast time set, and the minimum back after
        try {
            java.util.Map<ResourceLocation, java.util.Map<com.waylays.arcanes.editor.SpellTuning.Stat, Double>> tuned = new java.util.HashMap<>(before);
            tuned.put(spray.getSpellResource(), java.util.Map.of(com.waylays.arcanes.editor.SpellTuning.Stat.NO_CAST_TIME, 1.0,
                    com.waylays.arcanes.editor.SpellTuning.Stat.CAST_TIME, 47.0));
            com.waylays.arcanes.editor.SpellTuning.replace(tuned);
            helper.assertTrue(CastTimeFloor.forCast(spray, player, 30) == 0 && !CastTimeFloor.chargesInstant(spray),
                    "a spell with no cast time still took " + CastTimeFloor.forCast(spray, player, 30) + " ticks");
            helper.assertTrue(CastTimeFloor.forCast(spray, witch, 30) == 30, "a mob's cast time was changed by a player's setting");
        } finally {
            com.waylays.arcanes.editor.SpellTuning.replace(before);
        }
        helper.assertTrue(CastTimeFloor.forCast(spray, player, 0) == min, "the spell did not go back to the minimum after \"no cast time\"");
        // "Sans recharge" set in the spell editor: the spell has no cooldown while it is on, and its own back after
        try {
            java.util.Map<ResourceLocation, java.util.Map<com.waylays.arcanes.editor.SpellTuning.Stat, Double>> tuned = new java.util.HashMap<>(before);
            tuned.put(spray.getSpellResource(), java.util.Map.of(com.waylays.arcanes.editor.SpellTuning.Stat.NO_COOLDOWN, 1.0));
            com.waylays.arcanes.editor.SpellTuning.replace(tuned);
            helper.assertTrue(com.waylays.arcanes.editor.SpellTuning.noCooldown(spray), "the editor's \"no cooldown\" was not taken");
            helper.assertTrue(NeoForge.EVENT_BUS.post(new io.redspace.ironsspellbooks.api.events.SpellCooldownAddedEvent.Pre(100, spray, player,
                    io.redspace.ironsspellbooks.api.spells.CastSource.SPELLBOOK)).isCanceled(), "a spell with no cooldown still started its cooldown");
        } finally {
            com.waylays.arcanes.editor.SpellTuning.replace(before);
        }
        helper.assertTrue(!com.waylays.arcanes.editor.SpellTuning.noCooldown(spray), "the spell kept no cooldown after it was turned off");
        helper.assertTrue(!NeoForge.EVENT_BUS.post(new io.redspace.ironsspellbooks.api.events.SpellCooldownAddedEvent.Pre(100, spray, player,
                io.redspace.ironsspellbooks.api.spells.CastSource.SPELLBOOK)).isCanceled(), "the spell's cooldown did not come back");
        // Only its own witch: the creatures of tests running beside this one stay
        witch.discard();
        helper.succeed();
    }
}
