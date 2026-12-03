package com.waylays.arcanes.rp.carry.client;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.rp.carry.Carry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Setting down the one carried: crouching with someone in one's arms, a right click asks the server to set them down,
 * wherever one looks (the air, a block, a creature) and whatever is in hand; the click goes no further (no door
 * opened, nothing placed or eaten), the hand only swings.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class CarryInput {
    private CarryInput() {}

    @SubscribeEvent
    public static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.isUseItem() || event.getHand() != InteractionHand.MAIN_HAND || mc.player == null || mc.getConnection() == null
                || !mc.player.isSecondaryUseActive() || !Carry.carriesSomeone(mc.player)) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(true);
        PacketDistributor.sendToServer(new Carry.SetDown());
    }
}
