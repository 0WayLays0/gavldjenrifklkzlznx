package com.waylays.arcanes.entity.alphard;

import com.waylays.arcanes.ArcanesOublies;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Alphard's rules on blows and the struggle sent from a player's screen: the Aberrant Carapace takes part of every blow
 * its bearer takes; each blow Hydra takes shortens their Incoherent World; a player wrapped in Malleable Flesh tears at
 * it (left and right in turn on their screen, each tear sent here).
 */
@EventBusSubscriber(modid = ArcanesOublies.MODID)
public final class AlphardEvents {
    private AlphardEvents() {}

    /** A player wrapped in Malleable Flesh tore at it once. */
    public record Struggle() implements CustomPacketPayload {
        public static final Type<Struggle> TYPE = new Type<>(ArcanesOublies.id("alphard_struggle"));
        public static final StreamCodec<ByteBuf, Struggle> CODEC = StreamCodec.unit(new Struggle());

        @Override
        public Type<Struggle> type() {
            return TYPE;
        }
    }

    public static void payloads(PayloadRegistrar r) {
        r.playToServer(Struggle.TYPE, Struggle.CODEC, (p, c) -> {
            if (c.player() instanceof ServerPlayer player) {
                c.enqueueWork(() -> struggle(player));
            }
        });
    }

    /** {@code held} tears at the flesh wrapping them, if one does; true if they are free now. */
    public static boolean struggle(LivingEntity held) {
        for (AlphardScene s : held.level().getEntitiesOfClass(AlphardScene.class, held.getBoundingBox().inflate(3),
                s -> s.isAlive() && s.getKind() == AlphardScene.Kind.FLESH && s.target() == held)) {
            return s.struggle();
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onIncoming(LivingIncomingDamageEvent event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || event.getAmount() <= 0) {
            return;
        }
        AlphardScene carapace = AlphardScene.carapaceOf(e);
        if (carapace != null) {
            event.setAmount(event.getAmount() * (1 - carapace.absorbs()));
            carapace.taken();
        }
    }

    @SubscribeEvent
    public static void onDamaged(LivingDamageEvent.Post event) {
        LivingEntity e = event.getEntity();
        if (e.level().isClientSide || event.getNewDamage() <= 0) {
            return;
        }
        AlphardScene world = AlphardScene.worldOf(e);
        if (world != null) {
            world.shorten(event.getNewDamage());
        }
    }
}
