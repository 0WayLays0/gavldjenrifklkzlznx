package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.chronomancy.ChronomancyScene;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.chronomancy.ChronomancySpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for Chronomancy: four spells, all of the school; the dial slows the foes inside it and
 * not those outside, nor its caster; Tempus quickens its caster and ends; Ruptura's wave strikes the foe in its way and
 * puts it back where it struck it; Vestigium turns a foe away from the caster. Pigs (and a zombie) stand in for foes.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class ChronomancyGameTests {
    private ChronomancyGameTests() {}

    private static Witch caster(GameTestHelper helper, double x, double z) {
        Witch w = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(x, 2, z));
        w.setYRot(0);
        return w;
    }

    private static Pig pig(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(x, 2, z));
    }

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    private static int slowness(LivingEntity e) {
        MobEffectInstance i = e.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        return i == null ? -1 : i.getAmplifier();
    }

    private static AbstractSpell spell(DeferredHolder<AbstractSpell, AbstractSpell> h) {
        return h.get();
    }

    private static void done(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void chronomancyHasFourSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            AbstractSpell s = SpellRegistry.getSpell(entry.getId());
            if (s.getSchoolType() == ModSchools.CHRONOMANCY.get()) {
                helper.assertTrue(s instanceof ChronomancySpell, entry.getId() + " is of the school but not a chronomancy spell");
                count++;
            }
        }
        helper.assertTrue(count == 4, "expected 4 Chronomancy spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "chronomancy_chronos", timeoutTicks = 40)
    public static void chronosSlowsTheFoesInside(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig in = pig(helper, 5.5, 5.5);
        Pig out = pig(helper, 1.5, 6.5);
        ChronomancyScene.chronos(helper.getLevel(), w, spell(ModSpells.CHRONOS), in.position(), 3, 100);
        helper.runAfterDelay(7, () -> {
            helper.assertTrue(slowness(in) >= 3, "the dial did not slow the pig inside it (" + slowness(in) + ")");
            helper.assertTrue(in.hasEffect(MobEffects.DIG_SLOWDOWN), "the dial did not slow the pig's reactions");
            helper.assertTrue(slowness(out) < 0, "the dial slowed a pig outside it");
            helper.assertTrue(slowness(w) < 0, "the dial slowed its caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "chronomancy_tempus", timeoutTicks = 60)
    public static void tempusQuickensItsCaster(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 3.5, 3.5);
        ChronomancyScene s = ChronomancyScene.tempus(helper.getLevel(), w, spell(ModSpells.TEMPUS), 30, 2);
        MobEffectInstance speed = w.getEffect(MobEffects.MOVEMENT_SPEED);
        helper.assertTrue(speed != null && speed.getAmplifier() == 2, "Tempus did not quicken its caster");
        helper.assertTrue(w.hasEffect(MobEffects.DIG_SPEED), "Tempus did not quicken its caster's hands");
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(s.isRemoved(), "Tempus did not end");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "chronomancy_ruptura", timeoutTicks = 60)
    public static void rupturaStrikesAndLoops(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 1.5, 6.5);
        ChronomancyScene s = ChronomancyScene.ruptura(helper.getLevel(), w, spell(ModSpells.RUPTURA), w.position().add(0, 0, 2.2), new Vec3(0, 0, 1), 10, 3);
        helper.runAfterDelay(ChronomancyScene.RIFT_OPEN + 6, () -> {
            helper.assertTrue(hurt(p), "the wave did not strike the pig in its way");
            Vec3 anchor = s.anchorOf(p);
            helper.assertTrue(anchor != null, "the struck pig is not held in the loop");
            p.teleportTo(p.getX() + 3, p.getY(), p.getZ());
            helper.runAfterDelay(ChronomancyScene.LOOP_EVERY + 1, () -> {
                helper.assertTrue(p.position().distanceTo(anchor) < .8, "the loop did not put the pig back where it was struck");
                helper.assertTrue(!hurt(w), "the wave struck its caster");
                done(helper);
            });
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "chronomancy_vestigium", timeoutTicks = 40)
    public static void vestigiumTurnsAFoeAway(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Villager v = helper.spawnWithNoFreeWill(EntityType.VILLAGER, new Vec3(2.5, 2, 2.5));
        Zombie z = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(6.5, 2, 6.5));
        z.setTarget(v);
        ChronomancyScene.vestigium(helper.getLevel(), v, spell(ModSpells.VESTIGIUM), 60, 3);
        // As soon as the scene has ticked (on a busy server, not always the very next tick)
        helper.succeedWhen(() -> {
            helper.assertTrue(z.getTarget() != v, "the zombie did not lose track of the caster");
            GameTestSetup.clearLeftovers(helper);
        });
    }
}
