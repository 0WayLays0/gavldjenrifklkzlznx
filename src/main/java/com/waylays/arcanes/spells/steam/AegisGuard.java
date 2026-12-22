package com.waylays.arcanes.spells.steam;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.steam.SteamScene;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** What comes at one behind a Clockwork Aegis, from the side it stands on, goes no further than its wheels. */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
final class AegisGuard {
    private AegisGuard() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onIncoming(LivingIncomingDamageEvent event) {
        var target = event.getEntity();
        var source = event.getSource();
        Vec3 from = source.getSourcePosition();
        if (target.level().isClientSide || from == null || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || event.getAmount() <= 0) {
            return;
        }
        SteamScene aegis = SteamScene.aegisOf(target);
        if (aegis != null && aegis.covers(target, from)) {
            event.setCanceled(true);
            aegis.stop(event.getAmount());
        }
    }
}
