package com.waylays.arcanes.client;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.wood.VineLash;
import com.waylays.arcanes.network.GrapplePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The player hauled by their own Vine Lash, by their own game: the pull is set every tick before they move, from where
 * they are then, as the server does for anyone else. Set by the server on a player, it reached them late and unevenly,
 * and the haul came in jerks.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class VineGrappleClient {
    private static Vec3 anchor = Vec3.ZERO;
    private static int left;
    private static boolean hooked;

    private VineGrappleClient() {}

    public static void grapple(GrapplePacket packet) {
        Player player = Minecraft.getInstance().player;
        if (packet.ticks() <= 0) {
            if (hooked && player != null) {
                letGo(player);
            }
            return;
        }
        anchor = new Vec3(packet.x(), packet.y(), packet.z());
        left = packet.ticks();
        hooked = true;
    }

    @SubscribeEvent
    public static void beforeMoving(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (!hooked || player != Minecraft.getInstance().player) {
            return;
        }
        if (!player.isAlive()) {
            hooked = false;
            return;
        }
        Vec3 to = VineLash.toAnchor(player, anchor);
        if (left <= 0 || VineLash.arrived(to)) {
            letGo(player);
            return;
        }
        left--;
        player.setDeltaMovement(VineLash.haul(to));
        player.fallDistance = 0;
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        hooked = false;
    }

    private static void letGo(Player player) {
        hooked = false;
        player.setDeltaMovement(VineLash.hop(player.getDeltaMovement()));
        player.fallDistance = 0;
    }
}
