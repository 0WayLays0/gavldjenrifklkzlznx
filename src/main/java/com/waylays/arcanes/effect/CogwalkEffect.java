package com.waylays.arcanes.effect;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.registry.ModEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Cogwalk: the air holds under the feet of whoever has it, at the height they are: they walk on it, and jump from it (each
 * jump leaves them that much higher); crouching, they sink. Worked out where the body is moved from: a player's own client,
 * the server for the rest.
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public class CogwalkEffect extends MobEffect {
    /** How fast one crouching sinks. */
    private static final double SINK = -.22;

    public CogwalkEffect() {
        super(MobEffectCategory.BENEFICIAL, 0xD8A23C);
    }

    /** Whether {@code e} has nothing under them but their wheels. */
    public static boolean aloft(LivingEntity e) {
        return !e.isPassenger() && !e.isInWater() && !e.isInLava() && !e.onClimbable() && !e.isFallFlying() && !e.isSpectator()
                && !(e instanceof Player p && p.getAbilities().flying) && e.level().noCollision(e, e.getBoundingBox().move(0, -.1, 0).contract(0, -.1, 0));
    }

    @SubscribeEvent
    public static void onTick(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof LivingEntity e) || !e.hasEffect(ModEffects.COGWALK) || !aloft(e)) {
            return;
        }
        e.resetFallDistance();
        if (e instanceof ServerPlayer player) {
            // Not flying: the server is not to throw them out for it
            player.connection.aboveGroundTickCount = 0;
            return;
        }
        if (e.level().isClientSide && !e.isControlledByLocalInstance()) {
            return;
        }
        Vec3 v = e.getDeltaMovement();
        if (e.isShiftKeyDown()) {
            e.setDeltaMovement(v.x, Math.max(v.y, SINK), v.z);
        } else if (v.y <= 0) {
            e.setDeltaMovement(v.x, 0, v.z);
            e.setOnGround(true);
        }
    }
}
