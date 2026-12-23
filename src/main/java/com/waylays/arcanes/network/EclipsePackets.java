package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.eclipse.EclipseScene;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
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

    /** One of its arms used. */
    public record Arm(int what) implements CustomPacketPayload {
        public static final int SHOT = 0, FILL = 1, LOOSE = 2, SUN = 3, SHIELD = 4;
        public static final Type<Arm> TYPE = new Type<>(ArcanesOublies.id("eclipse_arm"));
        public static final StreamCodec<ByteBuf, Arm> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Arm::what, Arm::new);

        @Override
        public Type<Arm> type() {
            return TYPE;
        }
    }

    /** Missiles, to those marked (their numbers). */
    public record Salvo(int[] marked) implements CustomPacketPayload {
        public static final Type<Salvo> TYPE = new Type<>(ArcanesOublies.id("eclipse_salvo"));
        public static final StreamCodec<FriendlyByteBuf, Salvo> CODEC = CustomPacketPayload.codec((packet, buf) -> buf.writeVarIntArray(packet.marked), buf -> new Salvo(buf.readVarIntArray(16)));

        @Override
        public Type<Salvo> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Salvo.TYPE, Salvo.CODEC, (packet, context) -> tell(context, worn -> worn.salvo(packet.marked)));
        registrar.playToServer(Arm.TYPE, Arm.CODEC, (packet, context) -> tell(context, worn -> {
            switch (packet.what) {
                case Arm.SHOT -> worn.shoot();
                case Arm.FILL -> worn.fill(true);
                case Arm.LOOSE -> worn.fill(false);
                case Arm.SUN -> worn.sun();
                case Arm.SHIELD -> worn.shield();
                default -> {
                }
            }
        }));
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
