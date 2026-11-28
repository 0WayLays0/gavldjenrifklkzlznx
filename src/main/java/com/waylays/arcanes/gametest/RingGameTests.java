package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.rings.RingScene;
import com.waylays.arcanes.registry.ModItems;
import com.waylays.arcanes.registry.ModSchools;
import com.waylays.arcanes.registry.ModSpells;
import com.waylays.arcanes.spells.ElementSpell;
import io.redspace.ironsspellbooks.api.registry.SchoolRegistry;
import io.redspace.ironsspellbooks.api.registry.SpellRegistry;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.spells.SchoolType;
import io.redspace.ironsspellbooks.item.SpellBook;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * Server-side checks run by CI for the Rings: the school is there with its seven spells, its codex and its focus; a
 * thrown ring strikes the husk in its way and comes back to the hand; the volley's rings find the husk ahead; the lash
 * catches the husk in front; the bulwark throws back the husk beside its bearer; the strike's shockwaves reach the husk
 * ahead; the maelstrom grinds the husk inside it. Each test runs in a batch of its own.
 */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class RingGameTests {
    // Test coordinates: y=1 is the platform's floor block, entities stand at y=2

    private RingGameTests() {}

    private static boolean hurt(LivingEntity e) {
        return !e.isAlive() || e.getHealth() < e.getMaxHealth();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rings_school")
    public static void theRingsAreRegistered(GameTestHelper helper) {
        SchoolType school = SchoolRegistry.getSchool(ModSchools.RINGS_RESOURCE);
        helper.assertTrue(school != null, "no Rings school");
        int count = 0;
        for (DeferredHolder<AbstractSpell, ? extends AbstractSpell> entry : ModSpells.SPELLS.getEntries()) {
            AbstractSpell spell = SpellRegistry.getSpell(entry.getId());
            if (spell.getSchoolType() == school) {
                helper.assertTrue(spell instanceof ElementSpell, entry.getId() + " is in the Rings but not one of its spells");
                count++;
            }
        }
        helper.assertTrue(count == 7, "expected 7 Rings spells, found " + count);
        helper.assertTrue(new ItemStack(ModItems.EIGHT_RINGS_CODEX.get()).getItem() instanceof SpellBook, "the Codex of the Eight Rings is not a spellbook");
        helper.assertTrue(new ItemStack(Items.CHAIN).is(ModSchools.RINGS_FOCUS), "the rings focus tag");
        helper.succeed();
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rings_throw", timeoutTicks = 100)
    public static void aThrownRingStrikesAndComesBack(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch thrower = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(1.5, 2, 4.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(6.5, 2, 4.5));
        RingScene ring = RingScene.thrown(helper.getLevel(), thrower, null, helper.absoluteVec(new Vec3(2.5, 3, 4.5)), new Vec3(1, 0, 0), 0, 6, false, 3);
        helper.runAfterDelay(8, () -> helper.assertTrue(hurt(husk), "the thrown ring did not strike the husk in its way"));
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(ring.isRemoved(), "the thrown ring did not come back to the hand");
            husk.discard();
            thrower.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rings_volley", timeoutTicks = 100)
    public static void theVolleyFindsTheHuskAhead(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch thrower = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(4.5, 2, 1.5));
        thrower.setYRot(0);
        thrower.setYHeadRot(0);
        thrower.setXRot(0);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(4.5, 2, 7.5));
        RingScene.spawn(helper.getLevel(), thrower, null, RingScene.Kind.VOLLEY, thrower.getEyePosition(), thrower.getLookAngle(), 0,
                RingScene.VOLLEY_RINGS * RingScene.VOLLEY_EVERY + 4, 2);
        helper.runAfterDelay(30, () -> {
            helper.assertTrue(hurt(husk), "the volley of rings did not find the husk ahead");
            husk.discard();
            thrower.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rings_lash", timeoutTicks = 60)
    public static void theLashCatchesTheHuskInFront(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch lasher = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(1.5, 2, 4.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(6.5, 2, 4.5));
        RingScene.spawn(helper.getLevel(), lasher, null, RingScene.Kind.LASH, lasher.position().add(0, 1, 0), new Vec3(1, 0, 0), 0,
                RingScene.LASH_TIME + RingScene.LASH_AFTER, 3);
        helper.runAfterDelay(RingScene.LASH_TIME + 2, () -> {
            helper.assertTrue(hurt(husk), "the chain of rings did not catch the husk in front");
            husk.discard();
            lasher.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rings_bulwark", timeoutTicks = 60)
    public static void theBulwarkThrowsBackWhoeverComesClose(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch bearer = helper.spawnWithNoFreeWill(EntityType.WITCH, new Vec3(4.5, 2, 4.5));
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(6, 2, 4.5));
        RingScene.spawn(helper.getLevel(), bearer, null, RingScene.Kind.BULWARK, bearer.position(), new Vec3(0, 0, 1), 0, 40, 2);
        helper.runAfterDelay(10, () -> {
            helper.assertTrue(hurt(husk), "the rings spinning round their bearer did not strike the husk beside them");
            helper.assertTrue(!hurt(bearer), "the bulwark struck its own bearer");
            husk.discard();
            bearer.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rings_strike", timeoutTicks = 60)
    public static void theStrikeReachesTheHuskAhead(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(5.5, 2, 4.5));
        RingScene.spawn(helper.getLevel(), null, null, RingScene.Kind.STRIKE, helper.absoluteVec(new Vec3(1.5, 3, 4.5)), new Vec3(1, 0, 0), 0,
                RingScene.STRIKE_TIME, 4);
        helper.runAfterDelay(4, () -> {
            helper.assertTrue(hurt(husk), "the shockwaves of the ring strike did not reach the husk ahead");
            husk.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "rings_maelstrom", timeoutTicks = 80)
    public static void theMaelstromGrindsWhoeverIsInside(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new Vec3(6.5, 2, 4.5));
        RingScene.spawn(helper.getLevel(), null, null, RingScene.Kind.MAELSTROM, helper.absoluteVec(new Vec3(4.5, 2, 4.5)), new Vec3(0, 0, 1), 0, 120, 4);
        helper.runAfterDelay(25, () -> {
            helper.assertTrue(hurt(husk), "the maelstrom of rings did not grind the husk inside it");
            husk.discard();
            helper.succeed();
        });
    }
}
