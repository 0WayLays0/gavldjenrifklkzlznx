package com.waylays.arcanes.client.render;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.smoke.SmokeForms;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/**
 * Whoever has become smoke (Dispersal Form) is not drawn as themself, armour and all: only their mist is. First of all
 * the listeners, so that a mod drawing bodies its own way (Epic Fight) never draws theirs.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class SmokeFormClient {
    private SmokeFormClient() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void hideTheBody(RenderLivingEvent.Pre<?, ?> event) {
        if (SmokeForms.isSmoke(event.getEntity().getId(), event.getEntity().level().getGameTime())) {
            event.setCanceled(true);
        }
    }
}
