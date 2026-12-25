package com.waylays.arcanes.client;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.book.OrigamiDragon;
import com.waylays.arcanes.network.DragonPackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** The hands of whoever flies the Origami Dragon: the keys they walk with, jump to climb, sprint to go faster, the attack button for its breath. */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class DragonRider {
    private static boolean breathes;

    private DragonRider() {}

    private static OrigamiDragon flown() {
        LocalPlayer me = Minecraft.getInstance().player;
        return me != null && me.getVehicle() instanceof OrigamiDragon dragon && dragon.getControllingPassenger() == me ? dragon : null;
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Pre event) {
        OrigamiDragon dragon = flown();
        Minecraft mc = Minecraft.getInstance();
        if (dragon == null || mc.isPaused()) {
            breathes = false;
            return;
        }
        dragon.steer(mc.player.input.forwardImpulse, mc.player.input.leftImpulse, mc.player.input.jumping, mc.options.keySprint.isDown());
        boolean now = mc.options.keyAttack.isDown() && mc.screen == null;
        if (now != breathes) {
            breathes = now;
            PacketDistributor.sendToServer(new DragonPackets.Breath(now));
        }
    }

    @SubscribeEvent
    public static void click(InputEvent.InteractionKeyMappingTriggered event) {
        if (event.isAttack() && flown() != null) {
            event.setCanceled(true);
            event.setSwingHand(false);
        }
    }
}
