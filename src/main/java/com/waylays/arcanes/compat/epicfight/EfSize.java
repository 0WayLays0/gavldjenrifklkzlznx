package com.waylays.arcanes.compat.epicfight;

import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A player's size (the scale attribute, set by /taille) under Epic Fight. Epic Fight draws a player's body from a model
 * matrix that always holds its own fixed size (15/16, half for a child) and never the player's: a player made taller
 * saw from higher up, the eyes following the size, while their body stayed as it was. The two places Epic Fight makes a
 * player's matrix (the common one, which its hitboxes use, and the client's, which draws) are passed through
 * {@link #sized} by the mixins of compat/epicnpc/mixin. Only touched when Epic Fight is there.
 */
public final class EfSize {
    /** The size Epic Fight gives a grown player's body, whatever the player's own size. */
    private static final float BODY = .9375f;

    private EfSize() {}

    /** {@code m}, a player's model matrix made by Epic Fight for {@code patch}, grown or shrunk with the player's size. */
    public static OpenMatrix4f sized(Object patch, OpenMatrix4f m) {
        if (m == null || !(patch instanceof LivingEntityPatch<?> p) || !(p.getOriginal() instanceof Player player)) {
            return m;
        }
        float s = player.getScale();
        if (!(s > 0) || Math.abs(s - 1) < 1e-4f) {
            return m;
        }
        float body = (player.isBaby() ? .5f : 1f) * BODY;
        if (Math.abs(size(m) - body * s) < 1e-3f * s) {
            // Already the player's size: an Epic Fight that follows it by itself
            return m;
        }
        OpenMatrix4f out = new OpenMatrix4f(m);
        OpenMatrix4f.scale(new Vec3f(s, s, s), out, out);
        return out;
    }

    /** The size a model matrix draws at: the length of its first axis (all three are as long, turned but not stretched). */
    public static float size(OpenMatrix4f m) {
        return (float) Math.sqrt(m.m00 * m.m00 + m.m01 * m.m01 + m.m02 * m.m02);
    }

    /** The size Epic Fight should draw {@code player} at: its usual 15/16 times the player's own size. */
    public static float expected(Player player) {
        return (player.isBaby() ? .5f : 1f) * BODY * player.getScale();
    }
}
