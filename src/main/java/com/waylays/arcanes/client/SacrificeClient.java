package com.waylays.arcanes.client;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.render.steam.SteamClient;
import com.waylays.arcanes.entity.rune.AlchemyRite;
import com.waylays.arcanes.network.SacrificePackets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The spider legs of the Sacrifice strike when their caster presses the right button, and go on as long as it is held. The button
 * keeps its own use besides (a staff casts, a shield is raised); only what answers it by itself (a chest, a door, a villager) is
 * left to do so alone. The button itself is watched, not the click: Epic Fight keeps clicks for itself.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class SacrificeClient {
    /** Ticks between two orders while it is held: the legs have their own pace, slower. */
    private static final int AGAIN = 3;
    private static int held;
    /** This press opened something: it is not one for the legs till it is let go. */
    private static boolean spent;

    private SacrificeClient() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.screen != null || player.isSpectator() || !player.isAlive() || !mc.options.keyUse.isDown()) {
            held = 0;
            spent = false;
            return;
        }
        if (held == 0) {
            spent = !player.isSecondaryUseActive() && SteamClient.answers(mc);
        }
        if (!spent && held % AGAIN == 0 && legs(mc, player)) {
            PacketDistributor.sendToServer(new SacrificePackets.Strike());
        }
        held++;
    }

    private static boolean legs(Minecraft mc, LocalPlayer player) {
        return !mc.level.getEntitiesOfClass(AlchemyRite.class, player.getBoundingBox().inflate(4), r -> r.getKind() == AlchemyRite.Kind.LEGS && r.caster() == player).isEmpty();
    }
}
