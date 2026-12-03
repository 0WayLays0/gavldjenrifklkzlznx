package com.waylays.arcanes.compat.epicfight;

import net.minecraft.client.Minecraft;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/** The client's side of the CI's client test run with Epic Fight (debug/ClientSmokeTest). Client only. */
public final class EfShowcaseClient {
    private EfShowcaseClient() {}

    /** The size Epic Fight draws the player's body at (see {@link EfSize}), or -1 without its patch on the player. */
    public static float drawnSize() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayerPatch patch = mc.player == null ? null : EpicFightCapabilities.getEntityPatch(mc.player, LocalPlayerPatch.class);
        return patch == null ? -1 : EfSize.size(patch.getModelMatrix(1f));
    }
}
