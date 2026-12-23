package com.waylays.arcanes.spells.steam;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.steam.LegScene;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** No fall hurts whoever stands on the Galvanic Leg: it takes it, and gives it back. */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class LegFalls {
    private LegFalls() {}

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        LegScene leg = event.getEntity().level().isClientSide ? null : LegScene.worn(event.getEntity());
        if (leg != null) {
            event.setDamageMultiplier(0);
            leg.landed(event.getDistance());
        }
    }
}
