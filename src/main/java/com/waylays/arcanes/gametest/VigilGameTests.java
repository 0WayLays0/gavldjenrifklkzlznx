package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.vigil.Dead;
import com.waylays.arcanes.entity.vigil.VigilScene;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;

import static com.waylays.arcanes.gametest.NightmareGameTests.caster;
import static com.waylays.arcanes.gametest.NightmareGameTests.done;
import static com.waylays.arcanes.gametest.NightmareGameTests.golem;
import static com.waylays.arcanes.gametest.NightmareGameTests.hurt;
import static com.waylays.arcanes.gametest.NightmareGameTests.pig;

/** The Order of the Vigil: Traces of the dead, and its eight spells. */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class VigilGameTests {
    private VigilGameTests() {}

    private static float struck(LivingEntity by, LivingEntity e, float amount) {
        float before = e.getHealth();
        e.invulnerableTime = 0;
        e.hurt(e.level().damageSources().mobAttack(by), amount);
        return before - e.getHealth();
    }

    /** A Trace left at (x, z) by one of {@code type}, who did as {@code role} and whose bones are {@code limbs}; they came there in a line from the caster's side. */
    private static VigilScene trace(GameTestHelper helper, double x, double z, EntityType<?> type, Dead.Role role, Dead.Limbs limbs) {
        Pig body = pig(helper, x, z);
        List<Vec3> path = new ArrayList<>();
        for (int i = 0; i <= 10; i++) {
            path.add(body.position().add((i - 10) * .4, 0, 0));
        }
        VigilScene s = VigilScene.trace(body, new Dead(type, Component.literal("someone"), false, 1, role, limbs, null, null, body.position(), false, path));
        body.discard();
        return s;
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void necromancyHasEightSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == ModSchools.VIGIL.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 8, "expected 8 Necromancy spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "vigil_knell", timeoutTicks = 260)
    public static void knellGivesBackTheHarmDone(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 6);
        VigilScene s = VigilScene.knell(w, ModSpells.THE_KNELL.get(), 2);
        helper.assertTrue(s != null, "no one to toll for");
        helper.runAfterDelay(20, () -> {
            w.setHealth(w.getMaxHealth());
            struck(g, w, 20);
            helper.assertTrue(s.size() > 1, "it did not keep the harm done");
        });
        helper.runAfterDelay(VigilScene.KNELL_LIFE + 4, () -> {
            helper.assertTrue(s.count() == 3 && g.getMaxHealth() - g.getHealth() > 1.5f, "it tolled " + s.count() + " times and took " + (g.getMaxHealth() - g.getHealth()));
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "vigil_bearers", timeoutTicks = 60)
    public static void eachBearerTakesOneBlow(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        IronGolem g = golem(helper, 4.5, 6.5);
        trace(helper, 2.5, 2.5, EntityType.PIG, Dead.Role.BEAST, Dead.Limbs.OTHER);
        w.setHealth(w.getMaxHealth());
        VigilScene.bearers(w, ModSpells.PALLBEARERS.get(), 5, w);
        for (int i = 0; i < VigilScene.BEARERS; i++) {
            helper.assertTrue(struck(g, w, 1000) == 0 && w.isAlive(), "blow " + (i + 1) + " came through");
        }
        helper.assertTrue(struck(g, w, 2) > 0, "there was no one left, and yet the blow did nothing");
        done(helper);
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "vigil_guest", timeoutTicks = 160)
    public static void aDeadCraftsmanMends(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 2.5);
        ItemStack blade = new ItemStack(Items.IRON_SWORD);
        blade.setDamageValue(100);
        w.setItemSlot(EquipmentSlot.MAINHAND, blade);
        VigilScene t = trace(helper, 4.5, 5.5, EntityType.VILLAGER, Dead.Role.ARTISAN, Dead.Limbs.OTHER);
        VigilScene s = VigilScene.guest(w, ModSpells.THE_GUEST.get(), 5);
        helper.assertTrue(s != null && t.isRemoved(), "no one came, or the Trace is still there");
        helper.runAfterDelay(90, () -> {
            helper.assertTrue(w.getMainHandItem().getDamageValue() < 95, "nothing was mended (" + w.getMainHandItem().getDamageValue() + ")");
            s.discard();
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "vigil_step", timeoutTicks = 100)
    public static void lastStepWalksTheirWay(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 2.5);
        IronGolem g = golem(helper, 1.5, 7.5);
        VigilScene t = trace(helper, 7, 5.5, EntityType.PIG, Dead.Role.BEAST, Dead.Limbs.OTHER);
        Vec3 there = t.position();
        helper.assertTrue(VigilScene.step(w, ModSpells.LAST_STEP.get(), 5, false) != null, "there was no way to walk");
        helper.runAfterDelay(12, () -> {
            helper.assertTrue(VigilScene.remembered(w) && struck(g, w, 6) == 0, "within the memory, a blow reached them");
        });
        helper.runAfterDelay(VigilScene.STEP_TICKS + 6, () -> {
            helper.assertTrue(!w.isPassenger() && w.position().distanceTo(there) < 1, "they came to " + w.position() + ", not " + there);
            helper.assertTrue(!t.isRemoved(), "a Trace that is read stays");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "vigil_plot", timeoutTicks = 80)
    public static void threeBlowsOnHallowedGroundRoot(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 2);
        w.setXRot(40);
        IronGolem g = golem(helper, 4.5, 6);
        VigilScene s = VigilScene.plot(w, ModSpells.PERPETUAL_PLOT.get(), 5);
        helper.runAfterDelay(12, () -> {
            w.setHealth(w.getMaxHealth());
            struck(g, w, 1);
            struck(g, w, 1);
            helper.assertTrue(s.stonesOf(g) == 2 && !g.hasEffect(ModEffects.ENTANGLED), "two blows raised " + s.stonesOf(g) + " stones");
            struck(g, w, 1);
            helper.assertTrue(g.hasEffect(ModEffects.ENTANGLED) && s.stonesOf(g) == 0, "at the third it is not rooted");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "vigil_graft", timeoutTicks = 60)
    public static void ivoryGraftLendsAndBreaks(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 2.5);
        IronGolem g = golem(helper, 4.5, 7);
        trace(helper, 4.5, 4.5, EntityType.WOLF, Dead.Role.BEAST, Dead.Limbs.WOLF);
        double speed = w.getAttributeValue(Attributes.MOVEMENT_SPEED);
        VigilScene s = VigilScene.graft(w, ModSpells.IVORY_GRAFT.get(), 5, w);
        helper.assertTrue(s != null && w.getAttributeValue(Attributes.MOVEMENT_SPEED) > speed * 1.1, "a wolf's bones gave no speed");
        for (int i = 0; i < VigilScene.GRAFT_HITS; i++) {
            w.setHealth(w.getMaxHealth());
            struck(g, w, 1);
        }
        helper.assertTrue(s.isRemoved() && Math.abs(w.getAttributeValue(Attributes.MOVEMENT_SPEED) - speed) < 1.0E-4, "they did not break after " + VigilScene.GRAFT_HITS + " blows (" + s.count() + " left)");
        done(helper);
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "vigil_ask", timeoutTicks = 60)
    public static void aTraceAnswersOnce(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 3.5);
        IronGolem g = golem(helper, 4.5, 7);
        trace(helper, 4.5, 4.5, EntityType.IRON_GOLEM, Dead.Role.GUARD, Dead.Limbs.BEAR);
        VigilScene t = VigilScene.beside(w);
        helper.assertTrue(t != null, "no Trace at hand");
        float before = struck(w, g, 10);
        VigilScene.ask(w, ModSpells.THE_VIGIL.get(), 5, t, 2);
        helper.assertTrue(VigilScene.beside(w) == null, "it would answer again");
        float after = struck(w, g, 10);
        helper.assertTrue(after > before * 1.05f, "their weakness was not learnt (" + before + ", then " + after + ")");
        done(helper);
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "vigil_gate", timeoutTicks = 160)
    public static void processionDrainsThoseItGoesThrough(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4);
        IronGolem g = golem(helper, 4.5, 6.5);
        float whole = g.getMaxHealth();
        w.setHealth(w.getMaxHealth());
        VigilScene s = VigilScene.procession(w, ModSpells.GRAND_PROCESSION.get(), 10);
        helper.assertTrue(w.getHealth() < w.getMaxHealth() * .8f, "no Trace, and it cost nothing");
        helper.runAfterDelay(130, () -> {
            helper.assertTrue(g.getMaxHealth() < whole * .95f, "it went through and drew nothing (" + g.getMaxHealth() + " of " + whole + ")");
            s.discard();
            VigilScene d = VigilScene.on(g, VigilScene.Kind.DRAINED);
            helper.assertTrue(d != null, "nothing will give it back");
            d.discard();
            helper.assertTrue(Math.abs(g.getMaxHealth() - whole) < .01f, "it was not given back");
            done(helper);
        });
    }
}
