package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.nightmare.Dreamt;
import com.waylays.arcanes.entity.nightmare.NightmareScene;
import com.waylays.arcanes.entity.nightmare.NightmareScene.Kind;
import com.waylays.arcanes.entity.nightmare.SketchForm;
import com.waylays.arcanes.registry.ModBlocks;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Server-side checks run by CI for Nightmare: nine spells, all of the school, and that each does its work and leaves nothing behind. */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class NightmareGameTests {
    private NightmareGameTests() {}

    /** Looks along +Z, level. */
    private static Witch caster(GameTestHelper helper, double x, double z) {
        Witch w = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(x, 2, z));
        w.setNoAi(true);
        w.setYRot(0);
        w.setYHeadRot(0);
        w.yBodyRot = 0;
        w.setXRot(0);
        return w;
    }

    private static Pig pig(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(x, 2, z));
    }

    private static IronGolem golem(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(x, 2, z));
    }

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    private static void done(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void nightmareHasNineSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == ModSchools.NIGHTMARE.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 9, "expected 9 Nightmare spells, found " + count);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "nightmare_fangs", timeoutTicks = 120)
    public static void fangsSlashThenSweep(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        IronGolem before = golem(helper, 4.5, 6.8), behind = golem(helper, 4.5, 2.0);
        NightmareScene.fangs(helper.getLevel(), w, ModSpells.CRIMSON_FANG_DANCE.get(), 1, 6);
        helper.runAfterDelay(NightmareScene.SLASH_FIRST + 3, () -> {
            helper.assertTrue(hurt(before), "the first slash struck no one before them");
            helper.assertTrue(!hurt(behind), "the first slash struck behind them");
        });
        helper.runAfterDelay(NightmareScene.SWEEP + 3, () -> {
            helper.assertTrue(hurt(behind), "neither slashes nor scythe went round");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(NightmareScene.class, w.getBoundingBox().inflate(3)).stream().anyMatch(f -> f.more().getList("field", 10).size() == 3 * NightmareScene.SLASHES), "the slashes planted no field of battle");
            helper.assertTrue(before.hasEffect(MobEffects.WITHER) || behind.hasEffect(MobEffects.WITHER), "the scythe did not sweep");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "nightmare_naught", timeoutTicks = 260)
    public static void nothingnessSwallowsGrowsAndBursts(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, .8);
        IronGolem golem = golem(helper, 4.5, 6);
        NightmareScene s = NightmareScene.naught(helper.getLevel(), w, ModSpells.DEVOURING_NOTHINGNESS.get(), 1, 5);
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(s.acts() > 0 && s.size() > 3, "it did not open (size " + s.size() + ")");
            helper.assertTrue(golem.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "it does not slow who is in it");
            Vec3 at = s.position().add(0, 1, 0);
            Arrow arrow = new Arrow(helper.getLevel(), at.x, at.y, at.z, new ItemStack(Items.ARROW), null);
            helper.getLevel().addFreshEntity(arrow);
            float full = s.full();
            helper.runAfterDelay(3, () -> {
                helper.assertTrue(arrow.isRemoved() && s.full() >= full + 1, "an arrow in it was not swallowed");
                float health = golem.getHealth();
                helper.runAfterDelay(NightmareScene.NAUGHT_OPEN + 20, () -> {
                    helper.assertTrue(golem.getHealth() < health - 2, "it did not burst");
                    done(helper);
                });
            });
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "nightmare_abyss", timeoutTicks = 160)
    public static void abyssStunsWhoFallsInItThenLetsGo(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1);
        IronGolem golem = golem(helper, 4.5, 5.5);
        w.setXRot(35);
        NightmareScene s = NightmareScene.abyss(helper.getLevel(), w, ModSpells.ABYSS_OF_A_THOUSAND_SHADOWS.get(), 1, 6);
        helper.runAfterDelay(35, () -> {
            helper.assertTrue(golem.hasEffect(ModEffects.STUNNED) && s.falling(golem, 0) > 0, "on the pit, the golem does not fall");
            helper.assertTrue(golem.getAttributeValue(Attributes.MOVEMENT_SPEED) < .01, "stunned, it still walks");
            helper.assertTrue(hurt(golem), "its fall does not hurt");
        });
        // Its fall over, a respite; gathered under it, it falls again at once
        helper.runAfterDelay(NightmareScene.FALL + 28, () -> {
            helper.assertTrue(!golem.hasEffect(ModEffects.STUNNED) && s.falling(golem, 0) < 0, "it is never let go");
            s.narrow(w);
            helper.runAfterDelay(4, () -> {
                helper.assertTrue(golem.hasEffect(ModEffects.STUNNED), "gathered under it, the pit does not take it");
                s.discard();
                helper.assertTrue(!golem.hasEffect(ModEffects.STUNNED), "gone, it still holds it");
                done(helper);
            });
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "nightmare_requiem", timeoutTicks = 320)
    public static void requiemWeakensMoreAndMore(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 2);
        IronGolem golem = golem(helper, 4.5, 5.5);
        NightmareScene.requiem(helper.getLevel(), w, ModSpells.REQUIEM_OF_THE_DEPARTED.get(), 1, 6);
        helper.runAfterDelay(20, () -> {
            var weak = golem.getEffect(MobEffects.WEAKNESS);
            helper.assertTrue(weak != null && weak.getAmplifier() == 0, "it does not weaken, or too much at once");
        });
        helper.runAfterDelay(200, () -> {
            var weak = golem.getEffect(MobEffects.WEAKNESS);
            helper.assertTrue(weak != null && weak.getAmplifier() >= 2, "staying in it did not weaken more");
        });
        helper.runAfterDelay(NightmareScene.REQUIEM_LIFE + 6, () -> {
            helper.assertTrue(hurt(golem), "no bell was felt");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "nightmare_despair", timeoutTicks = 100)
    public static void despairTakesTheHeart(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 2);
        Pig pig = pig(helper, 4.5, 6);
        NightmareScene.despair(helper.getLevel(), w, ModSpells.EMBRACE_OF_DESPAIR.get(), 1, 6);
        helper.runAfterDelay(NightmareScene.DESPAIR_SPREADS + 4, () -> {
            helper.assertTrue(pig.hasEffect(MobEffects.WEAKNESS) && pig.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "the wave took nothing from the pig");
            helper.assertTrue(!hurt(pig), "despair wounds no one");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "nightmare_sketch", timeoutTicks = 200)
    public static void sketchesStrikeStandAndFade(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1);
        IronGolem golem = golem(helper, 4.5, 7.5);
        AbstractSpell spell = ModSpells.SKETCH_OF_THE_IMPOSSIBLE.get();
        NightmareScene.sketch(helper.getLevel(), w, spell, 1, 6, SketchForm.SWORD);
        helper.runAfterDelay(50, () -> {
            helper.assertTrue(hurt(golem), "the drawn swords struck no one");
            NightmareScene wall = NightmareScene.sketch(helper.getLevel(), w, spell, 1, 6, SketchForm.WALL);
            helper.runAfterDelay(30, () -> {
                long n = BlockPos.betweenClosedStream(w.getBoundingBox().inflate(8)).filter(p -> helper.getLevel().getBlockState(p).is(ModBlocks.SKETCH.get())).count();
                helper.assertTrue(n >= 20, "the drawn wall has only " + n + " blocks");
                wall.discard();
                n = BlockPos.betweenClosedStream(w.getBoundingBox().inflate(8)).filter(p -> helper.getLevel().getBlockState(p).is(ModBlocks.SKETCH.get())).count();
                helper.assertTrue(n == 0, "the wall gone, " + n + " of its blocks stayed");
                NightmareScene shield = NightmareScene.sketch(helper.getLevel(), w, spell, 1, 6, SketchForm.SHIELD);
                helper.runAfterDelay(NightmareScene.SKETCH_DRAWN + 2, () -> {
                    float health = w.getHealth();
                    w.hurt(helper.getLevel().damageSources().mobAttack(golem), 6);
                    helper.assertTrue(w.getHealth() == health && shield.full() > 0, "the drawn shield stopped nothing");
                    done(helper);
                });
            });
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "nightmare_eyes", timeoutTicks = 160)
    public static void dreamsFadeAndEyesFindAndLearn(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        Pig pig = pig(helper, 4.5, 6.5);
        helper.assertTrue(NightmareScene.believes(pig, 0) > NightmareScene.believes(pig, 200), "one never sees through a dream");
        NightmareScene dream = NightmareScene.dream(helper.getLevel(), w, ModSpells.ONEIRIC_WORLD.get(), 1, 4, Dreamt.MAZE);
        BlockPos chest = new BlockPos(1, 2, 1);
        helper.setBlock(chest, net.minecraft.world.level.block.Blocks.CHEST);
        NightmareScene eyes = NightmareScene.gaze(helper.getLevel(), w, ModSpells.ALL_SEEING_GAZE.get(), 1, 4);
        NightmareScene seer = NightmareScene.sentence(helper.getLevel(), w, ModSpells.THOUSAND_GAZES.get(), 1, 4, pig);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(!hurt(pig) && dream.isAlive(), "a dream wounds no one");
            helper.assertTrue(eyes.acts() > 20 && eyes.size() > 12, "no more eyes open");
            boolean found = java.util.Arrays.stream(eyes.more().getLongArray("at")).anyMatch(p -> p == helper.absolutePos(chest).asLong());
            helper.assertTrue(found, "the eyes did not find the chest");
            helper.assertTrue(NightmareScene.of(w, Kind.SENTENCE) == seer && seer.full() > .1f && seer.insight() > 1, "the gazes learn nothing");
            helper.setBlock(chest, net.minecraft.world.level.block.Blocks.AIR);
            done(helper);
        });
    }
}
