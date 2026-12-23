package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.entity.steam.LegScene;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** What a player asks of the Galvanic Leg they have. */
public final class LegPackets {
    private LegPackets() {}

    /** {@code what}, and the way it goes for a step of lightning (degrees, as one looks). */
    public record Order(int what, float yaw, float pitch) implements CustomPacketPayload {
        public static final int DASH = 0, KICK = 1, LEAPT = 2, IN_AIR = 3;
        public static final Type<Order> TYPE = new Type<>(ArcanesOublies.id("leg_order"));
        public static final StreamCodec<ByteBuf, Order> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Order::what, ByteBufCodecs.FLOAT, Order::yaw, ByteBufCodecs.FLOAT, Order::pitch, Order::new);

        @Override
        public Type<Order> type() {
            return TYPE;
        }
    }

    static void register(PayloadRegistrar registrar) {
        registrar.playToServer(Order.TYPE, Order.CODEC, (packet, context) -> {
            LegScene leg = context.player() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() ? LegScene.worn(player) : null;
            if (leg != null) {
                switch (packet.what) {
                    case Order.DASH -> {
                        if (Float.isFinite(packet.yaw) && Float.isFinite(packet.pitch)) {
                            leg.dash(Vec3.directionFromRotation(Math.max(-40, Math.min(40, packet.pitch)), packet.yaw));
                        }
                    }
                    case Order.KICK -> leg.kick();
                    case Order.LEAPT -> leg.sprung(LegScene.LEAPT, .5f);
                    case Order.IN_AIR -> leg.sprung(LegScene.IN_AIR, .3f);
                    default -> {
                    }
                }
            }
        });
    }
}
