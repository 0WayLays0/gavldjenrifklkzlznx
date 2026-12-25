package com.waylays.arcanes.client.render.vigil;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.KindScene;
import com.waylays.arcanes.entity.umbra.ShadeScene;
import com.waylays.arcanes.entity.umbra.UmbraScene;
import com.waylays.arcanes.entity.vigil.VigilScene;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/** What the Order of the Vigil changes to the eyes of the one playing: whether they see the Traces, and the grey of a dead one's memory. */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class VigilClient {
    private static boolean watches;
    private static long asked = -100;

    private VigilClient() {}

    /** Whether the one playing is of the Order (asked now and then only: it looks through what they wear). */
    static boolean watches() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return false;
        }
        long now = mc.level.getGameTime();
        if (Math.abs(now - asked) > 10) {
            asked = now;
            watches = VigilScene.watches(mc.player);
        }
        return watches;
    }

    /** How far the colours have gone (see VoidSight): within a memory there are next to none. */
    public static float drain(Minecraft mc, float pt) {
        return mc.getCameraEntity() != null && mc.getCameraEntity().getVehicle() instanceof VigilScene s && s.getKind() == VigilScene.Kind.STEP ? .92f * Mth.clamp(s.age(pt) / 5, 0, 1) : 0;
    }

    private static net.minecraft.world.entity.Entity carried;

    /** A spell that carries someone is not a saddle: the game does not tell them how to dismount. */
    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        var by = mc.player == null ? null : mc.player.getVehicle();
        if (by != carried) {
            carried = by;
            if (by instanceof KindScene || by instanceof UmbraScene || by instanceof ShadeScene) {
                mc.gui.setOverlayMessage(Component.empty(), false);
            }
        }
    }

    /** Within a memory there is only the one who left it. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRender(RenderLivingEvent.Pre<?, ?> event) {
        if (VigilScene.remembered(event.getEntity())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onHand(RenderHandEvent event) {
        if (Minecraft.getInstance().player != null && VigilScene.remembered(Minecraft.getInstance().player)) {
            event.setCanceled(true);
        }
    }
}
