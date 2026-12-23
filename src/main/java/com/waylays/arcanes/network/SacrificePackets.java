package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.rune.AlchemyRite;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** What a player tells the spider legs of their Sacrifice. */
public final class SacrificePackets {
    private SacrificePackets() {}

    /** Strike, now: they pressed (or hold) the right button. */
    public record Strike() implements CustomPacketPayload {
        public static final Type<Strike> TYPE = new Type<>(ArcanesOublies.id("sacrifice_strike"));
        public static final StreamCodec<ByteBuf, Strike> CODEC = StreamCodec.unit(new Strike());

        @Override
        public Type<Strike> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Strike.TYPE, Strike.CODEC, (packet, context) -> {
            AlchemyRite legs = context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() ? AlchemyRite.legsOf(player) : null;
            if (legs != null) {
                legs.strike();
            }
        });
    }
}
