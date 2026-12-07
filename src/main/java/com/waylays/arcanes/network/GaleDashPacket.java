package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.GaleDashClient;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: the player dashes (Cutting Dash): the way ({@code x y z}, a unit vector), the speed in blocks a tick
 * and for how many ticks. A player's own game moves them, so it is the one that carries the dash out. A {@code glide}
 * (Frost Glide) only sets the way and the speed along the ground, leaves the player to fall (never to rise) and keeps
 * its speed when it ends.
 */
public record GaleDashPacket(float x, float y, float z, float speed, int ticks, boolean glide) implements CustomPacketPayload {
    public static final Type<GaleDashPacket> TYPE = new Type<>(ArcanesOublies.id("gale_dash"));
    public static final StreamCodec<ByteBuf, GaleDashPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, GaleDashPacket::x,
            ByteBufCodecs.FLOAT, GaleDashPacket::y,
            ByteBufCodecs.FLOAT, GaleDashPacket::z,
            ByteBufCodecs.FLOAT, GaleDashPacket::speed,
            ByteBufCodecs.VAR_INT, GaleDashPacket::ticks,
            ByteBufCodecs.BOOL, GaleDashPacket::glide,
            GaleDashPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Only ever handled on a client (the payload is registered client-bound). */
    public void handle(IPayloadContext context) {
        GaleDashClient.start(this);
    }
}
