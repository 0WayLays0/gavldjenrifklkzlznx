package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.claws.ClawScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.claws.ClawSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for the Plague Claws: five spells, all of the school; the rake strikes (and poisons) what
 * is in front of the caster and not what is behind; the whirl strikes whoever comes near; the judgment claw does nothing
 * while it hangs, then strikes where it lands; the rain's thrown claws strike a foe; the void claws do nothing while
 * they gather and converge, then burst on their mark. Pigs stand in for the foes.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class ClawGameTests {
    private ClawGameTests() {}

    private static Witch caster(GameTestHelper helper, double x, double z) {
        Witch w = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(x, 2, z));
        w.setYRot(0);
        return w;
    }

    private static Pig pig(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(x, 2, z));
    }

    private static Vec3 at(GameTestHelper helper, double x, double z) {
        return helper.absoluteVec(new Vec3(x, 2, z));
    }

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    private static AbstractSpell spell(DeferredHolder<AbstractSpell, AbstractSpell> h) {
        return h.get();
    }

    private static void done(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void plagueClawsHaveFiveSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            AbstractSpell s = SpellRegistry.getSpell(entry.getId());
            if (s.getSchoolType() == ModSchools.CLAWS.get()) {
                helper.assertTrue(s instanceof ClawSpell, entry.getId() + " is of the school but not a claw spell");
                count++;
            }
        }
        helper.assertTrue(count == 5, "expected 5 Plague Claws spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "claws_rake", timeoutTicks = 40)
    public static void predatorRakeStrikesInFrontOnly(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 2.5);
        Pig front = pig(helper, 4.5, 5.5);
        Pig behind = pig(helper, 4.5, .6);
        ClawScene.spawn(helper.getLevel(), w, spell(ModSpells.PREDATOR_RAKE), ClawScene.Kind.RAKE, w.position().add(0, 1.1, 0), new Vec3(0, 0, 1),
                ClawScene.RAKE_REACH, ClawScene.RAKE_TIME, 3, 3);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(hurt(front), "the rake missed the pig in front");
            helper.assertTrue(front.hasEffect(MobEffects.POISON), "the rake's wound did not poison");
            helper.assertTrue(!hurt(behind), "the rake struck the pig behind the caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "claws_rend", timeoutTicks = 40)
    public static void circularRendStrikesWhoComesNear(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Pig p = pig(helper, 6.5, 4.5);
        ClawScene s = ClawScene.spawn(helper.getLevel(), w, spell(ModSpells.CIRCULAR_REND), ClawScene.Kind.REND, w.position(), new Vec3(0, 0, 1),
                ClawScene.REND_R, 100, 2, 4);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(hurt(p) && s.strikes() > 0, "the whirl did not strike the pig beside the caster");
            helper.assertTrue(!hurt(w), "the whirl struck its caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "claws_judgment", timeoutTicks = 60)
    public static void judgmentClawHangsThenStrikes(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 5.5, 5.5);
        ClawScene.spawn(helper.getLevel(), w, spell(ModSpells.JUDGMENT_CLAW), ClawScene.Kind.JUDGMENT, p.position(), new Vec3(0, 0, 1), 4,
                ClawScene.JUDGMENT_HANG + ClawScene.JUDGMENT_FALL + ClawScene.JUDGMENT_AFTER, 3, 3);
        int land = ClawScene.JUDGMENT_HANG + ClawScene.JUDGMENT_FALL;
        helper.runAfterDelay(land - 4, () -> helper.assertTrue(!hurt(p), "the claw struck before it landed"));
        helper.runAfterDelay(land + 2, () -> {
            helper.assertTrue(hurt(p), "the claw landed and did not strike the pig under it");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "claws_rain", timeoutTicks = 80)
    public static void lacerationRainStrikesAFoe(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 6.5);
        ClawScene rain = ClawScene.spawn(helper.getLevel(), w, spell(ModSpells.LACERATION_RAIN), ClawScene.Kind.RAIN, w.position(), new Vec3(0, 0, 1), 3,
                ClawScene.RAIN_FIRST + 3 * ClawScene.RAIN_EVERY + ClawScene.SHARD_FLIGHT + 6, 2, 3);
        helper.runAfterDelay(ClawScene.RAIN_FIRST + 2 * ClawScene.RAIN_EVERY + ClawScene.SHARD_FLIGHT + 3, () -> {
            helper.assertTrue(rain.strikes() > 0 && hurt(p), "none of the thrown claws struck the pig");
            helper.assertTrue(!hurt(w), "a thrown claw struck its caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "claws_void", timeoutTicks = 80)
    public static void voidClawsConvergeThenBurst(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 6.5);
        Vec3 target = p.position().add(0, 1, 0);
        ClawScene.spawn(helper.getLevel(), w, spell(ModSpells.VOID_CLAWS), ClawScene.Kind.VOID, w.position(), target.subtract(w.position()), 4,
                ClawScene.VOID_GATHER + ClawScene.VOID_CONVERGE + ClawScene.VOID_AFTER, 5, 5);
        int burst = ClawScene.VOID_GATHER + ClawScene.VOID_CONVERGE;
        helper.runAfterDelay(burst - 4, () -> helper.assertTrue(!hurt(p), "the void claws struck before they converged"));
        helper.runAfterDelay(burst + 2, () -> {
            helper.assertTrue(hurt(p), "the void claws' burst did not strike the pig at their mark");
            helper.assertTrue(p.hasEffect(MobEffects.POISON), "the burst did not poison");
            helper.assertTrue(!hurt(w), "the burst struck its caster");
            done(helper);
        });
    }
}
