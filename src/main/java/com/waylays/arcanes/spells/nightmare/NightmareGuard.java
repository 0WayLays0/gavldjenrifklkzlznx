package com.waylays.arcanes.spells.nightmare;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.nightmare.NightmareScene;
import com.waylays.arcanes.entity.nightmare.NightmareScene.Kind;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** What a drawn shield stops; what the thousand gazes tell their master as blows are given and taken. */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class NightmareGuard {
    private NightmareGuard() {}

    @SubscribeEvent
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity victim = event.getEntity();
        var source = event.getSource();
        if (victim.level().isClientSide || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || event.getAmount() <= 0) {
            return;
        }
        if (source.getEntity() instanceof LivingEntity attacker && attacker != victim) {
            NightmareScene eyes = NightmareScene.of(attacker, Kind.SENTENCE);
            if (eyes != null && eyes.target() == victim) {
                event.setAmount(event.getAmount() * eyes.insight());
            }
            eyes = NightmareScene.of(victim, Kind.SENTENCE);
            if (eyes != null && eyes.target() == attacker && eyes.foresees()) {
                event.setAmount(event.getAmount() * .5f);
            }
        }
        Vec3 from = source.getSourcePosition();
        NightmareScene drawn = from == null ? null : NightmareScene.of(victim, Kind.SKETCH);
        if (drawn != null && drawn.covers(victim, from)) {
            float left = drawn.take(event.getAmount());
            if (left <= 0) {
                event.setCanceled(true);
            } else {
                event.setAmount(left);
            }
        }
    }
}
