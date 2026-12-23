package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.teleport.TeleportScene;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

import static com.waylays.arcanes.gametest.NightmareGameTests.caster;
import static com.waylays.arcanes.gametest.NightmareGameTests.done;
import static com.waylays.arcanes.gametest.NightmareGameTests.golem;
import static com.waylays.arcanes.gametest.NightmareGameTests.hurt;
import static com.waylays.arcanes.gametest.NightmareGameTests.pig;

/** Teleportation: who is moved, where to, and what it does to them. */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class TeleportGameTests {
    private TeleportGameTests() {}

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void teleportationHasSevenSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == ModSchools.TELEPORT.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 7, "expected 7 Teleportation spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "teleport_step", timeoutTicks = 60)
    public static void severedStepMovesAndCuts(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        w.setXRot(20);
        IronGolem near = golem(helper, 6, 1.5);
        Vec3 from = w.position();
        TeleportScene.step(helper.getLevel(), w, ModSpells.SEVERED_STEP.get(), 1, 6);
        helper.assertTrue(w.position().z > from.z + 1.5 && Math.abs(w.getY() - from.y) < 1.1, "the caster went from " + from + " to " + w.position());
        helper.assertTrue(helper.getLevel().noCollision(w), "the caster is in a wall");
        helper.assertTrue(hurt(near), "who stood by the cut was not cut");
        done(helper);
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "teleport_rifts", timeoutTicks = 100)
    public static void riftsLeadToEachOther(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        AbstractSpell spell = ModSpells.TWIN_RIFTS.get();
        w.setXRot(38);
        TeleportScene a = TeleportScene.rift(helper.getLevel(), w, spell, 1, null);
        helper.assertTrue(TeleportScene.open(w) == a, "the first gate does not wait for the other");
        w.setYRot(-75);
        w.setYHeadRot(-75);
        w.setXRot(16);
        TeleportScene b = TeleportScene.rift(helper.getLevel(), w, spell, 1, a);
        helper.assertTrue(TeleportScene.open(w) == null && a.position().distanceTo(b.position()) > 2, "two gates at " + a.position() + " and " + b.position());
        Pig pig = pig(helper, 4.5, 7.5);
        helper.runAfterDelay(12, () -> pig.teleportTo(a.getX(), a.getY(), a.getZ()));
        helper.runAfterDelay(16, () -> {
            helper.assertTrue(pig.distanceTo(b) < 2.2 && pig.distanceTo(b) < pig.distanceTo(a), "in at one gate, the pig is at " + pig.position() + ", the other at " + b.position());
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "teleport_out", timeoutTicks = 80)
    public static void castOutThrowsThoseBehindAhead(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 3.5);
        Pig behind = pig(helper, 4.5, 1.5);
        behind.setHealth(behind.getMaxHealth());
        TeleportScene.castOut(helper.getLevel(), w, ModSpells.CAST_OUT.get(), 1, 3);
        helper.runAfterDelay(TeleportScene.OUT_OPENS + 2, () -> {
            helper.assertTrue(behind.getZ() > w.getZ() + 1.5, "who stood behind was not thrown out ahead (" + behind.position() + ")");
            helper.assertTrue(hurt(behind), "it did not hurt");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "teleport_hand", timeoutTicks = 80)
    public static void handDragsAFoeBack(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1);
        IronGolem golem = golem(helper, 4.5, 7.5);
        helper.assertTrue(TeleportScene.hand(helper.getLevel(), w, ModSpells.REACHING_HAND.get(), 1, 6) != null, "the hand found no one");
        helper.runAfterDelay(TeleportScene.HAND_DRAWS + 3, () -> {
            helper.assertTrue(golem.distanceTo(w) < 3.2, "the golem was not dragged back (" + golem.distanceTo(w) + ")");
            helper.assertTrue(golem.hasEffect(ModEffects.STUNNED) && hurt(golem), "dragged back, it is neither dazed nor hurt");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "teleport_exchange", timeoutTicks = 60)
    public static void exchangeSwapsPlaces(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem golem = golem(helper, 4.5, 6.5);
        Vec3 a = w.position(), b = golem.position();
        helper.assertTrue(TeleportScene.exchange(helper.getLevel(), w, ModSpells.EXCHANGE.get(), 1, 6) != null, "no one to change places with");
        helper.assertTrue(w.position().distanceTo(b) < .1 && golem.position().distanceTo(a) < .1, "they did not change places");
        done(helper);
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "teleport_drop", timeoutTicks = 260)
    public static void endlessDropFallsThenEnds(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1);
        IronGolem golem = golem(helper, 4.5, 6);
        double floor = golem.getY();
        TeleportScene s = TeleportScene.drop(helper.getLevel(), w, ModSpells.ENDLESS_DROP.get(), 1, 6);
        helper.assertTrue(s != null, "no one to drop");
        helper.runAfterDelay(TeleportScene.DROP_OPENS + 2, () -> helper.assertTrue(golem.getY() > floor + 2, "it does not fall out of the sky (" + golem.getY() + ", floor " + floor + ")"));
        helper.succeedWhen(() -> {
            helper.assertTrue(s.isRemoved() && s.acts() > TeleportScene.DROPS, "still falling (" + s.acts() + ")");
            helper.assertTrue(hurt(golem) && !golem.hasEffect(ModEffects.STUNNED), "it is over, but not for the golem");
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "teleport_mark", timeoutTicks = 60)
    public static void pointOfReturnBringsBack(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 2.5, 2.5);
        Vec3 at = w.position();
        TeleportScene.mark(helper.getLevel(), w, ModSpells.POINT_OF_RETURN.get(), 1, 6);
        w.teleportTo(at.x + 4, at.y, at.z + 4);
        helper.runAfterDelay(5, () -> {
            TeleportScene s = TeleportScene.mark(w);
            helper.assertTrue(s != null, "nothing to go back to");
            s.goBack(w);
            helper.assertTrue(w.position().distanceTo(at) < .1 && TeleportScene.mark(w) == null, "the caster is not back");
            done(helper);
        });
    }
}
