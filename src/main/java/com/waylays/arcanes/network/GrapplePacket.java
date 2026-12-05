package com.waylays.arcanes.network;

import com.waylays.arcanes.ArcanesOublies;
import com.waylays.arcanes.client.VineGrappleClient;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server to client: the player's vine (Vine Lash) has hooked the block at {@code x y z} and hauls them to it for at most
 * {@code ticks} ticks; {@code ticks} 0: it lets go now. A player's own game moves them, so it is the one that hauls.
 */
public record GrapplePacket(float x, float y, float z, int ticks) implements CustomPacketPayload {
    public static final Type<GrapplePacket> TYPE = new Type<>(ArcanesOublies.id("vine_grapple"));
    public static final StreamCodec<ByteBuf, GrapplePacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, GrapplePacket::x,
            ByteBufCodecs.FLOAT, GrapplePacket::y,
            ByteBufCodecs.FLOAT, GrapplePacket::z,
            ByteBufCodecs.VAR_INT, GrapplePacket::ticks,
            GrapplePacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Only ever handled on a client (the payload is registered client-bound). */
    public void handle(IPayloadContext context) {
        VineGrappleClient.grapple(this);
    }
}
