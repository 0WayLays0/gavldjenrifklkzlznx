package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.nexus.NexusScene;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** One in the film of the Nexus does not want to see the rest of it. */
public final class NexusPackets {
    private NexusPackets() {}

    public record Leave() implements CustomPacketPayload {
        public static final Type<Leave> TYPE = new Type<>(ArcanesOublies.id("nexus_leave"));
        public static final StreamCodec<ByteBuf, Leave> CODEC = StreamCodec.unit(new Leave());

        @Override
        public Type<Leave> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Leave.TYPE, Leave.CODEC, (packet, context) -> {
            NexusScene s = context.player() instanceof ServerPlayer player ? NexusScene.holds(player) : null;
            if (s != null) {
                s.leaves((ServerPlayer) context.player());
            }
        });
    }
}
