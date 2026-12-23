package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.exo.ExoScene;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** What a player tells the exoskeleton they wear. */
public final class ExoPackets {
    private ExoPackets() {}

    public record Order(int what) implements CustomPacketPayload {
        public static final int UNFOLD = 0, CLING = 1, STRIKE = 2;
        public static final Type<Order> TYPE = new Type<>(ArcanesOublies.id("exo_order"));
        public static final StreamCodec<ByteBuf, Order> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Order::what, Order::new);

        @Override
        public Type<Order> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Order.TYPE, Order.CODEC, (packet, context) -> {
            ExoScene worn = context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() ? ExoScene.worn(player) : null;
            if (worn != null) {
                switch (packet.what) {
                    case Order.UNFOLD -> worn.unfold(!worn.open());
                    case Order.CLING -> worn.cling();
                    case Order.STRIKE -> worn.strike();
                    default -> {
                    }
                }
            }
        });
    }
}
