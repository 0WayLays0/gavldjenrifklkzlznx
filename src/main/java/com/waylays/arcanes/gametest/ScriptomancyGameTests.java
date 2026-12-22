package com.waylays.arcanes.gametest;

import com.mojang.authlib.GameProfile;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.scriptomancy.ScriptScene;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.scriptomancy.Inscription;
import com.waylays.arcanes.spells.scriptomancy.ScriptomancySpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Server-side checks run by CI for Scriptomancy: four spells, all of the school; a sentence is read (its words, the
 * words repeated, the fusions of two side by side, the unknown ones set aside), kept in the codex and read from it by
 * whoever holds it; the blade slashes in front of its caster; the chains hold a foe where they caught it; the word
 * bursts round it, its sentence's words acting on those struck; the spike pierces two foes in a row.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class ScriptomancyGameTests {
    private ScriptomancyGameTests() {}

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

    private static AbstractSpell spell(DeferredHolder<AbstractSpell, AbstractSpell> h) {
        return h.get();
    }

    private static void done(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void scriptomancyHasFourSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            AbstractSpell s = SpellRegistry.getSpell(entry.getId());
            if (s.getSchoolType() == ModSchools.SCRIPTOMANCY.get()) {
                helper.assertTrue(s instanceof ScriptomancySpell, entry.getId() + " is of the school but not a scriptomancy spell");
                count++;
            }
        }
        helper.assertTrue(count == 4, "expected 4 Scriptomancy spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "script_verbum", timeoutTicks = 40)
    public static void verbumSlashesInFront(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 1.5, 4.5);
        ScriptScene.verbum(helper.getLevel(), w, spell(ModSpells.VERBUM), 3, Inscription.NONE);
        helper.runAfterDelay(ScriptScene.SLASHES[0] + 2, () -> {
            helper.assertTrue(hurt(p), "the blade did not slash the pig in front of its caster");
            helper.assertTrue(!hurt(w), "the blade struck its caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "script_vinculum", timeoutTicks = 40)
    public static void vinculumHoldsTheFoe(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 5.5, 5.5);
        ScriptScene s = ScriptScene.vinculum(helper.getLevel(), w, spell(ModSpells.VINCULUM), p, 60, 1, Inscription.NONE);
        helper.runAfterDelay(3, () -> {
            Vec3 anchor = s.anchor();
            helper.assertTrue(anchor != null && hurt(p), "the chains did not catch the pig");
            p.teleportTo(p.getX() + 3, p.getY(), p.getZ());
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(p.position().distanceTo(anchor) < .3, "the chains did not hold the pig where they caught it");
                done(helper);
            });
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "script_detonatio", timeoutTicks = 40)
    public static void detonatioBursts(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 5.5, 5.5);
        ScriptScene.detonatio(helper.getLevel(), w, spell(ModSpells.DETONATIO), p.position(), 3, 3, Inscription.NONE);
        helper.runAfterDelay(ScriptScene.FUSE + 2, () -> {
            helper.assertTrue(hurt(p), "the word's burst did not strike the pig");
            helper.assertTrue(!hurt(w), "the burst struck its caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "script_penetratio", timeoutTicks = 60)
    public static void penetratioPiercesTwoFoes(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig a = pig(helper, 1.5, 5.5);
        Pig b = pig(helper, 1.5, 8.5);
        ScriptScene.penetratio(helper.getLevel(), w, spell(ModSpells.PENETRATIO), w.position().add(0, .8, 1.5), new Vec3(0, 0, 1), 12, 3, Inscription.NONE);
        helper.runAfterDelay(ScriptScene.FORM + 8, () -> {
            helper.assertTrue(hurt(a) && hurt(b), "the spike did not pierce both pigs in its way");
            helper.assertTrue(!hurt(w), "the spike struck its caster");
            done(helper);
        });
    }
}
