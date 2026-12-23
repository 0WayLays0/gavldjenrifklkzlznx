package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.eclipse.EclipseScene;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.function.Consumer;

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

    /** Take off, or let go. */
    public record Fly(boolean on) implements CustomPacketPayload {
        public static final Type<Fly> TYPE = new Type<>(ArcanesOublies.id("eclipse_fly"));
        public static final StreamCodec<ByteBuf, Fly> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Fly::on, Fly::new);

        @Override
        public Type<Fly> type() {
            return TYPE;
        }
    }

    /** Drive it as fast as it goes, or no more. */
    public record Boost(boolean on) implements CustomPacketPayload {
        public static final Type<Boost> TYPE = new Type<>(ArcanesOublies.id("eclipse_boost"));
        public static final StreamCodec<ByteBuf, Boost> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, Boost::on, Boost::new);

        @Override
        public Type<Boost> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Visor.TYPE, Visor.CODEC, (packet, context) -> tell(context, EclipseScene::visor));
        registrar.playToServer(Fly.TYPE, Fly.CODEC, (packet, context) -> tell(context, worn -> worn.fly(packet.on)));
        registrar.playToServer(Boost.TYPE, Boost.CODEC, (packet, context) -> tell(context, worn -> worn.boost(packet.on)));
    }

    private static void tell(IPayloadContext context, Consumer<EclipseScene> what) {
        EclipseScene worn = context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() ? EclipseScene.worn(player) : null;
        if (worn != null) {
            what.accept(worn);
        }
    }
}
