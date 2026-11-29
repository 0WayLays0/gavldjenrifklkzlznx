package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.aberration.AberrationScene;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.ElementSpell;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for Aberration: the school is there with its eight spells, its codex and its focus; a
 * shard strikes the husk in its way; the melted ground slows and burns the husk on it; the rift drags the husk in and
 * spits it out elsewhere; the eyes make the husk they stare at glow and strike it; the colorless world slows the husk in
 * it; a column of the cascade strikes; transcendence makes its bearer untouchable and burns the husk beside it. Each
 * test runs in a batch of its own.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class AberrationGameTests {
    // Test coordinates: y=1 is the platform's floor block, entities stand at y=2

    private AberrationGameTests() {}

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "aberration_school")
    public static void aberrationIsRegistered(GameTestHelper helper) {
        SchoolType school = SchoolRegistry.getSchool(ModSchools.ABERRATION_RESOURCE);
        helper.assertTrue(school != null, "no Aberration school");
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            AbstractSpell spell = SpellRegistry.getSpell(entry.getId());
            if (spell.getSchoolType() == school) {
                helper.assertTrue(spell instanceof ElementSpell, entry.getId() + " is in Aberration but not one of its spells");
                count++;
            }
        }
        helper.assertTrue(count == 8, "expected 8 Aberration spells, found " + count);
        helper.assertTrue(new ItemStack(ModItems.ABERRATION_CODEX.get()).getItem() instanceof SpellBook, "the Codex of Aberration is not a spellbook");
        helper.assertTrue(new ItemStack(Items.TINTED_GLASS).is(ModSchools.ABERRATION_FOCUS), "the aberration focus tag");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "aberration_shard", timeoutTicks = 60)
    public static void aShardStrikesWhatIsInItsWay(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(6.5, 2, 4.5));
        AberrationScene.spawn(helper.getLevel(), null, null, AberrationScene.Kind.SHARD, helper.absoluteVec(new Vec3(1.5, 3, 4.5)), new Vec3(1, 0, 0),
                AberrationScene.SHARD_TIME + AberrationScene.SHARD_AFTER, 3);
        helper.runAfterDelay(8, () -> {
            helper.assertTrue(hurt(husk), "the shard did not strike the husk in its way");
            husk.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "aberration_melt", timeoutTicks = 60)
    public static void theMeltSlowsAndBurns(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(5.5, 2, 4.5));
        AberrationScene.spawn(helper.getLevel(), null, null, AberrationScene.Kind.MELT, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), new Vec3(0, 0, 1), 80, 3);
        helper.runAfterDelay(22, () -> {
            helper.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the melted ground did not slow the husk on it");
            helper.assertTrue(hurt(husk), "the melted ground did not burn the husk on it");
            husk.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "aberration_rift", timeoutTicks = 80)
    public static void theRiftSwallowsAndSpitsOut(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 4.5));
        AberrationScene.spawn(helper.getLevel(), null, null, AberrationScene.Kind.RIFT, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), new Vec3(0, 0, 1), 60, 3);
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(hurt(husk), "the rift did not hurt the husk it swallowed");
            helper.assertTrue(husk.hasEffect(MobEffects.CONFUSION), "the husk the rift spat out is not dazed");
            husk.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "aberration_gaze", timeoutTicks = 80)
    public static void theEyesMarkAndStrike(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 4.5));
        AberrationScene.gaze(helper.getLevel(), null, null, husk, husk.position(), 60, 3);
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(husk.hasEffect(MobEffects.GLOWING), "the husk the eyes stare at does not glow");
            helper.assertTrue(hurt(husk), "the eyes' gaze did not strike the husk");
            husk.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "aberration_colorless", timeoutTicks = 60)
    public static void theColorlessWorldSlowsWhoeverIsInIt(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(6.5, 2, 4.5));
        AberrationScene.spawn(helper.getLevel(), null, null, AberrationScene.Kind.COLORLESS, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), new Vec3(0, 0, 1), 60,
                3);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(husk.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the colorless world did not slow the husk in it");
            helper.assertTrue(husk.hasEffect(MobEffects.WEAKNESS), "the colorless world did not weaken the husk in it");
            husk.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "aberration_cascade", timeoutTicks = 200)
    public static void theCascadesBeamStrikes(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(5.5, 2, 4.5));
        int life = 60;
        AberrationScene.spawn(helper.getLevel(), null, null, AberrationScene.Kind.CASCADE, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), new Vec3(0, 0, 1), life,
                3);
        helper.runAfterDelay(life - AberrationScene.CASCADE_BEAM + 3, () -> {
            helper.assertTrue(hurt(husk), "the cascade's beam did not strike the husk beside where it fell");
            husk.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "aberration_transcend", timeoutTicks = 60)
    public static void transcendenceMakesItsBearerUntouchable(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch saint = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(4.5, 2, 4.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(6.5, 2, 4.5));
        AberrationScene.spawn(helper.getLevel(), saint, null, AberrationScene.Kind.TRANSCEND, saint.position(), new Vec3(0, 0, 1), 60, 3);
        helper.runAfterDelay(5, () -> {
            helper.assertTrue(saint.hasEffect(MobEffects.DAMAGE_RESISTANCE), "transcendence did not make its bearer untouchable");
            helper.assertTrue(hurt(husk), "transcendence did not burn the husk beside its bearer");
            husk.discard();
            saint.discard();
            helper.succeed();
        });
    }
}
