package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.illusion.Echoes;
import com.waylays.arcanes.entity.illusion.Figment;
import com.waylays.arcanes.entity.illusion.IllusionForms;
import com.waylays.arcanes.entity.illusion.IllusionScene;
import com.waylays.arcanes.entity.illusion.MirageForm;
import com.waylays.arcanes.entity.illusion.PhantomCry;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.illusion.BlindSpotSpell;
import com.waylays.arcanes.spells.illusion.DisguiseSpell;
import com.waylays.arcanes.spells.illusion.DoppelgangerSpell;
import com.waylays.arcanes.spells.illusion.EchoSpell;
import com.waylays.arcanes.spells.illusion.FalseRealitySpell;
import com.waylays.arcanes.spells.illusion.MasterOfIllusionsSpell;
import com.waylays.arcanes.spells.illusion.MultipleReflectionsSpell;
import com.waylays.arcanes.spells.illusion.RemoteProjectionSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-side checks run by CI for Illusion Magic: twelve spells, all of the school; each deceives those it should and no one
 * else, ends when it is seen through, and none of them hurts anyone, lays a block or moves the world. Husks, who do not
 * burn in the sun, are the ones to be fooled.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class IllusionGameTests {
    private IllusionGameTests() {}

    /** Looks along +Z, level. */
    private static Witch caster(GameTestHelper helper, double x, double z) {
        Witch w = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(x, 2, z));
        look(w, 0);
        return w;
    }

    private static void look(LivingEntity e, float yaw) {
        e.setYRot(yaw);
        e.setYHeadRot(yaw);
        e.yBodyRot = yaw;
        e.setXRot(0);
    }

    /** A husk after {@code prey}. */
    private static Husk hunter(GameTestHelper helper, double x, double z, LivingEntity prey) {
        Husk h = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(x, 2, z));
        h.setTarget(prey);
        helper.assertTrue(h.getTarget() == prey, "the husk would not go after its prey to begin with");
        return h;
    }

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    private static Vec3 at(GameTestHelper helper, double x, double z) {
        return helper.absoluteVec(new Vec3(x, 2, z));
    }

    /** Every block of the platform and over it. */
    private static List<BlockState> world(GameTestHelper helper) {
        List<BlockState> all = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(0, 0, 0, 8, 8, 8)) {
            all.add(helper.getBlockState(p));
        }
        return all;
    }

    private static void done(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void illusionHasTwelveSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == ModSchools.ILLUSION.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 12, "expected 12 Illusion spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_doppelganger", timeoutTicks = 100)
    public static void doubleDrawsFoesAndHurtsNoOne(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 2.5);
        Husk h = hunter(helper, 4.5, 6.5, w);
        Figment f = DoppelgangerSpell.stepOut(helper.getLevel(), w, ModSpells.DOPPELGANGER.get(), 1);
        helper.assertTrue(h.getTarget() == f, "the husk did not take the double for its prey");
        helper.runAtTickTime(12, () -> helper.assertTrue(f.distanceTo(w) > .8, "the double did not step out of the caster"));
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(!hurt(h), "the double hurt someone");
            h.setPos(f.position().add(1, 0, 0));
            f.hurt(helper.getLevel().damageSources().mobAttack(h), 3);
            helper.assertTrue(f.going(), "a blow did not undo it");
            helper.assertTrue(h.hasEffect(ModEffects.DISTORTED), "whoever broke it still sees straight");
            helper.assertTrue(!hurt(w), "the caster took its blow");
        });
        helper.runAtTickTime(50 + Figment.GOING + 4, () -> {
            helper.assertTrue(f.isRemoved(), "something of the double is left");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_disguise", timeoutTicks = 60)
    public static void monstersTakeAMaskForOneOfTheirs(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 2.5);
        Husk h = hunter(helper, 4.5, 6.5, w);
        IllusionScene mask = DisguiseSpell.wear(helper.getLevel(), w, ModSpells.DISGUISE.get(), 1, IllusionScene.lookOf(h));
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(mask.look().getString("id").equals("minecraft:husk"), "the mask is not that of a husk");
            helper.assertTrue(h.getTarget() == null, "the husk is still after one of its own");
            h.setTarget(w);
            helper.assertTrue(h.getTarget() == null, "the husk went after one of its own");
            h.hurt(helper.getLevel().damageSources().mobAttack(w), 1);
            h.setTarget(w);
            helper.assertTrue(h.getTarget() == w, "struck by the masked one, the husk still believes the mask");
            mask.end();
        });
        helper.runAtTickTime(6 + IllusionScene.GOING + 4, () -> {
            helper.assertTrue(IllusionForms.of(w, IllusionScene.Kind.MASK) == null && mask.isRemoved(), "the mask did not come off");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_treasure", timeoutTicks = 160)
    public static void falseTreasureDrawsThenBursts(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        List<BlockState> before = world(helper);
        Witch w = caster(helper, 7.5, 1.5);
        Pig p = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(1.5, 2, 2.5));
        IllusionScene chest = IllusionScene.mirage(helper.getLevel(), w, ModSpells.MIRAGE.get(), 1, MirageForm.TREASURE, at(helper, 5.5, 6.5), 400);
        helper.runAtTickTime(8, () -> helper.assertTrue(world(helper).equals(before), "a mirage laid a block"));
        helper.runAtTickTime(130, () -> {
            helper.assertTrue(chest.isRemoved() || chest.ending(), "the pig did not come and put its snout in the treasure (" + p.position().distanceTo(chest.position()) + " blocks off)");
            helper.assertTrue(!hurt(p), "a mirage hurt the pig");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_wall", timeoutTicks = 60)
    public static void falseWallHidesWhoIsBehindIt(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        List<BlockState> before = world(helper);
        Witch w = caster(helper, 4.5, 1.5);
        Husk behind = hunter(helper, 4.5, 7.5, w), beside = hunter(helper, 1.5, 1.5, w);
        IllusionScene.mirage(helper.getLevel(), w, ModSpells.MIRAGE.get(), 1, MirageForm.WALL, at(helper, 4.5, 4.5), 400);
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(behind.getTarget() == null, "the husk saw through the wall");
            helper.assertTrue(beside.getTarget() == w, "the wall hid the caster from one on their own side");
            helper.assertTrue(world(helper).equals(before), "a mirage laid a block");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_vanish", timeoutTicks = 60)
    public static void vanishedTillTheyStrike(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 2.5);
        Husk h = hunter(helper, 4.5, 6.5, w);
        IllusionScene.veil(helper.getLevel(), w, ModSpells.VANISHING_ACT.get(), 1, 200);
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(w.hasEffect(MobEffects.INVISIBILITY), "the caster can still be seen");
            helper.assertTrue(h.getTarget() == null, "the husk did not lose them");
            h.setTarget(w);
            helper.assertTrue(h.getTarget() == null, "the husk went after one it does not see");
            h.hurt(helper.getLevel().damageSources().mobAttack(w), 1);
            helper.assertTrue(IllusionForms.of(w, IllusionScene.Kind.VEIL) == null, "a blow did not give them away");
        });
        helper.runAtTickTime(16, () -> {
            helper.assertTrue(!w.hasEffect(MobEffects.INVISIBILITY), "given away, they are still invisible");
            h.setTarget(w);
            helper.assertTrue(h.getTarget() == w, "given away, they are still not seen");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_reality", timeoutTicks = 80)
    public static void falsePlaceMakesThemForget(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        List<BlockState> before = world(helper);
        Witch w = caster(helper, 4.5, 2.5);
        Husk h = hunter(helper, 4.5, 6.5, w);
        IllusionScene place = FalseRealitySpell.deceive(helper.getLevel(), w, ModSpells.FALSE_REALITY.get(), 1);
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(place.within(h.position()) && h.getTarget() == null, "the husk still knows whom it was after");
            helper.assertTrue(!hurt(h) && !hurt(w), "the false place hurt someone");
            helper.assertTrue(world(helper).equals(before), "the false place changed the real one");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_distortion", timeoutTicks = 60)
    public static void distortedCreaturesStrikeBeside(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 1.5);
        Husk h = hunter(helper, 4.5, 5.5, w);
        IronGolem g = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(6.5, 2, 5.5));
        IllusionScene.warp(helper.getLevel(), w, ModSpells.DISTORTION.get(), 1, at(helper, 5.5, 5.5), 7, 200);
        helper.runAtTickTime(4, () -> {
            helper.assertTrue(h.hasEffect(ModEffects.DISTORTED), "the ripple did not take the husk");
            helper.assertTrue(!w.hasEffect(ModEffects.DISTORTED), "the caster was taken by their own ripple");
            helper.assertTrue(!hurt(h) && !hurt(g), "the ripple hurt someone");
            int landed = 0;
            for (int i = 0; i < 200; i++) {
                g.invulnerableTime = 0;
                if (g.hurt(helper.getLevel().damageSources().mobAttack(h), .01f)) {
                    landed++;
                }
            }
            // 35 % of them, give or take
            helper.assertTrue(landed > 30 && landed < 115, landed + " blows of 200 landed");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_sound", timeoutTicks = 100)
    public static void creaturesGoAndSeeWhatTheyHeard(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 7.5);
        Pig p = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(1.5, 2, 1.5));
        Vec3 there = at(helper, 6.5, 5.5);
        double far = p.position().distanceTo(there);
        IllusionScene.sound(helper.getLevel(), w, ModSpells.PHANTOM_SOUND.get(), 1, PhantomCry.VOICES, there);
        helper.runAtTickTime(70, () -> {
            helper.assertTrue(p.position().distanceTo(there) < far - 2, "the pig did not go and see (" + p.position().distanceTo(there) + " blocks off)");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_blind", timeoutTicks = 60)
    public static void onlyOneDoesNotNotice(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 2.5);
        Husk h = hunter(helper, 4.5, 6.5, w), other = hunter(helper, 7.5, 6.5, w);
        IllusionScene blind = BlindSpotSpell.turnAway(helper.getLevel(), w, ModSpells.BLIND_SPOT.get(), 1, h);
        helper.runAtTickTime(6, () -> {
            h.setTarget(w);
            helper.assertTrue(h.getTarget() == null, "the husk noticed the caster");
            helper.assertTrue(other.getTarget() == w, "one who was not the target lost the caster too");
            h.hurt(helper.getLevel().damageSources().mobAttack(w), 1);
            helper.assertTrue(blind.ending(), "struck, the husk still notices nothing");
            h.setTarget(w);
            helper.assertTrue(h.getTarget() == w, "struck, the husk does not go after the caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_projection", timeoutTicks = 60)
    public static void projectionDoesAsItsCaster(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 2.5, 2.5);
        Figment f = RemoteProjectionSpell.project(helper.getLevel(), w, ModSpells.REMOTE_PROJECTION.get(), 1, at(helper, 5.5, 6.5));
        Vec3 from = f.position();
        helper.runAtTickTime(6, () -> {
            look(w, 90);
            w.setPos(w.position().add(0, 0, 1));
        });
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(Math.abs(f.getYHeadRot() - w.getYHeadRot()) < 1, "it does not look where its caster looks");
            helper.assertTrue(Math.abs(f.getZ() - from.z - 1) < .2 && Math.abs(f.getX() - from.x) < .2, "it did not take the step its caster took: " + f.position().subtract(from));
            f.hurt(helper.getLevel().damageSources().mobAttack(w), 1);
            helper.assertTrue(!f.going(), "its own caster undid it");
            f.hurt(helper.getLevel().damageSources().generic(), 1);
            helper.assertTrue(f.going(), "a blow did not undo it");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_reflections", timeoutTicks = 60)
    public static void oneBlowUndoesOneReflection(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Husk h = hunter(helper, 4.5, 7.5, w);
        List<Figment> all = MultipleReflectionsSpell.reflect(helper.getLevel(), w, ModSpells.MULTIPLE_REFLECTIONS.get(), 1);
        int n = MultipleReflectionsSpell.count(1);
        helper.assertTrue(all.size() == n && h.getTarget() instanceof Figment, "the husk still knows which one is real");
        helper.runAtTickTime(14, () -> {
            helper.assertTrue(Figment.of(w, Figment.Role.REFLECTION, 24).size() == n, "some reflections are missing");
            helper.assertTrue(all.stream().allMatch(f -> f.distanceTo(w) > .7), "they are all in one place");
            all.get(0).hurt(helper.getLevel().damageSources().mobAttack(h), 1);
            helper.assertTrue(Figment.of(w, Figment.Role.REFLECTION, 24).size() == n - 1, "a blow undid more than one, or none");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_echo", timeoutTicks = 80)
    public static void echoShowsWhatWasDone(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 1.5, 4.5);
        Vec3 from = w.position();
        // Across the platform, a step a tick
        for (int i = 0; i < 24; i++) {
            w.setPos(from.add(i * .25, 0, 0));
            Echoes.record(w);
        }
        w.setPos(at(helper, 4.5, 7.5));
        Figment f = EchoSpell.repeat(helper.getLevel(), w, ModSpells.ECHO.get(), 1);
        helper.assertTrue(f != null && f.position().distanceTo(from) < .3, "the echo does not begin where they were");
        helper.runAtTickTime(14, () -> {
            Vec3 gone = f.position().subtract(from);
            helper.assertTrue(gone.x > 1.5 && Math.abs(gone.z) < .1, "the echo does not go where they went: " + gone);
        });
        helper.runAtTickTime(24 * EchoSpell.times(1) + Figment.GOING + 12, () -> {
            helper.assertTrue(f.isRemoved(), "the echo never ends");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "illusion_master", timeoutTicks = 160)
    public static void allTogetherAndNoOneHurt(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        List<BlockState> before = world(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Husk h = hunter(helper, 4.5, 7.5, w);
        IronGolem g = helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(7.5, 2, 4.5));
        MasterOfIllusionsSpell.open(helper.getLevel(), w, ModSpells.MASTER_OF_ILLUSIONS.get(), 1);
        helper.runAtTickTime(6, () -> {
            helper.assertTrue(Figment.of(w, Figment.Role.DOUBLE, 24).size() == 5, "expected 5 doubles");
            helper.assertTrue(w.hasEffect(MobEffects.INVISIBILITY) && h.getTarget() != w, "the caster did not vanish among them");
        });
        helper.runAtTickTime(20, () -> {
            MobEffectInstance d = h.getEffect(ModEffects.DISTORTED);
            helper.assertTrue(d != null && g.hasEffect(ModEffects.DISTORTED), "those round the ring still see straight");
        });
        helper.runAtTickTime(110, () -> {
            helper.assertTrue(!hurt(h) && !hurt(g) && !hurt(w), "an illusion hurt someone");
            helper.assertTrue(world(helper).equals(before), "an illusion laid a block");
            done(helper);
        });
    }
}
