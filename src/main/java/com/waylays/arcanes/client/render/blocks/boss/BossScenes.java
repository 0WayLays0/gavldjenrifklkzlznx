package com.waylays.arcanes.client.render.blocks.boss;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.client.render.blocks.Frame;
import com.waylays.arcanes.entity.boss.AnnihilationBeam;
import com.waylays.arcanes.entity.boss.BossProp;
import com.waylays.arcanes.entity.boss.RuneWall;
import com.waylays.arcanes.entity.boss.VoidOrb;
import net.minecraft.client.renderer.MultiBufferSource;

/**
 * Boss Magic drawn in vanilla blocks: each attack's scenery, built of blocks the way a player would build it, moving
 * block by block. Timed from the same clock as the attack itself (its prop's start, its moment), so what is seen lands
 * when the blow does. Drawn on the render thread only.
 */
public final class BossScenes {
    private BossScenes() {}

    private static final Frame FRAME = new Frame();

    /** One prop's scenery, its origin at the prop's drawn position. */
    public static void prop(BossProp prop, float pt, PoseStack poses, MultiBufferSource buffers, int light) {
        float age = prop.age(pt);
        float since = prop.sinceArrival(pt);
        if (age < 0 || since > prop.lingerTicks()) {
            return;
        }
        Frame f = FRAME.begin(poses, buffers, light);
        // The newer attacks keep their moment in arg: ticks from their start to it
        float hit = age - prop.getArg();
        switch (prop.getKind()) {
            case METEOR -> Falls.meteor(f, prop, pt, age, since, false);
            case STAR -> Falls.meteor(f, prop, pt, age, since, true);
            case MOON -> Falls.moon(f, prop, pt, age, since);
            case BLADE -> Blades.blade(f, prop, age, since);
            case SWORD -> Blades.sword(f, prop, pt, age, since);
            case PILLAR -> Blades.pillar(f, prop, age);
            case WHEEL -> Blades.wheel(f, prop, pt, age, since);
            case SCYTHE -> Blades.scythe(f, prop, age, hit);
            case PENDULUM -> Blades.pendulum(f, prop, pt, age, hit);
            case MAW -> Rites.maw(f, prop, age, since);
            case CHAINS -> Rites.chains(f, prop, age, since);
            case THORNS -> Rites.thorns(f, prop, pt, since);
            case LOTUS -> Rites.lotus(f, prop, age, hit);
            case CLOCK -> Courts.clock(f, prop, age, hit);
            case BOARD -> Courts.board(f, prop, age, hit);
            case PRISM -> Courts.prism(f, prop, pt, age, since);
            case WINGS -> Courts.wings(f, prop, age, since);
            case FIST -> Giants.fist(f, prop, pt, age, hit);
            case COLUMN -> Giants.column(f, prop, pt, age, hit);
            case MAIDEN -> Giants.maiden(f, prop, age, hit);
            case KING -> Giants.king(f, prop, pt, age, hit);
            case BELL -> Giants.bell(f, prop, pt, age, hit);
            case COLLAPSE -> Giants.collapse(f, prop, pt, age, hit);
            case ECLIPSE -> Sky.eclipse(f, prop, pt, age, since);
            case STORM -> Sky.storm(f, prop, pt, age, since);
            case BOLT -> Sky.bolt(f, prop, pt, since);
        }
    }

    /** The Annihilation Beam's cannon and its beam. */
    public static void cannon(AnnihilationBeam beam, float pt, PoseStack poses, MultiBufferSource buffers, int light) {
        Engines.cannon(FRAME.begin(poses, buffers, light), beam, pt);
    }

    /** The Void Orb. */
    public static void orb(VoidOrb orb, float pt, PoseStack poses, MultiBufferSource buffers, int light) {
        Engines.orb(FRAME.begin(poses, buffers, light), orb, pt);
    }

    /** The Rune Prison's wall. */
    public static void wall(RuneWall wall, float pt, PoseStack poses, MultiBufferSource buffers, int light) {
        Engines.wall(FRAME.begin(poses, buffers, light), wall, pt);
    }
}
