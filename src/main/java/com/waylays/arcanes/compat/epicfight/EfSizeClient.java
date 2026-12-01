package com.waylays.arcanes.compat.epicfight;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

/**
 * The player's size (/taille) in Epic Fight's first-person view. Epic Fight draws the body seen from one's own eyes
 * around the camera, its feet the eyes' height below it; but at its full size, whatever the player's: a small player's
 * camera, lowered with their eyes, sat at the chest of a full-sized body. The body is drawn at the player's size, about
 * its feet (by the mixin compat/epicnpc/mixin/FirstPersonRendererMixin), so that the eyes are where the head is.
 * Client only; only touched when Epic Fight is there.
 */
public final class EfSizeClient {
    /** The size the first-person body was last drawn at (-1 before it ever was), for the client test. */
    private static float lastFirstPerson = -1;

    private EfSizeClient() {}

    /** {@code poseStack}, about to draw the first-person body from its feet, scaled to the player's size. */
    public static PoseStack firstPerson(PoseStack poseStack) {
        Player player = Minecraft.getInstance().player;
        float s = player == null ? 1 : player.getScale();
        if (!(s > 0)) {
            s = 1;
        }
        lastFirstPerson = s;
        if (Math.abs(s - 1) > 1e-4f) {
            poseStack.scale(s, s, s);
        }
        return poseStack;
    }

    /** The size the first-person body was last drawn at, or -1 if Epic Fight has not drawn it. */
    public static float lastFirstPerson() {
        return lastFirstPerson;
    }
}
