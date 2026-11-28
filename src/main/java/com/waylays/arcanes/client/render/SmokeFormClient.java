package com.waylays.arcanes.client.render;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.smoke.SmokeForms;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLivingEvent;

/** Whoever has become smoke (Dispersal Form) is not drawn as themself, armour and all: only their smoke is. */
@EventBusSubscriber(modid = ArcanesOublies.MODID, value = Dist.CLIENT)
public final class SmokeFormClient {
    private SmokeFormClient() {}

    @SubscribeEvent
    public static void hideTheBody(RenderLivingEvent.Pre<?, ?> event) {
        if (SmokeForms.isSmoke(event.getEntity().getId(), event.getEntity().level().getGameTime())) {
            event.setCanceled(true);
        }
    }
}
