package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.eclipse.EclipseScene;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** What a player tells the Eclipse Frame they wear. */
public final class EclipsePackets {
    private EclipsePackets() {}

    /** Fold the helmet away, or shut it. */
    public record Visor() implements CustomPacketPayload {
        public static final Type<Visor> TYPE = new Type<>(ArcanesOublies.id("eclipse_visor"));
        public static final StreamCodec<ByteBuf, Visor> CODEC = StreamCodec.unit(new Visor());

        @Override
        public Type<Visor> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Visor.TYPE, Visor.CODEC, (packet, context) -> {
            EclipseScene worn = context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() ? EclipseScene.worn(player) : null;
            if (worn != null) {
                worn.visor();
            }
        });
    }
}
