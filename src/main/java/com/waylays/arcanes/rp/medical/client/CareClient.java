package com.waylays.arcanes.rp.medical.client;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.medical.Care;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The needle and the bandage in hand: a left click treats oneself (it strikes and breaks nothing), a right click whoever it is on. */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class CareClient {
    /** The tick from which a left click asks again (held down, it would ask every tick). */
    private static int again;

    private CareClient() {}

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isAttack() || mc.player == null || mc.player.isSpectator() || !Care.handles(mc.player.getMainHandItem())) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        if (mc.player.tickCount >= again || again - mc.player.tickCount > 40) {
            again = mc.player.tickCount + 10;
            PacketDistributor.sendToServer(new Care.Self());
        }
    }

    /** A right click on a player: the server opens the minigame; nothing else is done with that click here. */
    @SubscribeEvent
    public static void onTreat(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() && event.getTarget() instanceof Player && event.getHand() == InteractionHand.MAIN_HAND
                && Care.handles(event.getItemStack())) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }
}
