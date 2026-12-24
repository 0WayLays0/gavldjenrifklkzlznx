package com.waylays.arcanes.entity;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * A stance an effect holds players in, and lets them out of: only those it put in it. Kept apart for each side of the game:
 * alone in a world, a player and the server's own picture of them go by the same number, and one set would take them for one
 * and the same (the first let out, the other stayed so for ever).
 */
public final class HeldPose {
    private final Pose pose;
    private final Set<Player> server = Collections.newSetFromMap(new WeakHashMap<>()), client = Collections.newSetFromMap(new WeakHashMap<>());

    public HeldPose(Pose pose) {
        this.pose = pose;
    }

    /** Every tick, on both sides: whether {@code player} is to be held in it now. */
    public void hold(Player player, boolean now) {
        Set<Player> held = player.level().isClientSide ? client : server;
        if (now) {
            if (player.getForcedPose() == null) {
                held.add(player);
                player.setForcedPose(pose);
            }
        } else if (held.remove(player) && player.getForcedPose() == pose) {
            player.setForcedPose(null);
        }
    }
}
