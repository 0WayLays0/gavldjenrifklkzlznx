package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.fists.FistScene;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.ElementSpell;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for the Spirit Fists: the school is there with its seven spells, its codex (which fits
 * the spellbook slot) and its focus; the jab strikes the husk ahead; the barrage's punches strike the husk on the spot;
 * the uppercut throws the husk up; the palm crushes and slows it; the grasp holds it where it closed and crushes it;
 * the guardian fists punch the husk that comes near; the colossus strikes the husk round the spot. Each test runs in a
 * batch of its own.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class SpiritFistGameTests {
    // Test coordinates: y=1 is the platform's floor block, entities stand at y=2
    private static final TagKey<Item> CURIOS_SPELLBOOK = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("curios", "spellbook"));

    private SpiritFistGameTests() {}

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    private static void done(GameTestHelper helper, LivingEntity... all) {
        for (LivingEntity e : all) {
            e.discard();
        }
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "fists_school")
    public static void theSpiritFistsAreRegistered(GameTestHelper helper) {
        SchoolType school = SchoolRegistry.getSchool(ModSchools.SPIRIT_FISTS_RESOURCE);
        helper.assertTrue(school != null, "no Spirit Fists school");
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            AbstractSpell spell = SpellRegistry.getSpell(entry.getId());
            if (spell.getSchoolType() == school) {
                helper.assertTrue(spell instanceof ElementSpell, entry.getId() + " is in the Spirit Fists but not one of its spells");
                count++;
            }
        }
        helper.assertTrue(count == 7, "expected 7 Spirit Fists spells, found " + count);
        ItemStack codex = new ItemStack(ModItems.SPIRIT_FISTS_CODEX.get());
        helper.assertTrue(codex.getItem() instanceof SpellBook, "the Codex of the Spirit Fists is not a spellbook");
        helper.assertTrue(codex.is(CURIOS_SPELLBOOK), "the Codex of the Spirit Fists does not fit the spellbook slot");
        helper.assertTrue(new ItemStack(Items.EMERALD).is(ModSchools.SPIRIT_FISTS_FOCUS), "the Spirit Fists focus tag");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "fists_jab", timeoutTicks = 60)
    public static void theJabStrikesTheHuskAhead(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch caster = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(1.5, 2, 4.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(6.5, 2, 4.5));
        FistScene.spawn(helper.getLevel(), caster, null, FistScene.Kind.JAB, helper.absoluteVec(new Vec3(2.5, 3, 4.5)), new Vec3(1, 0, 0), FistScene.JAB_TIME,
                3);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(hurt(husk), "the jab did not strike the husk ahead");
            done(helper, husk, caster);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "fists_barrage", timeoutTicks = 80)
    public static void theBarragePunchesTheHuskOnTheSpot(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch caster = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(1.5, 2, 1.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 4.5));
        FistScene scene = FistScene.spawn(helper.getLevel(), caster, null, FistScene.Kind.BARRAGE, helper.absoluteVec(new Vec3(4.5, 2, 4.5)),
                new Vec3(1, 0, 1), 1 + FistScene.BARRAGE_PUNCHES * FistScene.BARRAGE_EVERY + FistScene.BARRAGE_PUNCH + 10, 2);
        helper.runAfterDelay(1 + 2 * FistScene.BARRAGE_EVERY + FistScene.BARRAGE_PUNCH + 2, () -> {
            helper.assertTrue(hurt(husk), "the barrage's punches did not strike the husk on the spot");
            helper.assertTrue(scene.strikes() >= 2, "the barrage struck only " + scene.strikes() + " time(s)");
            done(helper, husk, caster);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "fists_upheaval", timeoutTicks = 60)
    public static void theUpheavalThrowsTheHuskUp(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch caster = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(1.5, 2, 1.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 4.5));
        double y0 = husk.getY();
        FistScene.spawn(helper.getLevel(), caster, null, FistScene.Kind.UPHEAVAL, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), new Vec3(1, 0, 1),
                FistScene.UPHEAVAL_TIME, 3);
        helper.runAfterDelay(FistScene.UPHEAVAL_AT + 3, () -> {
            helper.assertTrue(hurt(husk), "the uppercut did not strike the husk over the portal");
            helper.assertTrue(husk.getY() > y0 + .2 || husk.getDeltaMovement().y > .2, "the uppercut did not throw the husk up");
            done(helper, husk, caster);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "fists_palm", timeoutTicks = 60)
    public static void thePalmCrushesAndSlows(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch caster = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(1.5, 2, 1.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(5.5, 2, 4.5));
        FistScene.spawn(helper.getLevel(), caster, null, FistScene.Kind.PALM, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), new Vec3(1, 0, 1),
                FistScene.PALM_TIME, 3);
        helper.runAfterDelay(FistScene.PALM_AT + 2, () -> {
            helper.assertTrue(hurt(husk), "the palm did not crush the husk under it");
            helper.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the palm did not slow the husk");
            done(helper, husk, caster);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "fists_grasp", timeoutTicks = 100)
    public static void theGraspHoldsThenCrushes(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch caster = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(1.5, 2, 1.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 4.5));
        Vec3 spot = husk.position();
        int hold = 30;
        FistScene.grasp(helper.getLevel(), caster, null, spot, husk, hold, 3);
        helper.runAfterDelay(FistScene.GRASP_CLOSE + 4, () -> husk.teleportTo(spot.x + 3, spot.y, spot.z));
        helper.runAfterDelay(FistScene.GRASP_CLOSE + 7, () -> {
            helper.assertTrue(husk.position().distanceTo(spot) < 1, "the grasp let the husk go away: " + husk.position().distanceTo(spot) + " blocks");
            helper.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the grasp did not hold the husk still");
        });
        helper.runAfterDelay(FistScene.GRASP_CLOSE + hold + 3, () -> {
            helper.assertTrue(hurt(husk), "the grasp did not crush the husk");
            done(helper, husk, caster);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "fists_guardians", timeoutTicks = 100)
    public static void theGuardiansPunchTheNearHusk(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch bearer = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(3.5, 2, 4.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(6.5, 2, 4.5));
        FistScene.spawn(helper.getLevel(), bearer, null, FistScene.Kind.GUARDIANS, bearer.position(), new Vec3(1, 0, 0), FistScene.GUARD_TIME, 3);
        helper.runAfterDelay(FistScene.GUARD_EVERY * 2 + 2, () -> {
            helper.assertTrue(hurt(husk), "the guardian fists did not punch the husk near their bearer");
            done(helper, husk, bearer);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "fists_colossus", timeoutTicks = 80)
    public static void theColossusStrikesAround(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch caster = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(.5, 2, .5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(7.5, 2, 4.5));
        FistScene.spawn(helper.getLevel(), caster, null, FistScene.Kind.COLOSSUS, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), new Vec3(1, 0, 1),
                FistScene.COLOSSUS_TIME, 3);
        helper.runAfterDelay(FistScene.COLOSSUS_AT + 2, () -> {
            helper.assertTrue(hurt(husk), "the colossus did not strike the husk three blocks from where it fell");
            done(helper, husk, caster);
        });
    }
}
