package com.waylays.arcanes.gametest;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.nexus.NexusScene;
import com.waylays.arcanes.registry.ModSpells;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;

import static com.waylays.arcanes.gametest.NightmareGameTests.caster;
import static com.waylays.arcanes.gametest.NightmareGameTests.done;
import static com.waylays.arcanes.gametest.NightmareGameTests.golem;

/** The Appropriation of the Nexus: a film. What matters of it to the game: that it does nothing to anyone, or to anything, and ends. */
@GameTestHolder(ArcanesOublies.MODID)
@PrefixGameTestTemplate(false)
public final class NexusGameTests {
    private NexusGameTests() {}

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "nexus_film", timeoutTicks = 1400)
    public static void theFilmHarmsNoOneAndEnds(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        IronGolem g = golem(helper, 4.5, 5.5);
        Vec3 stood = w.position(), other = g.position();
        List<BlockState> blocks = new ArrayList<>();
        helper.forEveryBlockInStructure(p -> blocks.add(helper.getBlockState(p)));
        g.setTarget(w);
        NexusScene s = NexusScene.begin(w, ModSpells.NEXUS_APPROPRIATION.get(), false);
        helper.assertTrue(s != null && w.isInvisible() && g.getTarget() == null, "it did not begin");
        helper.assertTrue(NexusScene.begin(w, ModSpells.NEXUS_APPROPRIATION.get(), false) == null, "it began twice");
        helper.assertTrue(s.distanceTo(w) > 5 && s.getZ() > w.getZ(), "the Nexus is not before them (" + s.position() + ")");
        helper.runAfterDelay(100, () -> {
            float before = w.getHealth();
            w.invulnerableTime = 0;
            w.hurt(w.level().damageSources().mobAttack(g), 8);
            helper.assertTrue(w.getHealth() == before, "whoever plays it was hurt");
        });
        helper.runAfterDelay(NexusScene.LIFE - 10, () -> helper.assertTrue(!s.isRemoved() && w.position().distanceTo(stood) < 1.6, "it ended early, or they went away"));
        helper.runAfterDelay(NexusScene.LIFE + 5, () -> {
            helper.assertTrue(s.isRemoved() && !w.isInvisible(), "it did not end");
            helper.assertTrue(g.getHealth() == g.getMaxHealth() && g.position().distanceTo(other) < .5, "someone near was hurt, or thrown");
            List<BlockState> after = new ArrayList<>();
            helper.forEveryBlockInStructure(p -> after.add(helper.getBlockState(p)));
            helper.assertTrue(after.equals(blocks), "the place is not as it was");
            done(helper);
        });
    }

    @GameTest(template = "platform", setupTicks = GameTestSetup.TICKS, skyAccess = true, batch = "nexus_leave", timeoutTicks = 60)
    public static void theFilmCanBeCutShort(GameTestHelper helper) {
        GameTestSetup.clearLeftovers(helper);
        Witch w = caster(helper, 4.5, 1.5);
        NexusScene s = NexusScene.begin(w, ModSpells.NEXUS_APPROPRIATION.get(), true);
        helper.runAfterDelay(20, () -> {
            helper.assertTrue(s != null && NexusScene.holds(w) == s, "they are not in it");
            s.discard();
            helper.assertTrue(NexusScene.holds(w) == null && !w.isInvisible(), "cut short, it still holds them");
            done(helper);
        });
    }
}
