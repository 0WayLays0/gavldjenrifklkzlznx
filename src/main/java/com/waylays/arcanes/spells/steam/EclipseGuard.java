package com.waylays.arcanes.spells.steam;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.eclipse.EclipseScene;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** What the Eclipse Frame takes for its bearer: every fall, most of an explosion, and most of anything while it is being put on. */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
final class EclipseGuard {
    private EclipseGuard() {}

    @SubscribeEvent
    static void onIncoming(LivingIncomingDamageEvent event) {
        var source = event.getSource();
        if (event.getEntity().level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        EclipseScene worn = EclipseScene.worn(event.getEntity());
        if (worn == null || worn.ending()) {
            return;
        }
        if (event.getEntity().getHealth() > 0 && worn.stops(event.getEntity(), event.getAmount())) {
            event.setCanceled(true);
        } else if (!worn.whole()) {
            event.setAmount(event.getAmount() * .3f);
        } else if (source.is(DamageTypeTags.IS_FALL)) {
            event.setCanceled(true);
        } else {
            event.setAmount(worn.struck(event.getAmount() * (source.is(DamageTypeTags.IS_EXPLOSION) ? .35f : 1)));
        }
    }
}
