package com.waylays.arcanes.spells.arithmancy;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.arithmancy.ArithmancyScene;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Arithmancy's events: a barrier of Euclid's Theorem taking the blows for whom it shelters; the operator sent to its player. */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class ArithmancyEvents {
    private ArithmancyEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity().level().isClientSide || event.getAmount() <= 0
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || event.getSource().is(DamageTypeTags.IS_FALL)) {
            return;
        }
        ArithmancyScene barrier = ArithmancyScene.shelterOf(event.getEntity());
        if (barrier != null && barrier.takes(event.getSource())
                && barrier.absorb(event.getAmount(), event.getSource().typeHolder().getRegisteredName())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            Operator.sync(p);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) {
            Operator.sync(p);
        }
    }
}
