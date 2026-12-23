package com.waylays.arcanes.client.render.nightmare;

import com.mojang.blaze3d.vertex.PoseStack;
import com.waylays.arcanes.entity.nightmare.NightmareScene;
import net.minecraft.client.renderer.MultiBufferSource;

/** A forearm's blade of hardened blood, for whichever skeleton bears it. */
public final class NightmareFangs {
    private NightmareFangs() {}

    /** In the frame of an arm (Y down it, from its shoulder); {@code side}: which way along X is out (-1: a right arm). */
    public static void worn(PoseStack ps, MultiBufferSource b, int side, NightmareScene s, float pt) {
        NightmareMesh.fang(ps, b, side, s.fangsOut(pt), s.age(pt), s.seed() + side);
    }
}
