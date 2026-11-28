package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.smoke.SmokeScene;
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
 * Server-side checks run by CI for Dispersement: the school is there with its five spells, its codex and its focus; the
 * wisp shot strikes and blinds the husk in its way; the step takes its caster ahead; the nova blinds and hurts the husk
 * beside the caster; the cyclone grinds the husk inside it; the husk that touches the smoke form is hurt and the form
 * makes its caster harder to hurt. Each test runs in a batch of its own.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class SmokeGameTests {
    // Test coordinates: y=1 is the platform's floor block, entities stand at y=2

    private SmokeGameTests() {}

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "smoke_school")
    public static void dispersementIsRegistered(GameTestHelper helper) {
        SchoolType school = SchoolRegistry.getSchool(ModSchools.DISPERSEMENT_RESOURCE);
        helper.assertTrue(school != null, "no Dispersement school");
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            AbstractSpell spell = SpellRegistry.getSpell(entry.getId());
            if (spell.getSchoolType() == school) {
                helper.assertTrue(spell instanceof ElementSpell, entry.getId() + " is in Dispersement but not one of its spells");
                count++;
            }
        }
        helper.assertTrue(count == 5, "expected 5 Dispersement spells, found " + count);
        helper.assertTrue(new ItemStack(ModItems.DISPERSEMENT_CODEX.get()).getItem() instanceof SpellBook, "the Codex of Dispersement is not a spellbook");
        helper.assertTrue(new ItemStack(Items.CHARCOAL).is(ModSchools.DISPERSEMENT_FOCUS), "the dispersement focus tag");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "smoke_shot", timeoutTicks = 60)
    public static void theWispShotStrikesAndBlinds(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(6.5, 2, 4.5));
        SmokeScene.spawn(helper.getLevel(), null, null, SmokeScene.Kind.SHOT, helper.absoluteVec(new Vec3(1.5, 3, 4.5)), new Vec3(1, 0, 0),
                SmokeScene.SHOT_TIME + SmokeScene.SHOT_AFTER, 3);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(hurt(husk), "the wisp shot did not strike the husk in its way");
            helper.assertTrue(husk.hasEffect(MobEffects.BLINDNESS), "the wisp shot's burst did not blind the husk");
            husk.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "smoke_step", timeoutTicks = 60)
    public static void theStepTakesItsCasterAhead(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch stepper = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(1.5, 2, 4.5));
        stepper.setYRot(-90);
        stepper.setYHeadRot(-90);
        stepper.setXRot(0);
        double before = stepper.getX();
        SmokeScene.step(helper.getLevel(), stepper, null, 5, 2);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(stepper.getX() - before > 2.5, "the smoke step did not take the witch ahead (moved " + (stepper.getX() - before) + ")");
            stepper.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "smoke_nova", timeoutTicks = 60)
    public static void theNovaBlindsWhoeverIsNear(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(6.5, 2, 4.5));
        SmokeScene.spawn(helper.getLevel(), null, null, SmokeScene.Kind.NOVA, helper.absoluteVec(new Vec3(3.5, 2, 4.5)), new Vec3(0, 0, 1),
                SmokeScene.NOVA_TIME, 3);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(hurt(husk), "the smoke nova did not reach the husk three blocks away");
            helper.assertTrue(husk.hasEffect(MobEffects.BLINDNESS), "the smoke nova did not blind the husk");
            husk.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "smoke_cyclone", timeoutTicks = 80)
    public static void theCycloneGrindsWhoeverIsInside(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(6.5, 2, 4.5));
        SmokeScene.spawn(helper.getLevel(), null, null, SmokeScene.Kind.CYCLONE, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), new Vec3(0, 0, 1), 100, 4);
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(hurt(husk), "the smoke cyclone did not grind the husk inside it");
            husk.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "smoke_form", timeoutTicks = 60)
    public static void theSmokeFormHurtsWhoeverTouchesIt(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch smoke = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(4.5, 2, 4.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(5.6, 2, 4.5));
        SmokeScene.spawn(helper.getLevel(), smoke, null, SmokeScene.Kind.FORM, smoke.position(), new Vec3(0, 0, 1), 60, 3);
        helper.runAfterDelay(6, () -> {
            helper.assertTrue(hurt(husk), "the husk touching the smoke form was not hurt");
            helper.assertTrue(smoke.hasEffect(MobEffects.DAMAGE_RESISTANCE), "the smoke form did not make its caster harder to hurt");
            husk.discard();
            smoke.discard();
            helper.succeed();
        });
    }
}
