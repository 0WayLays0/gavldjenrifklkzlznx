package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.steam.ArmForm;
import com.waylays.arcanes.entity.steam.SteamScene;
import com.waylays.arcanes.entity.steam.Stilts;
import com.waylays.arcanes.registry.ModBlocks;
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
import net.minecraft.core.BlockPos;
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
 * into each of its four hands, and fires once it has been armed, sheds light and breaks its lantern on someone, seizes and
 * throws (unless the one it holds finds the keys that open it), or blows back without a scratch, then folds away and leaves
 * nothing behind; the shield stops what comes from the front and nothing from behind, then looses its saws; pylons strike
 * whoever is near them; the harness strikes by itself on a creature's back and winds up,
 * and at a command pushes, seizes, throws, lifts its bearer and sets them down; one who cogwalks does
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

    /** {@code w}, their eyes on the middle of {@code foe}. */
    private static void aim(LivingEntity w, LivingEntity foe) {
        Vec3 to = foe.getBoundingBox().getCenter().subtract(w.getEyePosition());
        look(w, (float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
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

    /** The Eclipse Frame's arms: a palm strikes the first in its line, both throw it back, a missile finds whoever is marked, the shield lets nothing by. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, batch = "eclipse_arms", timeoutTicks = 260, skyAccess = true)
    public static void eclipseFrameFights(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        w.setNoAi(true);
        IronGolem golem = golem(helper, 4.5, 6.5);
        // Well away from the golem: what both palms let go bursts round it
        Pig marked = pig(helper, .8, 1.5);
        aim(w, golem);
        var worn = com.waylays.arcanes.entity.eclipse.EclipseScene.wear(helper.getLevel(), w, 4000);
        worn.hasten();
        float[] health = new float[2];
        helper.runAtTickTime(25, () -> {
            aim(w, golem);
            health[0] = golem.getHealth();
            worn.shoot();
            helper.assertTrue(golem.getHealth() < health[0], "a palm fired and struck no one");
            helper.assertTrue(worn.energy() <= 100 && !hurt(marked), "its shot struck beside its line");
            worn.fill(true);
            helper.assertTrue(worn.filling(), "its palms do not fill");
        });
        helper.runAtTickTime(58, () -> {
            aim(w, golem);
            health[1] = golem.getHealth();
            worn.fill(false);
            helper.assertTrue(health[1] - golem.getHealth() > health[0] - health[1], "both palms, full, struck no harder than one");
            worn.salvo(new int[]{marked.getId()});
            helper.assertTrue(worn.ammo() < com.waylays.arcanes.entity.eclipse.EclipseScene.MISSILES, "no missile left");
        });
        helper.runAtTickTime(130, () -> {
            helper.assertTrue(!marked.isAlive() || hurt(marked), "no missile found the one it was sent to");
            worn.shield();
            helper.assertTrue(worn.shielded(), "the shield does not rise");
            float before = w.getHealth();
            w.hurt(helper.getLevel().damageSources().generic(), 5);
            helper.assertTrue(w.getHealth() == before, "a blow went through the shield");
            golem.setHealth(golem.getMaxHealth());
            aim(w, golem);
            worn.sun();
        });
        helper.runAtTickTime(200, () -> {
            helper.assertTrue(golem.getHealth() < golem.getMaxHealth(), "the sun burned no one");
            helper.assertTrue(worn.sun(0) < 0, "the sun does not shut");
            worn.discard();
            helper.succeed();
        });
    }

    /** The Eclipse Frame flies on what its sun holds, heats as it is driven, and fills and cools again on the ground. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, batch = "eclipse_flight", timeoutTicks = 160, skyAccess = true)
    public static void eclipseFrameFliesOnItsEnergy(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        var worn = com.waylays.arcanes.entity.eclipse.EclipseScene.wear(helper.getLevel(), w, 4000);
        worn.fly(true);
        helper.assertTrue(!worn.flying(), "it flew before it was whole");
        worn.hasten();
        helper.runAtTickTime(30, () -> {
            w.setPos(w.getX(), w.getY() + 3, w.getZ());
            w.setOnGround(false);
            worn.fly(true);
            worn.boost(true);
            helper.assertTrue(worn.flying() && worn.boosting(), "it does not fly, or cannot be driven");
        });
        float[] low = new float[1];
        helper.runAtTickTime(60, () -> {
            helper.assertTrue(worn.energy() < 99 && worn.heat() > 8, "flying costs nothing: energy " + worn.energy() + ", heat " + worn.heat());
            worn.fly(false);
            helper.assertTrue(!worn.flying() && !worn.boosting(), "it did not let go");
            low[0] = worn.energy();
        });
        helper.runAtTickTime(100, () -> {
            helper.assertTrue(worn.energy() > low[0] && worn.heat() < 8, "it neither fills nor cools: energy " + worn.energy() + ", heat " + worn.heat());
            float before = worn.plates();
            float left = worn.struck(10);
            helper.assertTrue(left < 10 && left > 6, "its plates do not take their part of a blow: " + left);
            helper.assertTrue(before == 100, "its plates were worn already");
            worn.discard();
            helper.succeed();
        });
    }

    /** The Eclipse Frame roots its bearer while it comes, armours them once whole, takes their falls, and gives all of it back. */
    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, batch = "eclipse_frame", timeoutTicks = 220, skyAccess = true)
    public static void eclipseFrameIsPutOnAndTakenOff(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        var armour = net.minecraft.world.entity.ai.attributes.Attributes.ARMOR;
        double bare = w.getAttributeValue(armour);
        int from = 20;
        helper.runAtTickTime(from, () -> com.waylays.arcanes.entity.eclipse.EclipseScene.wear(helper.getLevel(), w, 4000));
        helper.runAtTickTime(from + 40, () -> {
            var worn = com.waylays.arcanes.entity.eclipse.EclipseScene.worn(w);
            helper.assertTrue(worn != null && !worn.whole(), "the frame is not being put on");
            helper.assertTrue(w.getAttributeValue(armour) == bare, "it armours its bearer before it is whole");
        });
        helper.runAtTickTime(from + com.waylays.arcanes.entity.eclipse.EclipseTimes.WHOLE + 4, () -> {
            var worn = com.waylays.arcanes.entity.eclipse.EclipseScene.worn(w);
            helper.assertTrue(worn != null && worn.whole(), "the frame is not whole in time");
            helper.assertTrue(w.getAttributeValue(armour) >= bare + 15.9, "it does not armour its bearer: " + w.getAttributeValue(armour));
            float health = w.getHealth();
            w.hurt(helper.getLevel().damageSources().fall(), 6);
            helper.assertTrue(w.getHealth() == health, "a fall hurt its bearer");
            worn.dismiss();
        });
        helper.runAtTickTime(from + com.waylays.arcanes.entity.eclipse.EclipseTimes.WHOLE + 8 + com.waylays.arcanes.entity.eclipse.EclipseTimes.OFF, () -> {
            helper.assertTrue(com.waylays.arcanes.entity.eclipse.EclipseScene.worn(w) == null, "the frame did not come off");
            helper.assertTrue(w.getAttributeValue(armour) == bare, "its armour stayed on its bearer");
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true)
    public static void steamHasSevenSpells(GameTestHelper helper) {
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            if (SpellRegistry.getSpell(entry.getId()).getSchoolType() == ModSchools.STEAM.get()) {
                count++;
            }
        }
        helper.assertTrue(count == 7, "expected 7 Arcane Steampunk spells, found " + count);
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
            aim(w, foe);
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
        // As a creature it would raise its eyes again at once, and the cannon takes its time
        w.setNoAi(true);
        Pig p = pig(helper, 4.5, 4.5), behind = pig(helper, 4.5, 5.6), aside = pig(helper, 7.5, 5.5);
        helper.runAtTickTime(20 + SteamScene.ARM_TURNING + 2 + SteamScene.CANNON_CHARGE / 2, () -> helper.assertTrue(!hurt(p), "the cannon fired before it was armed"));
        use(helper, ArmForm.CANNON, w, p, SteamScene.CANNON_CHARGE + 3, arm -> {
            helper.assertTrue(!arm.charging() && arm.readyIn(ArmForm.CANNON) > 200, "the cannon does not cool: " + arm.readyIn(ArmForm.CANNON));
            helper.assertTrue(!arm.act(), "it was armed again while it cooled");
            helper.assertTrue(hurt(p), "the laser missed the pig");
            helper.assertTrue(p.getRemainingFireTicks() > 0 || !p.isAlive(), "the laser did not set the pig alight");
            helper.assertTrue(hurt(behind), "the laser stopped at the first pig");
            helper.assertTrue(!hurt(aside), "the laser burned one who was not in its way");
            helper.assertTrue(!hurt(w), "the laser burned its own shooter");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_lamp", timeoutTicks = 100)
    public static void lampShedsLightThenBurnsWhoeverItIsBrokenOn(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        Pig p = pig(helper, 4.5, 6.8), behind = pig(helper, 4.5, 1.5);
        int[] lit = new int[1];
        helper.runAtTickTime(20 + SteamScene.ARM_TURNING + 1, () -> lit[0] = lights(helper, w));
        use(helper, ArmForm.LAMP, w, p, SteamScene.LAMP_SWING + 4, arm -> {
            helper.assertTrue(lit[0] == 1, "the lamp shed " + lit[0] + " lights");
            helper.assertTrue(hurt(p) && (p.getRemainingFireTicks() > 0 || !p.isAlive()), "the lamp did not set the pig alight");
            helper.assertTrue(!hurt(behind), "the lamp burned one behind its bearer");
            helper.assertTrue(!arm.alight() && lights(helper, w) == 0, "the broken lamp still sheds its light");
            helper.assertTrue(!arm.act(), "a broken lamp was used");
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

    /** How many blocks of the lamp's light there are about {@code e}. */
    private static int lights(GameTestHelper helper, LivingEntity e) {
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(e.blockPosition().offset(-3, -2, -3), e.blockPosition().offset(3, 4, 3))) {
            n += helper.getLevel().getBlockState(pos).is(ModBlocks.LAMPLIGHT.get()) ? 1 : 0;
        }
        return n;
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_escape", timeoutTicks = 140)
    public static void theRightKeysOpenTheClaw(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 6.5);
        use(helper, ArmForm.PINCER, w, g, 10, arm -> {
            helper.assertTrue(arm.target() == g && arm.found() == 0, "the claw holds no one");
            helper.assertTrue(!arm.struggle(w, arm.key(0)), "one who is not in the claw worked at it");
            arm.struggle(g, arm.key(0));
            helper.assertTrue(arm.found() == 1, "the right key was not taken");
            arm.struggle(g, arm.key(1) + 1 & 3);
            helper.assertTrue(arm.found() == 0, "a wrong key cost nothing");
            boolean free = false;
            for (int i = 0; i < SteamScene.ESCAPE_KEYS; i++) {
                helper.assertTrue(!free, "the claw opened too soon");
                free = arm.struggle(g, arm.key(i));
            }
            helper.assertTrue(free && arm.target() == null, "all the keys found, the claw still holds");
            helper.assertTrue(!arm.act(), "the claw closed again at once");
            done(helper);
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
            helper.assertTrue(!hurt(p), "the spring hurt the pig");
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
    public static void pylonsStrikeWhoeverIsNear(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, .8, .8);
        IronGolem in = golem(helper, 4.5, 4);
        Vec3[] at = {new Vec3(1.5, 2, 1.8), new Vec3(7.5, 2, 1.8), new Vec3(4.5, 2, 7.8)};
        SteamScene[] s = new SteamScene[1];
        for (int i = 0; i < 3; i++) {
            Vec3 spot = helper.absoluteVec(at[i]);
            helper.runAtTickTime(2 + i * 5, () -> s[0] = RunicCircuitSpell.plant(helper.getLevel(), w, ModSpells.RUNIC_CIRCUIT.get(), 1, spot, 2));
        }
        helper.runAtTickTime(14, () -> helper.assertTrue(s[0] != null && s[0].pylons().size() == 3, "there are not three pylons in one circuit"));
        helper.runAtTickTime(50, () -> {
            helper.assertTrue(hurt(in), "no pylon struck the golem");
            for (int i = 0; i < 3; i++) {
                helper.assertTrue(s[0].sinceStrike(i, 0) < 60 && s[0].struckBy(i).length == 1 && s[0].struckBy(i)[0] == in.getId(), "pylon " + i + " did not strike the golem, or struck another");
            }
            helper.assertTrue(!hurt(w), "a pylon struck its own caster");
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

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_command", timeoutTicks = 160)
    public static void harnessPushesSeizesAndThrows(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 7.5);
        SteamScene s = GearwrightHarnessSpell.wear(helper.getLevel(), w, ModSpells.GEARWRIGHTS_HARNESS.get(), 1, 4);
        helper.runAtTickTime(4, () -> helper.assertTrue(!s.push() && !s.grab() && !s.lift(), "the harness obeyed before it had unfolded"));
        helper.runAtTickTime(24, () -> {
            aim(w, g);
            helper.assertTrue(s.push(), "the harness did not push");
            helper.assertTrue(hurt(g) && g.getDeltaMovement().z > .3, "the golem was not pushed away: " + g.getDeltaMovement());
        });
        helper.runAtTickTime(50, () -> {
            g.setDeltaMovement(Vec3.ZERO);
            g.moveTo(helper.absoluteVec(new Vec3(4.5, 2, 7.5)));
            aim(w, g);
            helper.assertTrue(s.grab() && s.target() == g && s.found() == 0, "the harness did not seize the golem");
            helper.assertTrue(SteamScene.holding(g) == s, "the golem does not know what holds it");
        });
        helper.runAtTickTime(70, () -> {
            helper.assertTrue(s.target() == g && g.distanceTo(w) < 6.5, "the golem was not kept close: " + g.distanceTo(w));
            helper.assertTrue(s.push() && s.target() == null, "what it held was not thrown");
            helper.assertTrue(g.getDeltaMovement().length() > .8, "the golem was hardly thrown: " + g.getDeltaMovement());
            s.stow();
            helper.assertTrue(!s.push(), "it pushed as it was put away");
        });
        helper.runAtTickTime(90, () -> {
            helper.assertTrue(s.isRemoved(), "the harness was not put away");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "steam_stilts", timeoutTicks = 200)
    public static void harnessLiftsItsBearerAndSetsThemDown(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 4.5);
        double[] ground = new double[1];
        SteamScene s = GearwrightHarnessSpell.wear(helper.getLevel(), w, ModSpells.GEARWRIGHTS_HARNESS.get(), 1, 4);
        helper.runAtTickTime(24, () -> {
            ground[0] = w.getY();
            helper.assertTrue(s.lift() && s.lifted(), "the harness did not lift its bearer");
            s.read();
        });
        helper.runAtTickTime(90, () -> {
            helper.assertTrue(Math.abs(w.getY() - ground[0] - Stilts.HEIGHT) < .7, "they are held " + (w.getY() - ground[0]) + " above the ground");
            helper.assertTrue(s.reading() && s.reading(0) == 1, "its tome is not open");
            // Told to go ahead where they look, up: they rise
            w.setXRot(-60);
            Vec3 v = Stilts.velocity(w, Vec3.ZERO, 1, 0, false, false);
            helper.assertTrue(v != null && v.y > .05, "looking up, they do not rise: " + v);
            helper.assertTrue(s.lift() && !s.lifted(), "the harness did not set its bearer down");
        });
        helper.runAtTickTime(140, () -> {
            helper.assertTrue(w.getY() < ground[0] + .2, "they are still " + (w.getY() - ground[0]) + " above the ground");
            helper.assertTrue(w.getHealth() == w.getMaxHealth(), "they were hurt as they came down");
            s.stow();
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
