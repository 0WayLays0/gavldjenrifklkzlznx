package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.steam.ArmForm;
import com.waylays.arcanes.entity.steam.SteamScene;
import com.waylays.arcanes.registry.ModEffects;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.steam.ArcaneProsthesisSpell;
import com.waylays.arcanes.spells.steam.ClockworkAegisSpell;
import com.waylays.arcanes.spells.steam.CogwalkSpell;
import com.waylays.arcanes.spells.steam.GearwrightHarnessSpell;
import com.waylays.arcanes.spells.steam.GreatMachineSpell;
import com.waylays.arcanes.spells.steam.RunicCircuitSpell;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for Arcane Steampunk: six spells, all of the school; the arm strengthens its bearer, turns
 * into each of its four hands, and burns, cuts, seizes and throws, or blows back with it, then folds away and leaves
 * nothing behind; the shield stops what comes from the front and nothing from behind, then looses its saws; three pylons
 * close into a circuit that strikes whoever is within; the harness strikes by itself and winds up; one who cogwalks does
 * not fall; the great machine rises, grinds, and blows apart. Pigs and golems stand in for foes.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class SteamGameTests {
    private SteamGameTests() {}

    /** Looks along +Z, level. */
    private static Witch caster(GameTestHelper helper, double x, double z) {
        Witch w = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(x, 2, z));
        look(w, 0);
        return w;
    }

    private static void look(LivingEntity e, float pitch) {
        e.setYRot(0);
        e.setYHeadRot(0);
        e.yBodyRot = 0;
        e.setXRot(pitch);
    }

    private static Pig pig(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(x, 2, z));
    }

    /** One who takes a good many blows. */
    private static IronGolem golem(GameTestHelper helper, double x, double z) {
        return helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new Vec3(x, 2, z));
    }

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void steamHasSixSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == ModSchools.STEAM.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 6, "expected 6 Arcane Steampunk spells, found " + count);
        helper.succeed();
    }

    /** The arm on, turned into {@code form}, and used once, {@code foe} before it; then {@code then}, {@code after} ticks later. */
    private static void use(GameTestHelper helper, ArmForm form, Witch w, LivingEntity foe, int after, java.util.function.Consumer<SteamScene> then) {
        SteamScene arm = ArcaneProsthesisSpell.attach(helper.getLevel(), w, ModSpells.ARCANE_PROSTHESIS.get(), 1, 6);
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(SteamScene.armOf(w) == arm, "the caster has no arm");
            helper.assertTrue(!arm.act(), "a plain hand did something");
            arm.turnInto(form);
            helper.assertTrue(arm.form() == form, "the hand did not turn into a " + form.id());
            helper.assertTrue(!arm.act(), "it was used before it had finished turning");
        });
        helper.runAtTickTime(20 + SteamScene.ARM_TURNING + 2, () -> {
            // At what of it is before the hand
            Vec3 to = foe.getBoundingBox().getCenter().subtract(w.getEyePosition());
            look(w, (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
            helper.assertTrue(arm.act(), "the " + form.id() + " did nothing");
            helper.assertTrue(!arm.act(), "it was used twice at once");
        });
        helper.runAtTickTime(20 + SteamScene.ARM_TURNING + 2 + after, () -> then.accept(arm));
    }

    private static void done(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_cannon", timeoutTicks = 100)
    public static void cannonBurnsAllInItsLine(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        Pig p = pig(helper, 4.5, 4.5), behind = pig(helper, 4.5, 5.6), aside = pig(helper, 7.5, 5.5);
        use(helper, ArmForm.CANNON, w, p, 2, arm -> {
            helper.assertTrue(hurt(p), "the laser missed the pig");
            helper.assertTrue(p.getRemainingFireTicks() > 0 || !p.isAlive(), "the laser did not set the pig alight");
            helper.assertTrue(hurt(behind), "the laser stopped at the first pig");
            helper.assertTrue(!hurt(aside), "the laser burned one who was not in its way");
            helper.assertTrue(!hurt(w), "the laser burned its own shooter");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_blade", timeoutTicks = 100)
    public static void bladeCutsBeforeItOnly(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Pig p = pig(helper, 4.5, 6.8), behind = pig(helper, 4.5, 1.5);
        use(helper, ArmForm.BLADE, w, p, 2, arm -> {
            helper.assertTrue(hurt(p), "the blade missed the pig");
            helper.assertTrue(!hurt(behind), "the blade cut behind its bearer");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_pincer", timeoutTicks = 140)
    public static void pincerSeizesThenThrows(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 6.5);
        use(helper, ArmForm.PINCER, w, g, 15, arm -> {
            helper.assertTrue(arm.target() == g, "the claw holds no one");
            helper.assertTrue(g.distanceTo(w) < 4.6f, "the golem was not hauled in: " + g.distanceTo(w));
            look(w, 0);
            helper.runAfterDelay(8, () -> {
                helper.assertTrue(arm.act(), "the claw did not throw");
                helper.assertTrue(arm.target() == null, "the claw still holds the golem");
                helper.assertTrue(g.getDeltaMovement().z > .5, "the golem was not thrown: " + g.getDeltaMovement());
                helper.assertTrue(hurt(g), "being seized and thrown did not hurt the golem");
                done(helper);
            });
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_spring", timeoutTicks = 100)
    public static void springBlowsBack(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        Pig p = pig(helper, 4.5, 4);
        double z = p.getZ();
        use(helper, ArmForm.SPRING, w, p, 4, arm -> {
            helper.assertTrue(!p.isAlive() || p.getZ() > z + 1, "the pig was not blown back: " + (p.getZ() - z));
            helper.assertTrue(hurt(p), "the spring did not hurt the pig");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_arm", timeoutTicks = 80)
    public static void armStrengthensThenFoldsAway(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        IronGolem g = golem(helper, 4.5, 4.5);
        double before = g.getAttributeValue(Attributes.ATTACK_DAMAGE);
        SteamScene arm = ArcaneProsthesisSpell.attach(helper.getLevel(), g, ModSpells.ARCANE_PROSTHESIS.get(), 1, 6);
        helper.runAtTickTime(20, () -> {
            helper.assertTrue(g.getAttributeValue(Attributes.ATTACK_DAMAGE) >= before + 3.9, "the arm gives no strength");
            arm.fold();
            helper.assertTrue(SteamScene.armOf(g) == null, "a folded arm still counts as one");
        });
        helper.runAtTickTime(20 + SteamScene.ARM_FOLDING + 5, () -> {
            helper.assertTrue(arm.isRemoved(), "the arm did not go");
            helper.assertTrue(Math.abs(g.getAttributeValue(Attributes.ATTACK_DAMAGE) - before) < .01, "its strength stayed behind");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_aegis", timeoutTicks = 100)
    public static void aegisStopsTheFrontThenLoosesItsSaws(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 3.5);
        Pig before = pig(helper, 4.5, 7), behind = pig(helper, 4.5, .8);
        SteamScene s = ClockworkAegisSpell.raise(helper.getLevel(), w, ModSpells.CLOCKWORK_AEGIS.get(), 1, 4);
        helper.runAtTickTime(12, () -> {
            helper.assertTrue(SteamScene.aegisOf(w) == s, "the caster has no shield");
            w.hurt(helper.getLevel().damageSources().mobAttack(before), 3);
            helper.assertTrue(!hurt(w), "a blow from the front went through the shield");
            helper.assertTrue(s.wound() > 0, "the blow did not wind the shield");
            w.invulnerableTime = 0;
            w.hurt(helper.getLevel().damageSources().mobAttack(behind), 1);
            helper.assertTrue(hurt(w), "the shield stopped a blow from behind");
            s.loose();
        });
        helper.runAtTickTime(30, () -> {
            helper.assertTrue(hurt(before), "no saw struck the pig");
            helper.assertTrue(!hurt(behind), "a saw struck behind the caster");
            helper.assertTrue(s.isRemoved(), "the shield is still up");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_circuit", timeoutTicks = 120)
    public static void threePylonsCloseIntoACircuit(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, .8, .8);
        Pig in = pig(helper, 4.5, 4);
        Pig out = pig(helper, 8.3, 8.3);
        Vec3[] at = {new Vec3(1.5, 2, 1.8), new Vec3(7.5, 2, 1.8), new Vec3(4.5, 2, 7.8)};
        SteamScene[] s = new SteamScene[1];
        for (int i = 0; i < 3; i++) {
            Vec3 spot = helper.absoluteVec(at[i]);
            helper.runAtTickTime(2 + i * 5, () -> s[0] = RunicCircuitSpell.plant(helper.getLevel(), w, ModSpells.RUNIC_CIRCUIT.get(), 1, spot, 2));
        }
        helper.runAtTickTime(14, () -> helper.assertTrue(s[0] != null && s[0].pylons().size() == 3, "there are not three pylons in one circuit"));
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(hurt(in), "the closed circuit did not strike the pig within it");
            helper.assertTrue(!hurt(out), "the circuit struck a pig outside it");
            helper.assertTrue(!hurt(w), "the circuit struck its own caster");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_harness", timeoutTicks = 120)
    public static void harnessStrikesAndCatches(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        IronGolem g = golem(helper, 4.5, 7.5);
        SteamScene s = GearwrightHarnessSpell.wear(helper.getLevel(), w, ModSpells.GEARWRIGHTS_HARNESS.get(), 1, 4);
        Arrow[] shot = new Arrow[1];
        helper.runAtTickTime(30, () -> {
            shot[0] = new Arrow(EntityType.ARROW, helper.getLevel());
            shot[0].setOwner(g);
            shot[0].setPos(w.getEyePosition().add(-3.6, 0, 0));
            shot[0].setDeltaMovement(.8, 0, 0);
            helper.getLevel().addFreshEntity(shot[0]);
        });
        helper.runAtTickTime(34, () -> helper.assertTrue(shot[0].isRemoved() || shot[0].getOwner() == w, "the harness did not catch the arrow"));
        helper.runAtTickTime(80, () -> {
            helper.assertTrue(hurt(g), "the harness did not strike the golem");
            helper.assertTrue(s.wound() > .2f, "its deeds did not wind it: " + s.wound());
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_walk", timeoutTicks = 100)
    public static void cogwalkerDoesNotFall(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Pig p = pig(helper, 4.5, 4.5);
        p.setPos(p.getX(), p.getY() + 4, p.getZ());
        double y = p.getY();
        SteamScene s = CogwalkSpell.begin(helper.getLevel(), p, ModSpells.COGWALK.get(), 1);
        helper.runAtTickTime(40, () -> {
            helper.assertTrue(p.hasEffect(ModEffects.COGWALK), "the pig does not cogwalk");
            helper.assertTrue(p.getY() > y - 1.2, "the pig fell: " + (y - p.getY()));
            s.stepDown();
            helper.assertTrue(!p.hasEffect(ModEffects.COGWALK), "the pig still cogwalks");
        });
        helper.runAtTickTime(90, () -> {
            helper.assertTrue(p.getY() < y - 2, "the pig did not come down");
            helper.assertTrue(!hurt(p), "the pig fell hard");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_machine", timeoutTicks = 400)
    public static void greatMachineGrindsThenBlowsApart(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, .8, .8);
        IronGolem g = golem(helper, 6.5, 6.5);
        SteamScene s = GreatMachineSpell.raise(helper.getLevel(), w, ModSpells.GREAT_MACHINE.get(), 1, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), 3);
        float[] left = new float[1];
        helper.runAtTickTime(SteamScene.MACHINE_RISING - 2, () -> helper.assertTrue(!hurt(g), "it ground before it had risen"));
        helper.runAtTickTime(120, () -> {
            helper.assertTrue(hurt(g), "the machine did not hurt the golem");
            helper.assertTrue(!hurt(w), "the machine hurt its own maker");
        });
        helper.runAtTickTime(GreatMachineSpell.duration(1) - 4, () -> {
            // Its rams may have thrown the golem off the platform: back on it for the end
            Vec3 back = helper.absoluteVec(new Vec3(6.5, 2, 6.5));
            g.teleportTo(back.x, back.y, back.z);
            g.setDeltaMovement(Vec3.ZERO);
            left[0] = g.getHealth();
        });
        helper.runAtTickTime(GreatMachineSpell.duration(1) + 4, () -> {
            helper.assertTrue(s.isRemoved(), "the machine is still there");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(SteamScene.class, new AABB(s.position(), s.position()).inflate(20)).isEmpty(), "it left something behind");
            helper.assertTrue(!g.isAlive() || g.getHealth() < left[0], "it did not hurt the golem any further");
            done(helper);
        });
    }
}
