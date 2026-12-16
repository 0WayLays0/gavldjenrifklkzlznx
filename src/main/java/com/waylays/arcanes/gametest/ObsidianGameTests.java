package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.obsidian.ObsidianScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.obsidian.ObsidianSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for Disaster Obsidian: four spells, all of the school; the eruption strikes, throws up and
 * slows what is over it; the bastion hardens its caster, stops an arrow and wounds a foe at its spikes; the circle of
 * torment catches the foe inside it and, once shut, holds and bites it; the lance does nothing while it forms, then flies
 * and bursts on the foe in its way. Pigs stand in for the foes.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class ObsidianGameTests {
    private ObsidianGameTests() {}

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
    public static void disasterObsidianHasFourSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            AbstractSpell s = SpellRegistry.getSpell(entry.getId());
            if (s.getSchoolType() == ModSchools.OBSIDIAN.get()) {
                helper.assertTrue(s instanceof ObsidianSpell, entry.getId() + " is of the school but not an obsidian spell");
                count++;
            }
        }
        helper.assertTrue(count == 4, "expected 4 Disaster Obsidian spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "obsidian_eruption", timeoutTicks = 40)
    public static void obsidianEruptionStrikesAndSlows(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 5.5, 5.5);
        ObsidianScene.spawn(helper.getLevel(), w, spell(ModSpells.OBSIDIAN_ERUPTION), ObsidianScene.Kind.ERUPTION, p.position(), new Vec3(0, 0, 1), 3,
                ObsidianScene.ERUPTION_TIME, 3);
        helper.runAfterDelay(ObsidianScene.ERUPTION_RISE + 2, () -> {
            helper.assertTrue(hurt(p), "the spikes did not strike the pig over them");
            helper.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the eruption did not slow");
            helper.assertTrue(!hurt(w), "the eruption struck its caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "obsidian_bastion", timeoutTicks = 40)
    public static void darkBastionShelters(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 5.5);
        Pig p = pig(helper, 7.5, 5.5);
        ObsidianScene.spawn(helper.getLevel(), w, spell(ModSpells.DARK_BASTION), ObsidianScene.Kind.BASTION, w.position(), new Vec3(0, 0, 1),
                ObsidianScene.BASTION_R, 100, 2);
        Arrow arrow = new Arrow(EntityType.ARROW, helper.getLevel());
        Vec3 from = at(helper, 4.5, .6).add(0, 1, 0);
        arrow.moveTo(from.x, from.y, from.z);
        arrow.setDeltaMovement(0, 0, 1.2);
        helper.getLevel().addFreshEntity(arrow);
        helper.runAfterDelay(ObsidianScene.BASTION_EVERY + 2, () -> {
            helper.assertTrue(!arrow.isAlive(), "the arrow went through the bastion");
            helper.assertTrue(w.hasEffect(MobEffects.DAMAGE_RESISTANCE), "the bastion did not harden its caster");
            helper.assertTrue(hurt(p), "the bastion's spikes did not wound the pig at them");
            helper.assertTrue(!hurt(w), "the caster inside the bastion was struck");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "obsidian_torment", timeoutTicks = 100)
    public static void tormentCircleCatchesAndHolds(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Pig p = pig(helper, 8.3, 4.5);
        ObsidianScene s = ObsidianScene.spawn(helper.getLevel(), w, spell(ModSpells.TORMENT_CIRCLE), ObsidianScene.Kind.TORMENT, w.position(),
                new Vec3(0, 0, 1), ObsidianScene.TORMENT_OPEN, ObsidianScene.TORMENT_CLOSE + 60, 2);
        helper.runAfterDelay(3, () -> helper.assertTrue(s.holds(p) && !s.holds(w), "the circle did not catch the pig inside it (or caught its caster)"));
        helper.runAfterDelay(ObsidianScene.TORMENT_CLOSE - 4, () -> helper.assertTrue(!hurt(p), "the circle bit before it was shut"));
        helper.runAfterDelay(ObsidianScene.TORMENT_CLOSE + 3, () -> {
            helper.assertTrue(hurt(p), "the shut cage did not bite the pig it holds");
            helper.assertTrue(p.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the cage did not hold the pig");
            helper.assertTrue(!hurt(w), "the cage bit its caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "obsidian_lance", timeoutTicks = 80)
    public static void cataclysmLanceFormsFliesAndBursts(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 7.5, 4.5);
        ObsidianScene s = ObsidianScene.spawn(helper.getLevel(), w, spell(ModSpells.CATACLYSM_LANCE), ObsidianScene.Kind.LANCE,
                helper.absoluteVec(new Vec3(2.5, 2.6, 4.5)), new Vec3(1, 0, 0), 4, ObsidianScene.LANCE_FORM + ObsidianScene.LANCE_FLIGHT + ObsidianScene.LANCE_AFTER, 6);
        helper.runAfterDelay(ObsidianScene.LANCE_FORM - 2, () -> helper.assertTrue(!hurt(p) && s.impact() < 0, "the lance struck while it was forming"));
        helper.runAfterDelay(ObsidianScene.LANCE_FORM + 8, () -> {
            helper.assertTrue(s.impact() >= 0, "the lance never struck anything");
            helper.assertTrue(hurt(p), "the lance's burst did not strike the pig in its way");
            done(helper);
        });
    }
}
