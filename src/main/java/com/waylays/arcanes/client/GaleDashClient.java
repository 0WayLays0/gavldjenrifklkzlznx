package com.waylays.arcanes.client;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.network.GaleDashPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The player's own Cutting Dash, carried out by their game: the same speed set every tick before they move, so the
 * dash always goes as far (short of a wall), whatever the ground and however late the server's word came; then most
 * of the speed is shed. A glide (Frost Glide) sets the speed along the ground only: the player falls as they would
 * (rising at most {@link #GLIDE_RISE} a tick), and goes on at that speed when it ends.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class GaleDashClient {
    /** A glide lifts the player no faster than this (blocks a tick). */
    private static final double GLIDE_RISE = .05;
    private static Vec3 velocity = Vec3.ZERO;
    private static int left;
    private static boolean stopping;
    private static boolean glide;

    private GaleDashClient() {}

    public static void start(GaleDashPacket dash) {
        velocity = new Vec3(dash.x(), dash.y(), dash.z()).normalize().scale(dash.speed());
        left = Math.max(0, dash.ticks());
        stopping = false;
        glide = dash.glide();
    }

    /** A launch (Ring Ascent): the speed is set once, and the game's own physics carry the player on from there. */
    public static void launch(com.waylays.arcanes.network.LaunchPacket launch) {
        Player player = Minecraft.getInstance().player;
        if (player != null) {
            left = 0;
            stopping = false;
            player.setDeltaMovement(launch.x(), launch.y(), launch.z());
            player.fallDistance = 0;
        }
    }

    @SubscribeEvent
    public static void beforeMoving(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player != Minecraft.getInstance().player) {
            return;
        }
        if (left > 0) {
            left--;
            player.setDeltaMovement(glide ? new Vec3(velocity.x, Math.min(player.getDeltaMovement().y, GLIDE_RISE), velocity.z) : velocity);
            player.fallDistance = 0;
            stopping = left == 0 && !glide;
        } else if (stopping) {
            stopping = false;
            player.setDeltaMovement(player.getDeltaMovement().scale(.3));
        }
    }
}
