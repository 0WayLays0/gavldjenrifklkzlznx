package com.waylays.arcanes.gametest;

import com.mojang.authlib.GameProfile;
import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.arithmancy.ArithmancyScene;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.arithmancy.ArithmancySpell;
import com.waylays.arcanes.spells.arithmancy.EuclidSpell;
import com.waylays.arcanes.spells.arithmancy.InfinitySpell;
import com.waylays.arcanes.spells.arithmancy.Operator;
import com.waylays.arcanes.spells.arithmancy.SingularitySpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.UUID;

/**
 * Server-side checks run by CI for Arithmancy: three spells, all of the school; the operator changes only with the codex;
 * the singularity strikes what is round it, and each operator makes what it should of it (three, seven, one strong);
 * the barrier takes a foe's blows for whom it shelters, each blow of the same kind costing it less, and breaks when worn
 * out; Infinity strikes one impact after another then discharges, and its operators change that. Pigs stand in for foes.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class ArithmancyGameTests {
    private ArithmancyGameTests() {}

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

    private static ArithmancySpell spell(DeferredHolder<AbstractSpell, AbstractSpell> h) {
        return (ArithmancySpell) h.get();
    }

    private static int scenes(GameTestHelper helper, Vec3 at, double r) {
        return helper.getLevel().getEntitiesOfClass(ArithmancyScene.class, new AABB(at, at).inflate(r)).size();
    }

    private static void done(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void arithmancyHasThreeSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            AbstractSpell s = SpellRegistry.getSpell(entry.getId());
            if (s.getSchoolType() == ModSchools.ARITHMANCY.get()) {
                helper.assertTrue(s instanceof ArithmancySpell, entry.getId() + " is of the school but not an arithmancy spell");
                count++;
            }
        }
        helper.assertTrue(count == 3, "expected 3 Arithmancy spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void arithmancyOperatorNeedsItsCodex(GameTestHelper helper) {
        ServerPlayer p = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "arithmancy_tester"));
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.assertTrue(Operator.active(p) == Operator.NONE, "without the codex its spells were cast with an operator");
        Operator.choose(p, Operator.DIV);
        helper.assertTrue(Operator.chosen(p) == Operator.MUL, "the operator was changed without the codex");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.ARITHMANCY_CODEX.get()));
        helper.assertTrue(Operator.active(p) == Operator.MUL, "with the codex its spells were not multiplied at first");
        Operator.choose(p, Operator.DIV);
        helper.assertTrue(Operator.active(p) == Operator.DIV, "the codex did not let the operator change");
        Operator.choose(p, Operator.MUL);
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "arithmancy_singularity", timeoutTicks = 60)
    public static void singularityStrikesAndOperatorsShapeIt(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 6.5);
        SingularitySpell.cast(helper.getLevel(), w, spell(ModSpells.SINGULARITY), p.position(), new Vec3(0, 0, 1), 3, 3, Operator.NONE);
        Vec3 far = helper.absoluteVec(new Vec3(6.5, 2, 6.5)).add(0, 40, 0);
        SingularitySpell.cast(helper.getLevel(), w, spell(ModSpells.SINGULARITY), far, new Vec3(0, 0, 1), 3, 3, Operator.MUL);
        helper.assertTrue(scenes(helper, far, 8) == 3, "multiplied, it did not make three singularities");
        Vec3 far2 = far.add(0, 30, 0);
        SingularitySpell.cast(helper.getLevel(), w, spell(ModSpells.SINGULARITY), far2, new Vec3(0, 0, 1), 3, 3, Operator.DIV);
        helper.assertTrue(scenes(helper, far2, 8) == 7, "divided, it did not make seven small ones");
        helper.runAfterDelay(ArithmancyScene.SING_RELEASE + 2, () -> {
            helper.assertTrue(hurt(p), "the singularity's wave did not strike the pig");
            helper.assertTrue(!hurt(w), "the singularity struck its caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "arithmancy_barrier", timeoutTicks = 40)
    public static void euclidBarrierTakesBlowsAndAdapts(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Pig foe = pig(helper, 7.5, 4.5);
        EuclidSpell.cast(helper.getLevel(), w, spell(ModSpells.EUCLID_THEOREM), 20, 200, Operator.NONE);
        helper.runAfterDelay(2, () -> {
            ArithmancyScene b = ArithmancyScene.shelterOf(w);
            helper.assertTrue(b != null, "no barrier shelters its caster");
            float before = w.getHealth();
            w.hurt(helper.getLevel().damageSources().mobAttack(foe), 5);
            float first = 1 - b.health();
            w.hurt(helper.getLevel().damageSources().mobAttack(foe), 5);
            float second = 1 - b.health() - first;
            helper.assertTrue(w.getHealth() == before, "the barrier let the foe's blows through");
            helper.assertTrue(first > 0 && second > 0 && second < first, "the barrier did not adapt (" + first + " then " + second + ")");
            for (int i = 0; i < 12; i++) {
                w.hurt(helper.getLevel().damageSources().mobAttack(foe), 8);
            }
            helper.assertTrue(b.isRemoved(), "the worn-out barrier did not break");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "arithmancy_infinity", timeoutTicks = 160)
    public static void infinityStrikesThenDischarges(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Pig p = pig(helper, 6.5, 6.5);
        ArithmancyScene s = InfinitySpell.cast(helper.getLevel(), w, spell(ModSpells.INFINITY), p.position(), 5, 2, 4, Operator.NONE);
        ArithmancyScene root = InfinitySpell.cast(helper.getLevel(), w, spell(ModSpells.INFINITY), p.position().add(0, 60, 0), 5, 2, 4, Operator.ROOT);
        ArithmancyScene div = InfinitySpell.cast(helper.getLevel(), w, spell(ModSpells.INFINITY), p.position().add(0, 90, 0), 5, 2, 4, Operator.DIV);
        helper.assertTrue(root.count() == 0 && root.discharge() > s.discharge(), "rooted, it was not one stronger discharge");
        helper.assertTrue(div.discharge() == 0 && div.spread() > s.spread(), "divided, it did not spread wider without a discharge");
        helper.runAfterDelay(s.dischargeTime() + 2, () -> {
            helper.assertTrue(s.strikes() > 0, "Infinity struck nothing");
            helper.assertTrue(hurt(p), "Infinity's discharge did not strike the pig at its heart");
            helper.assertTrue(!hurt(w), "Infinity struck its caster");
            done(helper);
        });
    }
}
